package org.bsq.tms.fee.modules.reconciliation.processor;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.fee.common.enums.StatusEnum;
import org.bsq.tms.fee.common.enums.YesNoEnum;
import org.bsq.tms.fee.modules.accrual.domain.entity.FeeAccrualDetail;
import org.bsq.tms.fee.modules.accrual.domain.entity.FeeAccrualFeeMapping;
import org.bsq.tms.fee.modules.accrual.domain.entity.FeeAccrualFeeMappingCategory;
import org.bsq.tms.fee.modules.accrual.domain.vo.FeeMappingListVO;
import org.bsq.tms.fee.modules.accrual.mapper.FeeAccrualFeeMappingMapper;
import org.bsq.tms.fee.modules.accrual.service.IFeeAccrualFeeMappingCategoryService;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 对账费用映射查询服务
 * 提供根据账单费用字段或计提明细查询费用映射并转换为 FeeMappingListVO 的功能
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ReconFeeMappingQueryService {

    private final FeeAccrualFeeMappingMapper feeAccrualFeeMappingMapper;
    private final IFeeAccrualFeeMappingCategoryService feeAccrualFeeMappingCategoryService;
    private final ReconConfigLoader reconConfigLoader;

    /**
     * 根据 spCode, feeItem, feeType, feeName, unit 查询费用映射并转换为 FeeMappingListVO
     * 抽取自 FeeMappingServiceImpl#pageList 的核心逻辑
     * 
     * @param spCode 倍思奇服务商编码（base_bestqi_supplier.code）
     * @param feeItem 费用项（对应 fee_mapping.charge_item，对应 storage_bill_wide.fee_item）
     * @param feeType 费用类型（对应 fee_mapping.fee_type，对应 storage_bill_wide.fee_type）
     * @param feeName 费用名称（对应 fee_mapping.fee_name，对应 storage_bill_wide.fee_name）
     * @param unit 计费单位（对应 fee_mapping.unit，对应 storage_bill_wide.billing_unit）
     *             如果为空（null、空字符串、"/"），则匹配 fee_mapping.unit 为空的记录
     * @return FeeMappingListVO，包含 bsqFeeLevel1Name, bsqFeeLevel2Name, bsqFeeMinDimensionName，如果未找到返回null
     */
    public FeeMappingListVO getFeeMappingByBillFee(String spCode, String feeItem, 
                                                   String feeType, String feeName, String unit) {
        // 验证必需参数
        if (StrUtil.isBlank(spCode) || StrUtil.isBlank(feeItem) 
                || StrUtil.isBlank(feeType) || StrUtil.isBlank(feeName)) {
            log.debug("参数不完整，无法转换: spCode={}, feeItem={}, feeType={}, feeName={}, unit={}", 
                    spCode, feeItem, feeType, feeName, unit);
            return null;
        }

        // 2. 查询费用映射表（根据 spCode, chargeItem, feeType, feeName, unit）
        LambdaQueryWrapper<FeeAccrualFeeMapping> mappingWrapper = new LambdaQueryWrapper<>();
        mappingWrapper.eq(FeeAccrualFeeMapping::getSpCode, spCode)
                .eq(FeeAccrualFeeMapping::getChargeItem, feeItem)
                .eq(FeeAccrualFeeMapping::getFeeType, feeType)
                .eq(FeeAccrualFeeMapping::getFeeName, feeName)
                .eq(FeeAccrualFeeMapping::getStatus, StatusEnum.ENABLED.getCode())
                .eq(FeeAccrualFeeMapping::getIsDeleted, YesNoEnum.NO.getCode());
        
        FeeAccrualFeeMapping mapping;
        if (isUnitEmpty(unit)) {
            // unit 为空时，查询少量记录在应用层过滤
            List<FeeAccrualFeeMapping> mappings = feeAccrualFeeMappingMapper.selectList(mappingWrapper);
            mapping = Optional.ofNullable(mappings).orElse(Collections.emptyList()).stream()
                    .filter(m -> isUnitEmpty(m.getUnit()))
                    .findFirst()
                    .orElse(null);
        } else {
            // unit 不为空时，在SQL中精确匹配
            mappingWrapper.eq(FeeAccrualFeeMapping::getUnit, unit)
                    .last("LIMIT 1");
            mapping = feeAccrualFeeMappingMapper.selectOne(mappingWrapper);
        }
        
        if (mapping == null || StrUtil.isBlank(mapping.getBsqFeeCode())) {
            log.debug("未找到费用映射: spCode={}, feeItem={}, feeType={}, feeName={}, unit={}", 
                    spCode, feeItem, feeType, feeName, unit);
            return null;
        }

        String bsqFeeCode = mapping.getBsqFeeCode();
        return buildFeeMappingListVO(mapping, bsqFeeCode);
    }
    
    /**
     * 判断 unit 是否为空
     * 空值包括：null、空字符串、"/"
     * 
     * @param unit 计费单位
     * @return true 如果 unit 为空，false 否则
     */
    private boolean isUnitEmpty(String unit) {
        return StrUtil.isBlank(unit) || "/".equals(unit);
    }

    /**
     * 构建 FeeMappingListVO（抽取公共逻辑）
     */
    private FeeMappingListVO buildFeeMappingListVO(FeeAccrualFeeMapping mapping, String bsqFeeCode) {
        // 3. 查询费用分类表，获取 category_path
        LambdaQueryWrapper<FeeAccrualFeeMappingCategory> categoryWrapper = new LambdaQueryWrapper<>();
        categoryWrapper.eq(FeeAccrualFeeMappingCategory::getCategoryCode, bsqFeeCode)
                .eq(FeeAccrualFeeMappingCategory::getCategoryType, "FEE")
                .eq(FeeAccrualFeeMappingCategory::getStatus, StatusEnum.ENABLED.getCode())
                .eq(FeeAccrualFeeMappingCategory::getIsDeleted, YesNoEnum.NO.getCode())
                .select(FeeAccrualFeeMappingCategory::getCategoryPath)
                .last("LIMIT 1");

        FeeAccrualFeeMappingCategory category = feeAccrualFeeMappingCategoryService.getOne(categoryWrapper);
        if (category == null || StrUtil.isBlank(category.getCategoryPath())) {
            log.debug("未找到费用分类: bsqFeeCode={}", bsqFeeCode);
            return null;
        }

        String bsqCategoryPath = category.getCategoryPath();

        // 4. 解析 category_path 获取 category codes
        Set<String> categoryCodes = new HashSet<>();
        if (StrUtil.isNotBlank(bsqCategoryPath)) {
            String[] pathParts = bsqCategoryPath.split("/");
            for (String part : pathParts) {
                if (StrUtil.isNotBlank(part)) {
                    categoryCodes.add(part.trim());
                }
            }
        }

        // 5. 批量查询 category_code 对应的 category_name
        Map<String, String> codeToNameMap = new HashMap<>();
        if (!categoryCodes.isEmpty()) {
            LambdaQueryWrapper<FeeAccrualFeeMappingCategory> nameWrapper = new LambdaQueryWrapper<>();
            nameWrapper.in(FeeAccrualFeeMappingCategory::getCategoryCode, categoryCodes)
                    .eq(FeeAccrualFeeMappingCategory::getCategoryType, "FEE")
                    .eq(FeeAccrualFeeMappingCategory::getStatus, StatusEnum.ENABLED.getCode())
                    .eq(FeeAccrualFeeMappingCategory::getIsDeleted, YesNoEnum.NO.getCode())
                    .select(FeeAccrualFeeMappingCategory::getCategoryCode, 
                            FeeAccrualFeeMappingCategory::getCategoryName);

            List<FeeAccrualFeeMappingCategory> categories = feeAccrualFeeMappingCategoryService.list(nameWrapper);
            codeToNameMap = categories.stream()
                    .collect(Collectors.toMap(
                            FeeAccrualFeeMappingCategory::getCategoryCode,
                            FeeAccrualFeeMappingCategory::getCategoryName,
                            (v1, v2) -> v1  // 如果有重复，保留第一个
                    ));
        }

        // 6. 构建 FeeMappingListVO（参考 FeeMappingServiceImpl#pageList 的逻辑）
        FeeMappingListVO vo = new FeeMappingListVO();
        vo.setId(mapping.getId());
        vo.setSpCode(mapping.getSpCode());
        vo.setChargeItem(mapping.getChargeItem());
        vo.setFeeType(mapping.getFeeType());
        vo.setFeeName(mapping.getFeeName());
        vo.setUnit(mapping.getUnit());
        vo.setBsqFeeCode(mapping.getBsqFeeCode());
        vo.setFinanceCategoryCode(mapping.getFinanceCategoryCode());
        vo.setStatus(mapping.getStatus());
        vo.setUpdatedTime(mapping.getUpdatedTime());

        // 解析 BSQ 费用分类的 category_path，并转换为 category_name
        // bsqFeeLevel1Name, bsqFeeLevel2Name, bsqFeeMinDimensionName 分别对应 fee_accrual_detail 的 
        // fee_type_level1, fee_type_level2, fee_dimension
        if (StrUtil.isNotBlank(bsqCategoryPath)) {
            String[] pathParts = bsqCategoryPath.split("/");
            if (pathParts.length >= 1) {
                String code = pathParts[0].trim();
                vo.setBsqFeeLevel1Code(code);  // 保存编码
                vo.setBsqFeeLevel1Name(codeToNameMap.getOrDefault(code, code));  // 优先使用 name，找不到则使用 code
            }
            if (pathParts.length >= 2) {
                String code = pathParts[1].trim();
                vo.setBsqFeeLevel2Code(code);  // 保存编码
                vo.setBsqFeeLevel2Name(codeToNameMap.getOrDefault(code, code));
            }
            if (pathParts.length >= 3) {
                String code = pathParts[2].trim();
                vo.setBsqFeeMinDimensionName(codeToNameMap.getOrDefault(code, code));
            }
        }

        return vo;
    }
}

