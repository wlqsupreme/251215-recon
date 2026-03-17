package org.bsq.tms.fee.modules.reconciliation.service;

import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.bsq.tms.fee.common.util.DateUtils;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.fee.modules.accrual.domain.entity.FeeAccrualFeeMappingCategory;
import org.bsq.tms.fee.modules.accrual.mapper.FeeAccrualFeeMappingCategoryMapper;
import org.bsq.tms.fee.modules.reconciliation.domain.dto.ReconQueryAssembleContext;
import org.bsq.tms.fee.modules.reconciliation.domain.dto.ReconQueryRequestBaseDTO;
import org.bsq.tms.fee.modules.reconciliation.domain.enums.*;
import org.bsq.tms.fee.modules.reconciliation.mapper.ReconAccrualViewMapper;
import org.bsq.tms.fee.modules.reconciliation.mapper.ReconBillViewMapper;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.*;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * 对账查询条件预处理组件
 * 
 * <p>职责：
 * <ul>
 *   <li>将前端原始查询条件转换为安全的、可直接用于 SQL 的参数</li>
 *   <li>处理批量字段的拆分、去重、限流（如平台单号、业务单号等）</li>
 *   <li>将枚举字段映射为数据库列名（dateColumn/feeColumn 用于 WHERE 条件，不用于排序）</li>
 *   <li>查询供应商编码和仓库编码（支持模糊/精确匹配，支持 BSQ/ECM 双源）</li>
 *   <li>归一化差异标记（支持中文/英文混合输入，统一转为英文 code）</li>
 *   <li>验证日期范围（限制在近6个月内）</li>
 * </ul>
 * 
 * <p>注意：排序逻辑已固定为 {@code order by v.billing_date desc}，不再使用 dateColumn/feeColumn 进行动态排序
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ReconQueryAssembler {
    /** 批量字段分隔符：支持空格、逗号、中文逗号 */
    private static final Pattern RAW_SPLIT = Pattern.compile("[\\s,，]+");
    /** 批量字段最大条数限制 */
    private static final int RAW_LIMIT = 200;
    /** 差异类型：code -> 中文描述映射表 */
    private static Map<String, String> DIFF_CODE_TO_TEXT;
    /** 差异类型：中文描述 -> code 映射表 */
    private static Map<String, String> DIFF_TEXT_TO_CODE;

    private final ReconBillViewMapper reconBillViewMapper;
    private final ReconAccrualViewMapper reconAccrualViewMapper;
    private final FeeAccrualFeeMappingCategoryMapper feeAccrualFeeMappingCategoryMapper;

    /**
     * 组装查询预处理上下文
     * 
     * <p>处理流程：
     * <ol>
     *   <li>验证日期范围（近6个月限制）</li>
     *   <li>映射日期字段和费用字段为枚举名称（用于 WHERE 条件，XML 中会转换为实际列名）</li>
     *   <li>拆分批量字段（平台单号、业务单号、跟踪号等）为列表，去重并限流</li>
     *   <li>归一化差异标记（中文/英文混合 -> 英文 code）</li>
     *   <li>查询供应商编码（根据 vendorQueryType 决定 BSQ/ECM、模糊/精确）</li>
     *   <li>查询仓库编码（根据仓库名称模糊匹配）</li>
     * </ol>
     * 
     * @param request 查询请求基础 DTO
     * @return 预处理后的查询上下文，包含所有可直接用于 SQL 的参数
     * @throws IllegalArgumentException 如果批量字段超过限制或日期范围超出限制
     */
    public ReconQueryAssembleContext assemble(ReconQueryRequestBaseDTO request) {
        // 1. 验证日期范围（限制在近6个月内）
        validateDateRange(request);
        handleDate(request);

        // 2. 映射日期字段和费用字段为枚举名称（如 "BILLING_DATE"、"FEE_TYPE"）
        //    这些值会在 XML 中转换为实际列名，用于 WHERE 条件（不用于排序，排序已固定为 billing_date desc）
        String dateColumn = mapDateColumn(request.getDateField());
        // 如果 dateField 为 null，默认使用 billing_date
        if (dateColumn == null) {
            dateColumn = "billingDate";  // 默认使用 billing_date
        }
        String feeColumn = mapFeeColumn(request.getFeeField());

        // 3. 拆分批量字段为列表（支持空格、逗号、中文逗号分隔，自动去重，限制最多 200 条）
        List<String> platformOrderNoList = splitRawToList(request.getPlatformOrderNosRaw());
        List<String> keyBusinessCodeList = splitRawToList(request.getBusinessOrderNosRaw());
        List<String> trackingNoList = splitRawToList(request.getTrackingNosRaw());
        List<String> referenceOrderNoList = splitRawToList(request.getReferenceOrderNosRaw());
        List<String> overseasOrderNoList = splitRawToList(request.getOverseasOrderNosRaw());
        List<String> isaNoList = splitRawToList(request.getIsaNosRaw());
        List<String> arnNoList = splitRawToList(request.getArnNosRaw());
        List<String> invoiceNoList = splitRawToList(request.getInvoiceNosRaw());

        // 供应商编码列表（来自绑定表，模糊/精确）
        // 4. 归一化差异标记：支持前端传中文或英文，统一转英文 code 给 XML 使用
        // 用户打标允许传入空值（表示清空所有标签），所以需要特殊处理
        if (request.getDiffTypeUser() != null) {
            // 如果传入空列表，保持为空列表（表示查询清空标签的记录）
            if (request.getDiffTypeUser().isEmpty()) {
                // 保持为空列表，不进行归一化
            } else {
                request.setDiffTypeUser(normalizeDiffFlag(request.getDiffTypeUser()));
            }
        }
        request.setDiffTypeSystem(normalizeDiffFlag(request.getDiffTypeSystem()));

        // 5. 查询供应商编码列表（来自绑定表，支持模糊/精确匹配，支持 BSQ/ECM 双源）
        List<String> bsqVendorCodes = new ArrayList<>();
        List<String> ecmVendorCodes = new ArrayList<>();
        boolean vendorKeywordUnmatched = false;
        if (hasText(request.getVendorCodeKeyword())) {
            VendorQueryType vendorQueryType = request.getVendorQueryType();
            if (vendorQueryType == null) {
                // 未指定来源时，双向模糊各查一次（BSQ 和 ECM 都查）
                bsqVendorCodes = queryVendorCodes(request.getVendorCodeKeyword(), false, "BSQ", request.getPerspective());
                ecmVendorCodes = queryVendorCodes(request.getVendorCodeKeyword(), false, "ECM", request.getPerspective());
            } else {
                // 根据 vendorQueryType 决定来源（BSQ/ECM）和匹配方式（模糊/精确）
                boolean exact = vendorQueryType == VendorQueryType.BSQ_EXACT || vendorQueryType == VendorQueryType.ECM_EXACT;
                String source = (vendorQueryType == VendorQueryType.BSQ_EXACT || vendorQueryType == VendorQueryType.BSQ_FUZZY) ? "BSQ" : "ECM";
                List<String> codes = queryVendorCodes(request.getVendorCodeKeyword(), exact, source, request.getPerspective());
                if ("BSQ".equals(source)) {
                    bsqVendorCodes = codes;
                } else {
                    ecmVendorCodes = codes;
                }
            }
            // 标记供应商关键词是否未匹配到任何编码（用于上层快速返回空结果）
            vendorKeywordUnmatched = bsqVendorCodes.isEmpty() && ecmVendorCodes.isEmpty();
        }

        // 6. 查询仓库编码列表（根据仓库名称模糊匹配，优先 bsq 其后 ecm）
        List<String> warehouseCodes = null;
        if (hasText(request.getWarehouseName())) {
            warehouseCodes = selectWarehouseCodes(request.getWarehouseName(), request.getPerspective());
        }

        // 7. 归一化费用类型列表（多层级去重，保留code）
        List<String> effectiveFeeCodes = null;
        if (request.getFeeTypeLevel3List() != null && !request.getFeeTypeLevel3List().isEmpty()) {
            effectiveFeeCodes = normalizeFeeTypeList(request.getFeeTypeLevel3List(), "FEE");
        }

        // 8. 归一化业务类型列表（多层级去重）
        List<String> effectiveBizCodes = null;
        if (request.getBizTypeLevel3List() != null && !request.getBizTypeLevel3List().isEmpty()) {
            effectiveBizCodes = normalizeBizTypeList(request.getBizTypeLevel3List(), "BIZ");
        }

        return ReconQueryAssembleContext.builder()
                .dateColumn(dateColumn)
                .feeColumn(feeColumn)
                .platformOrderNoList(platformOrderNoList)
                .keyBusinessCodeList(keyBusinessCodeList)
                .trackingNoList(trackingNoList)
                .referenceOrderNoList(referenceOrderNoList)
                .overseasOrderNoList(overseasOrderNoList)
                .isaNoList(isaNoList)
                .arnNoList(arnNoList)
                .invoiceNoList(invoiceNoList)
                .bsqVendorCodes(bsqVendorCodes)
                .ecmVendorCodes(ecmVendorCodes)
                .warehouseCodes(warehouseCodes)
                .vendorKeywordUnmatched(vendorKeywordUnmatched)
                .effectiveFeeCodes(effectiveFeeCodes)
                .effectiveBizCodes(effectiveBizCodes)
                .build();
    }

    /**
     * 查询供应商编码列表
     * 
     * @param keyword 供应商关键词
     * @param exact 是否精确匹配（true=精确，false=模糊）
     * @param source 数据源："BSQ" 或 "ECM"
     * @param perspective 视角：账单或计提
     * @return 供应商编码列表（最多 RAW_LIMIT 条）
     */
    private List<String> queryVendorCodes(String keyword, boolean exact, String source, ReconPerspective perspective) {
        if (perspective == ReconPerspective.ACCRUAL) {
            return reconAccrualViewMapper.selectVendorCodes(keyword, exact, source, RAW_LIMIT);
        }
        return reconBillViewMapper.selectVendorCodes(keyword, exact, source, RAW_LIMIT);
    }

    /**
     * 查询仓库编码列表（根据仓库名称模糊匹配）
     * 
     * @param keyword 仓库名称关键词
     * @param perspective 视角：账单或计提
     * @return 仓库编码列表（最多 RAW_LIMIT 条），优先返回 BSQ 仓库，其后 ECM 仓库
     */
    private List<String> selectWarehouseCodes(String keyword, ReconPerspective perspective) {
        if (perspective == ReconPerspective.ACCRUAL) {
            return reconAccrualViewMapper.selectWarehouseCodes(keyword, RAW_LIMIT);
        }
        return reconBillViewMapper.selectWarehouseCodes(keyword, RAW_LIMIT);
    }

    /**
     * 将原始批量字段字符串拆分为列表
     * 
     * <p>处理逻辑：
     * <ul>
     *   <li>支持空格、逗号、中文逗号作为分隔符</li>
     *   <li>自动去重（使用 LinkedHashSet 保持顺序）</li>
     *   <li>限制最多 RAW_LIMIT 条，超出则抛异常</li>
     *   <li>空字符串或 null 返回 null</li>
     * </ul>
     * 
     * @param raw 原始字符串，如 "NO1,NO2 NO3，NO4"
     * @return 拆分后的列表，如 ["NO1", "NO2", "NO3", "NO4"]；如果为空则返回 null
     * @throws IllegalArgumentException 如果拆分后的条数超过 RAW_LIMIT
     */
    private static List<String> splitRawToList(String raw) {
        if (raw == null) {
            return null;
        }
        String trimmed = raw.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        String[] parts = RAW_SPLIT.split(trimmed);
        Set<String> uniq = new LinkedHashSet<>();
        for (String p : parts) {
            if (p == null) {
                continue;
            }
            String s = p.trim();
            if (s.isEmpty()) {
                continue;
            }
            uniq.add(s);
            if (uniq.size() > RAW_LIMIT) {
                throw new IllegalArgumentException("批量字段最多支持 " + RAW_LIMIT + " 条");
            }
        }
        if (uniq.isEmpty()) {
            return null;
        }
        return new ArrayList<>(uniq);
    }

    /**
     * 映射日期字段枚举为字符串（用于 XML 中的列名绑定）
     * 
     * <p>返回的枚举名称（如 "BILLING_DATE"）会在 XML 中转换为实际列名（如 "v.billing_date"），
     * 用于 WHERE 条件中的日期范围过滤。注意：排序已固定为 billing_date desc，不再使用此字段排序。
     * 
     * @param dateField 日期字段枚举（如 BILLING_DATE、ORDER_TIME 等）
     * @return 枚举名称字符串，如 "BILLING_DATE"；如果为 null 则返回 null
     */
    private static String mapDateColumn(ReconDateField dateField) {
        if (dateField == null) {
            return null;
        }
        return dateField.name(); // 返回枚举名称，如 "BILLING_DATE"
    }

    /**
     * 映射费用字段枚举为字符串（用于 XML 中的列名绑定）
     * 
     * <p>返回的枚举名称（如 "FEE_TYPE"）会在 XML 中转换为实际列名（如 "v.fee_type"），
     * 用于 WHERE 条件中的费用关键词过滤。
     * 
     * @param feeField 费用字段枚举（如 FEE_TYPE、FEE_NAME、FEE_ITEM）
     * @return 枚举名称字符串，如 "FEE_TYPE"；如果为 null 则返回 null
     */
    private static String mapFeeColumn(ReconFeeField feeField) {
        if (feeField == null) {
            return null;
        }
        return feeField.name(); // 返回枚举名称，如 "FEE_TYPE"
    }

    /**
     * 归一化差异标记列表
     * 
     * <p>将前端传入的差异标记（可能包含中文描述、英文 code 或混合）统一转换为英文 code。
     * 处理逻辑：
     * <ul>
     *   <li>如果已经是英文 code，直接保留</li>
     *   <li>如果是中文描述，转换为对应的英文 code</li>
     *   <li>如果未匹配到任何映射，保留原值（兼容扩展）</li>
     *   <li>自动去重（使用 LinkedHashSet 保持顺序）</li>
     * </ul>
     * 
     * <p>示例：
     * <ul>
     *   <li>输入：["AMOUNT_DIFF", "金额差异"]</li>
     *   <li>输出：["AMOUNT_DIFF"]（"金额差异" 被转换为 "AMOUNT_DIFF" 并去重）</li>
     * </ul>
     * 
     * @param raw 原始差异标记列表（可能包含中文/英文/混合）
     * @return 归一化后的英文 code 列表；如果为空则返回 null
     */
    private static List<String> normalizeDiffFlag(List<String> raw) {
        if (raw == null || raw.isEmpty()) {
            return raw;
        }
        LinkedHashSet<String> codes = new LinkedHashSet<>();
        for (String val : raw) {
            if (val == null) {
                continue;
            }
            String trimmed = val.trim();
            if (trimmed.isEmpty()) {
                continue;
            }
            if (DIFF_CODE_TO_TEXT.containsKey(trimmed)) {
                codes.add(trimmed);
                continue;
            }
            String code = DIFF_TEXT_TO_CODE.get(trimmed);
            if (code != null) {
                codes.add(code);
                continue;
            }
            // 未匹配保留原值，兼容扩展
            codes.add(trimmed);
        }
        return codes.isEmpty() ? null : new ArrayList<>(codes);
    }

    /**
     * 验证日期范围（限制起始日期在近6个月内）
     * 
     * <p>如果起始日期早于当前日期减去6个月，则抛出异常。
     * 如果起始日期为空或解析失败，则不进行验证（允许继续处理）。
     * 
     * @param request 查询请求
     * @throws IllegalArgumentException 如果起始日期早于近6个月
     */
    private static void validateDateRange(ReconQueryRequestBaseDTO request) {
        if (!hasText(request.getStartDate())) {
            return;
        }
        LocalDate start = parseDateSafe(request.getStartDate());
        if (start == null) {
            return;
        }
        LocalDate threshold = LocalDate.now().minusMonths(6);
        if (start.isBefore(threshold)) {
            throw new IllegalArgumentException("起始日期需在近6个月内");
        }
    }

    /**
     * 安全解析日期字符串
     * 
     * <p>如果字符串长度 >= 10，则截取前10位（yyyy-MM-dd 格式）进行解析。
     * 如果解析失败，返回 null（不抛异常）。
     * 
     * @param val 日期字符串（可能是 yyyy-MM-dd 或 yyyy-MM-dd HH:mm:ss 格式）
     * @return 解析后的 LocalDate；如果解析失败则返回 null
     */
    private static LocalDate parseDateSafe(String val) {
        try {
            String dateStr = val.length() >= 10 ? val.substring(0, 10) : val;
            return LocalDate.parse(dateStr);
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * 判断字符串是否有内容（非 null 且非空字符串）
     * 
     * @param s 待检查的字符串
     * @return true 如果有内容，false 如果为 null 或空字符串
     */
    private static boolean hasText(String s) {
        return s != null && !s.trim().isEmpty();
    }

    /**
     * 将ReconExportRequest转换为ReconSnapshotQueryRequest
     */
    private void handleDate(ReconQueryRequestBaseDTO request) {

        // 处理开始日期：设置为当天的起始时间（00:00:00）
        if (StringUtils.isNotBlank(request.getStartDate())) {
            Date start = DateUtils.getStartOfDay(request.getStartDate());
            request.setStartTime(start);
        }
        // 处理结束日期：设置为当天的最后一刻（23:59:59.999）
        if (StringUtils.isNotBlank(request.getEndDate())) {
            Date end = DateUtils.getEndOfDay(request.getEndDate());
            request.setEndTime(end);
        }
    }
    /**
     * 归一化费用类型列表（多层级去重，保留code）
     * 
     * <p>处理逻辑：
     * <ul>
     *   <li>查询 fee_accrual_fee_mapping_category 表，验证前端传入的 category_code 是否存在</li>
     *   <li>进行多层级归一化：如果传了三级，去掉被三级覆盖的二级和一级；如果传了二级，去掉被二级覆盖的一级</li>
     *   <li>返回归一化后的 category_code 列表</li>
     * </ul>
     * 
     * @param feeTypeLevel3List 前端传入的 category_code 列表
     * @param categoryType 分类类型："FEE"
     * @return 归一化后的 category_code 列表（去掉被子级覆盖的父级）；如果为空则返回 null
     */
    private List<String> normalizeFeeTypeList(List<String> feeTypeLevel3List, String categoryType) {
        if (feeTypeLevel3List == null || feeTypeLevel3List.isEmpty()) {
            return null;
        }

        // 1. 批量查询分类信息
        List<FeeAccrualFeeMappingCategory> categories = feeAccrualFeeMappingCategoryMapper.selectByCodesAndType(
                feeTypeLevel3List, categoryType);

        if (categories == null || categories.isEmpty()) {
            log.warn("费用类型归一化：未找到任何匹配的分类，codes={}", feeTypeLevel3List);
            return null;
        }

        // 2. 构建 code -> category 映射表
        Map<String, FeeAccrualFeeMappingCategory> codeToCategory = categories.stream()
                .collect(Collectors.toMap(
                        FeeAccrualFeeMappingCategory::getCategoryCode,
                        cat -> cat,
                        (v1, v2) -> v1
                ));

        // 3. 构建 id -> category 映射表（用于查找父级）
        Map<Long, FeeAccrualFeeMappingCategory> idToCategory = categories.stream()
                .filter(cat -> cat.getId() != null)
                .collect(Collectors.toMap(
                        FeeAccrualFeeMappingCategory::getId,
                        cat -> cat,
                        (v1, v2) -> v1
                ));

        // 4. 分离不同级别的 code
        List<String> level1Codes = new ArrayList<>();
        List<String> level2Codes = new ArrayList<>();
        List<String> level3Codes = new ArrayList<>();

        for (String code : feeTypeLevel3List) {
            FeeAccrualFeeMappingCategory category = codeToCategory.get(code);
            if (category == null) {
                log.warn("费用类型归一化：未找到分类信息，code={}，将跳过", code);
                continue;
            }
            Integer level = category.getCategoryLevel();
            if (level == null) {
                log.warn("费用类型归一化：分类层级为空，code={}，将跳过", code);
                continue;
            }
            if (level == 1) {
                level1Codes.add(code);
            } else if (level == 2) {
                level2Codes.add(code);
            } else if (level == 3) {
                level3Codes.add(code);
            }
        }

        // 5. 找出被三级覆盖的二级
        Set<String> coveredLevel2 = new HashSet<>();
        for (String level3Code : level3Codes) {
            FeeAccrualFeeMappingCategory category = codeToCategory.get(level3Code);
            if (category != null && category.getParentId() != null) {
                FeeAccrualFeeMappingCategory parent = idToCategory.get(category.getParentId());
                if (parent != null && parent.getCategoryLevel() != null && parent.getCategoryLevel() == 2) {
                    coveredLevel2.add(parent.getCategoryCode());
                }
            }
        }

        // 6. 找出被二级/三级覆盖的一级
        Set<String> coveredLevel1 = new HashSet<>();
        // 6.1 从二级中找出被覆盖的一级（排除已被三级覆盖的二级）
        for (String level2Code : level2Codes) {
            if (!coveredLevel2.contains(level2Code)) {
                FeeAccrualFeeMappingCategory category = codeToCategory.get(level2Code);
                if (category != null && category.getParentId() != null) {
                    FeeAccrualFeeMappingCategory parent = idToCategory.get(category.getParentId());
                    if (parent != null && parent.getCategoryLevel() != null && parent.getCategoryLevel() == 1) {
                        coveredLevel1.add(parent.getCategoryCode());
                    }
                }
            }
        }
        // 6.2 从三级中向上查找一级
        for (String level3Code : level3Codes) {
            FeeAccrualFeeMappingCategory category = codeToCategory.get(level3Code);
            if (category != null) {
                // 向上查找一级
                Long parentId = category.getParentId();
                while (parentId != null) {
                    FeeAccrualFeeMappingCategory parent = idToCategory.get(parentId);
                    if (parent == null) {
                        break;
                    }
                    if (parent.getCategoryLevel() != null && parent.getCategoryLevel() == 1) {
                        coveredLevel1.add(parent.getCategoryCode());
                        break;
                    }
                    parentId = parent.getParentId();
                }
            }
        }

        // 7. 构建最终的有效列表（保留 code）
        List<String> effectiveCodes = new ArrayList<>();
        // 7.1 添加所有三级
        effectiveCodes.addAll(level3Codes);
        // 7.2 添加未被覆盖的二级
        for (String code : level2Codes) {
            if (!coveredLevel2.contains(code)) {
                effectiveCodes.add(code);
            }
        }
        // 7.3 添加未被覆盖的一级
        for (String code : level1Codes) {
            if (!coveredLevel1.contains(code)) {
                effectiveCodes.add(code);
            }
        }

        return effectiveCodes.isEmpty() ? null : effectiveCodes;
    }

    /**
     * 归一化业务类型列表（多层级去重）
     * 
     * <p>处理逻辑：
     * <ul>
     *   <li>查询 fee_accrual_fee_mapping_category 表，判断每个 category_code 是几级</li>
     *   <li>进行多层级归一化：
     *     <ul>
     *       <li>如果传了三级，去掉被三级覆盖的二级和一级</li>
     *       <li>如果传了二级，去掉被二级覆盖的一级</li>
     *       <li>只保留"没有被更细粒度覆盖的父级"</li>
     *     </ul>
     *   </li>
     *   <li>返回归一化后的 category_code 列表</li>
     * </ul>
     * 
     * @param bizTypeLevel3List 前端传入的 category_code 列表
     * @param categoryType 分类类型："BIZ"
     * @return 归一化后的 category_code 列表（去掉被子级覆盖的父级）；如果为空则返回 null
     */
    private List<String> normalizeBizTypeList(List<String> bizTypeLevel3List, String categoryType) {
        if (bizTypeLevel3List == null || bizTypeLevel3List.isEmpty()) {
            return null;
        }

        // 1. 批量查询分类信息
        List<FeeAccrualFeeMappingCategory> categories = feeAccrualFeeMappingCategoryMapper.selectByCodesAndType(
                bizTypeLevel3List, categoryType);

        if (categories == null || categories.isEmpty()) {
            log.warn("业务类型归一化：未找到任何匹配的分类，codes={}", bizTypeLevel3List);
            return null;
        }

        // 2. 构建 code -> category 映射表
        Map<String, FeeAccrualFeeMappingCategory> codeToCategory = categories.stream()
                .collect(Collectors.toMap(
                        FeeAccrualFeeMappingCategory::getCategoryCode,
                        cat -> cat,
                        (v1, v2) -> v1
                ));

        // 3. 构建 id -> category 映射表（用于查找父级）
        Map<Long, FeeAccrualFeeMappingCategory> idToCategory = categories.stream()
                .filter(cat -> cat.getId() != null)
                .collect(Collectors.toMap(
                        FeeAccrualFeeMappingCategory::getId,
                        cat -> cat,
                        (v1, v2) -> v1
                ));

        // 4. 分离不同级别的 code
        List<String> level1Codes = new ArrayList<>();
        List<String> level2Codes = new ArrayList<>();
        List<String> level3Codes = new ArrayList<>();

        for (String code : bizTypeLevel3List) {
            FeeAccrualFeeMappingCategory category = codeToCategory.get(code);
            if (category == null) {
                log.warn("业务类型归一化：未找到分类信息，code={}，将跳过", code);
                continue;
            }
            Integer level = category.getCategoryLevel();
            if (level == null) {
                log.warn("业务类型归一化：分类层级为空，code={}，将跳过", code);
                continue;
            }
            if (level == 1) {
                level1Codes.add(code);
            } else if (level == 2) {
                level2Codes.add(code);
            } else if (level == 3) {
                level3Codes.add(code);
            }
        }

        // 5. 找出被三级覆盖的二级
        Set<String> coveredLevel2 = new HashSet<>();
        for (String level3Code : level3Codes) {
            FeeAccrualFeeMappingCategory category = codeToCategory.get(level3Code);
            if (category != null && category.getParentId() != null) {
                FeeAccrualFeeMappingCategory parent = idToCategory.get(category.getParentId());
                if (parent != null && parent.getCategoryLevel() != null && parent.getCategoryLevel() == 2) {
                    coveredLevel2.add(parent.getCategoryCode());
                }
            }
        }

        // 6. 找出被二级/三级覆盖的一级
        Set<String> coveredLevel1 = new HashSet<>();
        // 6.1 从二级中找出被覆盖的一级（排除已被三级覆盖的二级）
        for (String level2Code : level2Codes) {
            if (!coveredLevel2.contains(level2Code)) {
                FeeAccrualFeeMappingCategory category = codeToCategory.get(level2Code);
                if (category != null && category.getParentId() != null) {
                    FeeAccrualFeeMappingCategory parent = idToCategory.get(category.getParentId());
                    if (parent != null && parent.getCategoryLevel() != null && parent.getCategoryLevel() == 1) {
                        coveredLevel1.add(parent.getCategoryCode());
                    }
                }
            }
        }
        // 6.2 从三级中向上查找一级
        for (String level3Code : level3Codes) {
            FeeAccrualFeeMappingCategory category = codeToCategory.get(level3Code);
            if (category != null) {
                // 向上查找一级
                Long parentId = category.getParentId();
                while (parentId != null) {
                    FeeAccrualFeeMappingCategory parent = idToCategory.get(parentId);
                    if (parent == null) {
                        break;
                    }
                    if (parent.getCategoryLevel() != null && parent.getCategoryLevel() == 1) {
                        coveredLevel1.add(parent.getCategoryCode());
                        break;
                    }
                    parentId = parent.getParentId();
                }
            }
        }

        // 7. 构建最终的有效列表（保留 code）
        List<String> effectiveCodes = new ArrayList<>();
        // 7.1 添加所有三级
        effectiveCodes.addAll(level3Codes);
        // 7.2 添加未被覆盖的二级
        for (String code : level2Codes) {
            if (!coveredLevel2.contains(code)) {
                effectiveCodes.add(code);
            }
        }
        // 7.3 添加未被覆盖的一级
        for (String code : level1Codes) {
            if (!coveredLevel1.contains(code)) {
                effectiveCodes.add(code);
            }
        }

        return effectiveCodes.isEmpty() ? null : effectiveCodes;
    }

    /**
     * 静态初始化：构建差异类型的双向映射表
     * <ul>
     *   <li>DIFF_CODE_TO_TEXT：英文 code -> 中文描述（用于响应时翻译）</li>
     *   <li>DIFF_TEXT_TO_CODE：中文描述 -> 英文 code（用于请求时归一化）</li>
     * </ul>
     */
    static {
        Map<String, String> c2t = new HashMap<>();
        Map<String, String> t2c = new HashMap<>();
        for (DiffType type : DiffType.values()) {
            c2t.put(type.getCode(), type.getDesc());
            t2c.put(type.getDesc(), type.getCode());
        }
        DIFF_CODE_TO_TEXT = Collections.unmodifiableMap(c2t);
        DIFF_TEXT_TO_CODE = Collections.unmodifiableMap(t2c);
    }
}

