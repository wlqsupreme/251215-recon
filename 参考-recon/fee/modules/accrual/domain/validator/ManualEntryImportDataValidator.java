package org.bsq.tms.fee.modules.accrual.domain.validator;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.fee.common.enums.FeeMappingEnums;
import org.bsq.tms.fee.common.enums.StatusEnum;
import org.bsq.tms.fee.common.enums.YesNoEnum;
import org.bsq.tms.fee.modules.accrual.domain.entity.FeeAccrualFeeMappingCategory;
import org.bsq.tms.fee.modules.accrual.domain.dto.ManualEntryImportDTO;
import org.bsq.tms.fee.modules.accrual.service.IFeeAccrualFeeMappingCategoryService;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.regex.Pattern;

/**
 * 费用补录导入数据校验器
 * 
 * @author tms
 * @since 2025-11-19
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ManualEntryImportDataValidator {

    private final IFeeAccrualFeeMappingCategoryService categoryService;
    private final Map<String, CategoryData> categoryDataCache = new HashMap<>();

    // 日期格式
    private static final String[] DATE_PATTERNS = {"yyyy-MM-dd", "yyyy/MM/dd"};

    // 数字格式校验
    private static final Pattern NUMBER_PATTERN = Pattern.compile("^\\d+(\\.\\d+)?$");

    /**
     * 校验必填字段
     */
    public void validateRequiredFields(ManualEntryImportDTO dto) {
        if (StrUtil.isBlank(dto.getBillingDate())) {
            dto.addError("计费时间不能为空");
        }
        if (StrUtil.isBlank(dto.getCountry())) {
            dto.addError("国家不能为空");
        }
        if (StrUtil.isBlank(dto.getWarehouse())) {
            dto.addError("仓库不能为空");
        }
        if (StrUtil.isBlank(dto.getChannel())) {
            dto.addError("销售渠道不能为空");
        }
        if (StrUtil.isBlank(dto.getCurrency())) {
            dto.addError("币种不能为空");
        }
        if (StrUtil.isBlank(dto.getItem())) {
            dto.addError("item不能为空");
        }
        if (StrUtil.isBlank(dto.getQuantity())) {
            dto.addError("计费数量不能为空");
        }
        if (StrUtil.isBlank(dto.getUnit())) {
            dto.addError("单位不能为空");
        }
        if (StrUtil.isBlank(dto.getTotalAmount())) {
            dto.addError("费用总价不能为空");
        }
        if (StrUtil.isBlank(dto.getBizTypeLevel1())) {
            dto.addError("一级业务类型不能为空");
        }
        if (StrUtil.isBlank(dto.getBizTypeLevel2())) {
            dto.addError("二级业务类型不能为空");
        }
        if (StrUtil.isAllBlank(dto.getSystemOutboundNo(), dto.getOverseasOrderNo(), dto.getPlatformOrderNo(), dto.getIsa())) {
            dto.addError("【出库单号+订单号+海外仓单号+ISA号】不能都为空");
        }
    }

    /**
     * 校验计费时间格式
     */
    public void validateBillingDate(ManualEntryImportDTO dto) {
        if (StrUtil.isBlank(dto.getBillingDate())) {
            return; // 必填校验已处理
        }

        Date parsedDate = null;
        for (String pattern : DATE_PATTERNS) {
            try {
                SimpleDateFormat sdf = new SimpleDateFormat(pattern);
                sdf.setLenient(false);
                parsedDate = sdf.parse(dto.getBillingDate().trim());
                break;
            } catch (ParseException e) {
                // 继续尝试下一个格式
            }
        }

        if (parsedDate == null) {
            dto.addError("计费时间格式不正确，支持格式：yyyy-MM-dd、yyyy/MM/dd");
        } else {
            // 校验计费时间不能超过当前时间前后一个月的范围
            Date currentDate = new Date();
            LocalDate billingDate = parsedDate.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
            LocalDate today = currentDate.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
            if(billingDate.isAfter(today)){
                dto.addError("补录单计费时间不能超过当前时间");
            } else {
                dto.setParsedBillingDate(parsedDate);
            }
        }
    }

    /**
     * 校验数字格式（计费数量、费用单价、总费用）
     */
    public void validateNumberFields(ManualEntryImportDTO dto) {
        // 校验计费数量
        if (StrUtil.isNotBlank(dto.getQuantity())) {
            if (!NUMBER_PATTERN.matcher(dto.getQuantity().trim()).matches()) {
                dto.addError("计费数量必须为数字");
            } else {
                try {
                    BigDecimal quantity = new BigDecimal(dto.getQuantity().trim());
                    if (quantity.compareTo(BigDecimal.ZERO) <= 0) {
                        dto.addError("计费数量必须大于0");
                    } else if (quantity.stripTrailingZeros().scale() > 0) {
                        dto.addError("计费数量必须为整数");
                    } else {
                        dto.setParsedQuantity(quantity);
                    }
                } catch (NumberFormatException e) {
                    dto.addError("计费数量格式不正确");
                }
            }
        }

        // 校验费用总价
        if (StrUtil.isNotBlank(dto.getTotalAmount())) {
            try {
                BigDecimal totalAmount = new BigDecimal(dto.getTotalAmount().trim());
                if (totalAmount.compareTo(BigDecimal.ZERO) == 0) {
                    dto.addError("费用总价必须不能为0");
                } else {
                    dto.setParsedTotalAmount(totalAmount.setScale(10, RoundingMode.HALF_UP));
                }
            } catch (NumberFormatException e) {
                dto.addError("费用总价必须为数字");
            }
        }
    }

    /**
     * 校验国家（支持country_en和country_cn）
     */
    public void validateCountry(ManualEntryImportDTO dto, Map<String, String> countryMapping) {
        if (StrUtil.isBlank(dto.getCountry())) {
            return; // 必填校验已处理
        }

        String country = dto.getCountry().trim();
        String countryCode = countryMapping.get(country);
        
        if (StrUtil.isBlank(countryCode)) {
            dto.addError(String.format("国家【%s】不存在", country));
        } else {
            dto.setCountryCode(countryCode);
        }
    }

    /**
     * 校验仓库
     */
    public void validateWarehouse(ManualEntryImportDTO dto, Map<String, String> warehouseMapping) {
        if (StrUtil.isBlank(dto.getWarehouse())) {
            return; // 必填校验已处理
        }

        String warehouse = dto.getWarehouse().trim();
        String warehouseCode = warehouseMapping.get(warehouse);
        
        if (StrUtil.isBlank(warehouseCode)) {
            dto.addError(String.format("仓库【%s】不存在", warehouse));
        } else {
            dto.setWarehouseCode(warehouseCode);
        }
    }

    /**
     * 校验销售渠道
     */
    public void validateChannel(ManualEntryImportDTO dto, Map<String, String> channelMapping) {
        if (StrUtil.isBlank(dto.getChannel())) {
            return; // 必填校验已处理
        }

        String channel = dto.getChannel().trim();
        String channelCode = channelMapping.get(channel);
        
        if (StrUtil.isBlank(channelCode)) {
            dto.addError(String.format("销售渠道【%s】不存在", channel));
        } else {
            dto.setChannelCode(channelCode);
        }
    }

    /**
     * 校验店铺
     */
    public void validateShop(ManualEntryImportDTO dto, Map<String, String> shopMapping) {
        if (StrUtil.isBlank(dto.getShop())) {
            return; // 非必填
        }

        String shop = dto.getShop().trim();
        String shopCode = shopMapping.get(shop);
        
        if (StrUtil.isBlank(shopCode)) {
            dto.addError(String.format("店铺【%s】不存在", shop));
        } else {
            dto.setShopCode(shopCode);
        }
    }

    /**
     * 校验币种
     */
    public void validateCurrency(ManualEntryImportDTO dto, Set<String> validCurrencies) {
        if (StrUtil.isBlank(dto.getCurrency())) {
            return; // 必填校验已处理
        }

        String currency = dto.getCurrency().trim();
        if (!validCurrencies.contains(currency)) {
            dto.addError(String.format("币种【%s】不合法", currency));
        }
    }

    /**
     * 校验单位
     */
    public void validateUnit(ManualEntryImportDTO dto, Set<String> validUnits) {
        if (StrUtil.isBlank(dto.getUnit())) {
            return; // 必填校验已处理
        }

        String unit = dto.getUnit().trim();
        if (!validUnits.contains(unit)) {
            dto.addError(String.format("单位【%s】不合法", unit));
        }
    }

    /**
     * 校验海外仓SKU和item的映射关系
     */
    public void validateSkuItemMapping(ManualEntryImportDTO dto, Map<String, Set<String>> skuItemMapping) {
        if (StrUtil.isBlank(dto.getItem())) {
            return; // 必填校验已处理
        }

        String item = dto.getItem().trim();
        String overseasSku = StrUtil.isBlank(dto.getOverseasSku()) ? null : dto.getOverseasSku().trim();

        // 校验item是否存在
        boolean itemExists = skuItemMapping.values().stream()
                .anyMatch(items -> items.contains(item));
        
        if (!itemExists) {
            dto.addError(String.format("item【%s】不存在", item));
            return;
        }

        // 如果海外仓SKU为空，但填写了item，则根据映射反查并回填海外仓SKU
        if (StrUtil.isBlank(overseasSku)) {
            for (Map.Entry<String, Set<String>> entry : skuItemMapping.entrySet()) {
                Set<String> items = entry.getValue();
                if (items != null && items.contains(item)) {
                    overseasSku = entry.getKey();
                    dto.setOverseasSku(overseasSku);
                    break;
                }
            }
        }

        // 如果填写了海外仓SKU，需要校验SKU和item的映射关系
        if (StrUtil.isNotBlank(overseasSku)) {
            Set<String> validItems = skuItemMapping.get(overseasSku);
            if (validItems == null || !validItems.contains(item)) {
                dto.addError(String.format("海外仓SKU【%s】和item【%s】不匹配", overseasSku, item));
            }
        }
    }


    /**
     * 校验费用分类级联关系
     */
    public void validateFeeCategoryHierarchy(ManualEntryImportDTO dto) {
        // 如果没有填写费用分类，跳过校验
        if (StrUtil.isBlank(dto.getFeeTypeLevel1()) && 
            StrUtil.isBlank(dto.getFeeTypeLevel2()) && 
            StrUtil.isBlank(dto.getFeeTypeLevel3())) {
            return;
        }

        // 校验费用类型完整性：如果填写了任何一个费用类型，则三个都必须填写
        boolean hasFeeType1 = StrUtil.isNotBlank(dto.getFeeTypeLevel1());
        boolean hasFeeType2 = StrUtil.isNotBlank(dto.getFeeTypeLevel2());
        boolean hasFeeType3 = StrUtil.isNotBlank(dto.getFeeTypeLevel3());
        
        if (hasFeeType1 || hasFeeType2 || hasFeeType3) {
            if (!hasFeeType1) {
                dto.addError("费用类型不全，一级费用类型不能为空");
                return;
            }
            if (!hasFeeType2) {
                dto.addError("费用类型不全，二级费用类型不能为空");
                return;
            }
            if (!hasFeeType3) {
                dto.addError("费用类型不全，计提费用项不能为空");
                return;
            }
        }

        validateCategoryHierarchy(dto,
                FeeMappingEnums.CategoryType.FEE.getCode(),
                dto.getFeeTypeLevel1(),
                dto.getFeeTypeLevel2(),
                dto.getFeeTypeLevel3(),
                "一级费用类型",
                "二级费用类型",
                "计提费用项",
                (level1Code, level2Code, level3Code) -> {
                    dto.setFeeTypeLevel1Code(level1Code);
                    dto.setFeeTypeLevel2Code(level2Code);
                    dto.setFeeTypeLevel3Code(level3Code);
                });
    }

    /**
     * 校验业务分类级联关系
     */
    public void validateBizCategoryHierarchy(ManualEntryImportDTO dto) {
        validateCategoryHierarchy(dto,
                FeeMappingEnums.CategoryType.BIZ.getCode(),
                dto.getBizTypeLevel1(),
                dto.getBizTypeLevel2(),
                dto.getBizTypeLevel3(),
                "一级业务类型",
                "二级业务类型",
                "三级业务类型",
                (level1Code, level2Code, level3Code) -> {
                    dto.setBizTypeLevel1Code(level1Code);
                    dto.setBizTypeLevel2Code(level2Code);
                    dto.setBizTypeLevel3Code(level3Code);
                });
    }
    
    public void preloadCategoryData(String... categoryTypes) {
        categoryDataCache.clear();
        for (String categoryType : categoryTypes) {
            categoryDataCache.put(categoryType, loadCategoryData(categoryType));
        }
    }

    public void clearCategoryData() {
        categoryDataCache.clear();
    }

    private void validateCategoryHierarchy(ManualEntryImportDTO dto,
                                           String categoryType,
                                           String level1Name,
                                           String level2Name,
                                           String level3Name,
                                           String level1Label,
                                           String level2Label,
                                           String level3Label,
                                           CategoryCodeConsumer codeConsumer) {
        CategoryData categoryData = categoryDataCache.computeIfAbsent(categoryType, this::loadCategoryData);
        if (!categoryData.hasData()) {
            dto.addError(String.format("%s未配置或未启用", level3Label));
            return;
        }

        String trimmedLevel1 = StrUtil.trim(level1Name);
        String trimmedLevel2 = StrUtil.trim(level2Name);
        String trimmedLevel3 = StrUtil.trim(level3Name);

        if (StrUtil.isNotBlank(trimmedLevel3)) {
            // 查找所有匹配的三级分类
            List<FeeAccrualFeeMappingCategory> matchingLevel3Categories = categoryData.getAllByLevelAndName(3, trimmedLevel3);
            if (CollUtil.isEmpty(matchingLevel3Categories)) {
                dto.addError(String.format("%s【%s】不存在", level3Label, trimmedLevel3));
                return;
            }

            // 如果指定了一级和二级分类，则按照完整路径查找
            if (StrUtil.isNotBlank(trimmedLevel1) && StrUtil.isNotBlank(trimmedLevel2)) {
                FeeAccrualFeeMappingCategory matchedCategory = findCategoryByFullPath(categoryData, 
                        trimmedLevel1, trimmedLevel2, trimmedLevel3);
                
                if (matchedCategory == null) {
                    // 提供所有可能的正确路径
                    List<String> validPaths = getValidPathsForLevel3(categoryData, matchingLevel3Categories);
                    String pathsStr = String.join("；", validPaths);
                    dto.addError(String.format("业务类型层级关系不匹配。【%s】的正确路径为：%s", 
                            trimmedLevel3, pathsStr));
                    return;
                }
                
                FeeAccrualFeeMappingCategory level2Category = categoryData.getById(matchedCategory.getParentId());
                FeeAccrualFeeMappingCategory level1Category = categoryData.getById(level2Category.getParentId());
                
                codeConsumer.accept(level1Category.getCategoryCode(),
                        level2Category.getCategoryCode(),
                        matchedCategory.getCategoryCode());
                return;
            }

            // 如果只填写了三级分类，使用第一个匹配的
            FeeAccrualFeeMappingCategory level3Category = matchingLevel3Categories.get(0);
            FeeAccrualFeeMappingCategory level2Category = categoryData.getById(level3Category.getParentId());
            if (level2Category == null) {
                dto.addError(String.format("%s【%s】未找到父级分类", level3Label, trimmedLevel3));
                return;
            }
            if (StrUtil.isNotBlank(trimmedLevel2) && !level2Category.getCategoryName().equals(trimmedLevel2)) {
                dto.addError(String.format("%s【%s】与%s的级联关系不匹配，应为【%s】",
                        level2Label, trimmedLevel2, level3Label, level2Category.getCategoryName()));
                return;
            }

            FeeAccrualFeeMappingCategory level1Category = categoryData.getById(level2Category.getParentId());
            if (level1Category == null) {
                dto.addError(String.format("%s【%s】未找到父级分类", level2Label, level2Category.getCategoryName()));
                return;
            }
            if (StrUtil.isNotBlank(trimmedLevel1) && !level1Category.getCategoryName().equals(trimmedLevel1)) {
                dto.addError(String.format("%s【%s】与%s的级联关系不匹配，应为【%s】",
                        level1Label, trimmedLevel1, level3Label, level1Category.getCategoryName()));
                return;
            }

            codeConsumer.accept(level1Category.getCategoryCode(),
                    level2Category.getCategoryCode(),
                    level3Category.getCategoryCode());
            return;
        }

        if (StrUtil.isNotBlank(trimmedLevel2)) {
            FeeAccrualFeeMappingCategory level2Category = categoryData.getByLevelAndName(2, trimmedLevel2);
            if (level2Category == null) {
                dto.addError(String.format("%s【%s】不存在", level2Label, trimmedLevel2));
                return;
            }

            FeeAccrualFeeMappingCategory level1Category = categoryData.getById(level2Category.getParentId());
            if (level1Category == null) {
                dto.addError(String.format("%s【%s】未找到父级分类", level2Label, trimmedLevel2));
                return;
            }
            if (StrUtil.isNotBlank(trimmedLevel1) && !level1Category.getCategoryName().equals(trimmedLevel1)) {
                dto.addError(String.format("%s【%s】与%s的级联关系不匹配，应为【%s】",
                        level1Label, trimmedLevel1, level2Label, level1Category.getCategoryName()));
                return;
            }

            codeConsumer.accept(level1Category.getCategoryCode(),
                    level2Category.getCategoryCode(),
                    null);
            return;
        }

        if (StrUtil.isNotBlank(trimmedLevel1)) {
            FeeAccrualFeeMappingCategory level1Category = categoryData.getByLevelAndName(1, trimmedLevel1);
            if (level1Category == null) {
                dto.addError(String.format("%s【%s】不存在", level1Label, trimmedLevel1));
                return;
            }

            codeConsumer.accept(level1Category.getCategoryCode(), null, null);
        }
    }

    private CategoryData loadCategoryData(String categoryType) {
        LambdaQueryWrapper<FeeAccrualFeeMappingCategory> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(FeeAccrualFeeMappingCategory::getCategoryType, categoryType)
                .eq(FeeAccrualFeeMappingCategory::getStatus, StatusEnum.ENABLED.getCode())
                .eq(FeeAccrualFeeMappingCategory::getIsDeleted, YesNoEnum.NO.getCode());

        List<FeeAccrualFeeMappingCategory> categories = categoryService.list(queryWrapper);
        return new CategoryData(categories);
    }

    /**
     * 根据完整路径查找分类
     */
    private FeeAccrualFeeMappingCategory findCategoryByFullPath(CategoryData categoryData, 
                                                                String level1Name, String level2Name, String level3Name) {
        List<FeeAccrualFeeMappingCategory> level3Categories = categoryData.getAllByLevelAndName(3, level3Name);
        
        for (FeeAccrualFeeMappingCategory level3Category : level3Categories) {
            FeeAccrualFeeMappingCategory level2Category = categoryData.getById(level3Category.getParentId());
            if (level2Category != null && level2Category.getCategoryName().equals(level2Name)) {
                FeeAccrualFeeMappingCategory level1Category = categoryData.getById(level2Category.getParentId());
                if (level1Category != null && level1Category.getCategoryName().equals(level1Name)) {
                    return level3Category;
                }
            }
        }
        return null;
    }

    /**
     * 获取三级分类的所有有效路径
     */
    private List<String> getValidPathsForLevel3(CategoryData categoryData, 
                                               List<FeeAccrualFeeMappingCategory> level3Categories) {
        List<String> paths = new ArrayList<>();
        
        for (FeeAccrualFeeMappingCategory level3Category : level3Categories) {
            FeeAccrualFeeMappingCategory level2Category = categoryData.getById(level3Category.getParentId());
            if (level2Category != null) {
                FeeAccrualFeeMappingCategory level1Category = categoryData.getById(level2Category.getParentId());
                if (level1Category != null) {
                    String path = String.format("%s -> %s -> %s", 
                            level1Category.getCategoryName(),
                            level2Category.getCategoryName(),
                            level3Category.getCategoryName());
                    paths.add(path);
                }
            }
        }
        return paths;
    }

    @FunctionalInterface
    private interface CategoryCodeConsumer {
        void accept(String level1Code, String level2Code, String level3Code);
    }

    private static class CategoryData {
        private final Map<Integer, Map<String, List<FeeAccrualFeeMappingCategory>>> levelNameMap = new HashMap<>();
        private final Map<Long, FeeAccrualFeeMappingCategory> idMap = new HashMap<>();

        CategoryData(List<FeeAccrualFeeMappingCategory> categories) {
            if (CollUtil.isEmpty(categories)) {
                return;
            }
            for (FeeAccrualFeeMappingCategory category : categories) {
                levelNameMap
                        .computeIfAbsent(category.getCategoryLevel(), key -> new HashMap<>())
                        .computeIfAbsent(category.getCategoryName(), key -> new ArrayList<>())
                        .add(category);
                if (category.getId() != null) {
                    idMap.put(category.getId(), category);
                }
            }
        }

        boolean hasData() {
            return CollUtil.isNotEmpty(levelNameMap);
        }

        FeeAccrualFeeMappingCategory getByLevelAndName(int level, String name) {
            Map<String, List<FeeAccrualFeeMappingCategory>> nameMap = levelNameMap.get(level);
            if (CollUtil.isEmpty(nameMap)) {
                return null;
            }
            List<FeeAccrualFeeMappingCategory> categories = nameMap.get(name);
            return CollUtil.isEmpty(categories) ? null : categories.get(0);
        }

        List<FeeAccrualFeeMappingCategory> getAllByLevelAndName(int level, String name) {
            Map<String, List<FeeAccrualFeeMappingCategory>> nameMap = levelNameMap.get(level);
            if (CollUtil.isEmpty(nameMap)) {
                return Collections.emptyList();
            }
            List<FeeAccrualFeeMappingCategory> categories = nameMap.get(name);
            return categories == null ? Collections.emptyList() : new ArrayList<>(categories);
        }

        FeeAccrualFeeMappingCategory getById(Long id) {
            if (id == null) {
                return null;
            }
            return idMap.get(id);
        }
    }

}
