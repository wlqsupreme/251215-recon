package org.bsq.tms.fee.modules.pricecard.validator;

import com.google.common.collect.Maps;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.bsq.tms.fee.common.constants.ImportErrorMessages;
import org.bsq.tms.fee.modules.pricecard.domain.dto.WarehousePriceCardImportDTO;
import org.bsq.tms.fee.modules.pricecard.domain.entity.PriceCardConditionDict;
import org.bsq.tms.fee.common.enums.BillingUnitEnum;
import org.bsq.tms.fee.common.enums.DisplayTypeEnum;
import org.bsq.tms.fee.common.enums.FeeCategoryEnum;
import org.bsq.tms.fee.common.enums.StorageAgeUnitEnum;
import org.bsq.tms.fee.modules.storage.processor.StorageAgeProcessor;
import org.bsq.tms.fee.modules.pricecard.service.IPriceCardConditionDictService;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.*;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * 仓库价卡校验器
 *
 * <p>主要用于导入场景，校验中文值并转换为code值。
 * <p>批量编辑场景可复用部分方法（如必填字段、数值字段、计费条件等校验），
 * 但字典值校验需要单独实现（批量编辑传入的是code，导入传入的是中文）。
 */
@Component
@Slf4j
public class WarehousePriceCardValidator {

    @Resource
    private IPriceCardConditionDictService priceCardConditionDictService;

    // 字典code常量
    public static final String DICT_FEE_CATEGORY = "price_card_fee_category";
    public static final String DICT_FEE_ITEM = "price_card_fee_item";
    public static final String DICT_INBOUND_ATTR = "price_card_inbound_attribute";
    public static final String DICT_TRANSPORT_MODE = "price_card_international_transport";
    public static final String DICT_INBOUND_MODE = "price_card_inbound_method";
    public static final String DICT_INVENTORY_TYPE = "price_card_inventory_type";
    public static final String DICT_DELIVERY_MODE = "price_card_delivery_method";
    public static final String DICT_ORDER_ATTR = "price_card_order_attribute";
    public static final String DICT_BILLING_UNIT = "price_card_billing_unit";

    // 所有需要的字典code列表（用于校验）
    public static final List<String> DICT_CODES_FOR_VALIDATION = Arrays.asList(
            DICT_FEE_CATEGORY,
            DICT_INBOUND_ATTR,
            DICT_TRANSPORT_MODE,
            DICT_INBOUND_MODE,
            DICT_INVENTORY_TYPE,
            DICT_DELIVERY_MODE,
            DICT_ORDER_ATTR,
            DICT_BILLING_UNIT
    );

    // 所有需要的字典code列表（包含计费单位，用于中文转code）
    public static final List<String> DICT_CODES_WITH_BILLING_UNIT = Arrays.asList(
            DICT_FEE_CATEGORY,
            DICT_FEE_ITEM,
            DICT_INBOUND_ATTR,
            DICT_TRANSPORT_MODE,
            DICT_INBOUND_MODE,
            DICT_INVENTORY_TYPE,
            DICT_DELIVERY_MODE,
            DICT_ORDER_ATTR,
            DICT_BILLING_UNIT
    );

    // 注意：费项分类值已使用 FeeCategoryEnum 枚举管理，不再使用魔法值

    /**
     * 字典值映射（由导入服务在校验前批量加载）
     * Map<dictCode, Set<itemText>>
     */
    private Map<String, Set<String>> dictValuesMap;

    /**
     * 字典code到value的映射（由导入服务在校验前批量加载）
     * Map<dictCode, Map<itemText(中文), itemValue(code)>>
     */
    private Map<String, Map<String, String>> dictCodeToValueMap;

    /**
     * 校验导入数据（导入场景专用）
     *
     * <p>此方法会校验中文值并转换为code值，适用于Excel导入场景。
     * <p>批量编辑场景请不要直接调用此方法，因为批量编辑传入的已经是code值，
     * 应该单独实现校验逻辑（参考 WarehousePriceCardItemBatchEditServiceImpl#validateBatchEditItem）。
     */
    public void validate(WarehousePriceCardImportDTO dto) {
        // 1. 校验必填字段
        validateRequiredFields(dto);

        // 2. 校验数值字段
        validateNumericFields(dto);

        // 4. 校验字典值（费项分类、入库属性、运输方式等）
        validateDictValues(dto);

        // 5. 根据费项分类校验条件字段
        validateConditionalFields(dto);

        // 6. 校验计费条件和规则
        validateBillingConditionsAndRules(dto);

        // 7. 校验库龄与计费单位的匹配关系
        validateStorageAgeUnitMatch(dto);

        // 8. 校验标签数参数是否冲突
        validateTagCountConflict(dto);

        // 9. 转换中文值为code（无论是否有错误，都需要转换以便后续的区间交叉校验能够正确分组）
        // 注意：即使前面的校验有错误，我们也需要转换code，否则区间交叉校验无法正确分组
        try {
            convertChineseToCode(dto);
        } catch (Exception e) {
            log.warn("第 {} 行转换中文为code时发生异常: {}", dto.getRowIndex(), e.getMessage());
            // 转换失败不影响后续流程，只记录日志
        }

        // 10. 清理不属于当前费项分类的字段
        cleanupIrrelevantFields(dto);
    }

    /**
     * 转换中文值为code
     * 将DTO中所有的中文字段值转换为对应的字典code，用于保存到数据库
     * 该方法支持幂等性：如果已经转换过（*Code字段已有值），则跳过转换
     */
    public void convertChineseToCode(WarehousePriceCardImportDTO dto) {
        // 幂等性检查：如果费项分类code已经有值，说明已经转换过，直接返回
        // 使用 feeCategoryCode 是因为 feeCategory 是必填项，更可靠
        if (StringUtils.isNotBlank(dto.getFeeCategoryCode())) {
            log.debug("第 {} 行数据已转换过code，跳过", dto.getRowIndex());
            return;
        }

        // 获取字典code到中文值的映射
        Map<String, Map<String, String>> dictCodeToValueMap = getDictCodeToValueMapFromCache();

        // 获取计费条件中文到code的映射
        Map<String, String> cnToCodeMap = getCnToCodeMapFromCache();

        // 1. 转换费项分类
        dto.setFeeCategoryCode(getCodeFromDict(dictCodeToValueMap, DICT_FEE_CATEGORY, dto.getFeeCategory()));

        // 2. 转换费用项
        Map<String, String> textToValueMap = Optional.ofNullable(dictCodeToValueMap.get(DICT_FEE_ITEM)).orElse(Maps.newHashMap());
        // 如果字典中不存在该费用项，使用费用项名称的哈希值作为code（确保同一费用项生成相同的code）
        String feeItemCode = textToValueMap.get(dto.getFeeItem());
        if (StringUtils.isBlank(feeItemCode)) {
            // 基于费用项名称生成固定的code（使用MD5的前16位确保唯一性且固定）
            feeItemCode = cn.hutool.crypto.SecureUtil.md5(dto.getFeeItem()).substring(0, 16);
            log.debug("字典中不存在费用项 [{}]，生成固定code: {}", dto.getFeeItem(), feeItemCode);
        }
        dto.setFeeItemCode(feeItemCode);

        // 3. 转换入库属性
        if (StringUtils.isNotBlank(dto.getInboundAttr())) {
            dto.setInboundAttrCode(getCodeFromDict(dictCodeToValueMap, DICT_INBOUND_ATTR, dto.getInboundAttr()));
        }

        // 4. 转换国际运输方式
        if (StringUtils.isNotBlank(dto.getTransportMode())) {
            dto.setTransportModeCode(getCodeFromDict(dictCodeToValueMap, DICT_TRANSPORT_MODE, dto.getTransportMode()));
        }

        // 5. 转换入库方式
        if (StringUtils.isNotBlank(dto.getInboundMode())) {
            dto.setInboundModeCode(getCodeFromDict(dictCodeToValueMap, DICT_INBOUND_MODE, dto.getInboundMode()));
        }

        // 6. 转换库存类型
        if (StringUtils.isNotBlank(dto.getInventoryType())) {
            dto.setInventoryTypeCode(getCodeFromDict(dictCodeToValueMap, DICT_INVENTORY_TYPE, dto.getInventoryType()));
        }

        // 7. 转换派送方式
        if (StringUtils.isNotBlank(dto.getDeliveryMode())) {
            dto.setDeliveryModeCode(getCodeFromDict(dictCodeToValueMap, DICT_DELIVERY_MODE, dto.getDeliveryMode()));
        }

        // 8. 转换订单属性（特殊处理：忽略大小写和空格）
        if (StringUtils.isNotBlank(dto.getOrderAttr())) {
            dto.setOrderAttrCode(getCodeFromDictFlexible(dictCodeToValueMap, dto.getOrderAttr()));
        }

        // 9. 转换计费单位1
        dto.setBillingUnit1Code(getCodeFromDict(dictCodeToValueMap, DICT_BILLING_UNIT, dto.getBillingUnit1()));

        // 10. 转换计费单位2
        dto.setBillingUnit2Code(getCodeFromDict(dictCodeToValueMap, DICT_BILLING_UNIT, dto.getBillingUnit2()));

        // 11. 转换计费条件1
        if (StringUtils.isNotBlank(dto.getBillingCondition1())) {
            dto.setBillingCondition1Code(cnToCodeMap.getOrDefault(dto.getBillingCondition1(), dto.getBillingCondition1()));
        }

        // 12. 转换计费条件2
        if (StringUtils.isNotBlank(dto.getBillingCondition2())) {
            dto.setBillingCondition2Code(cnToCodeMap.getOrDefault(dto.getBillingCondition2(), dto.getBillingCondition2()));
        }

        // 13. 转换计费条件3
        if (StringUtils.isNotBlank(dto.getBillingCondition3())) {
            dto.setBillingCondition3Code(cnToCodeMap.getOrDefault(dto.getBillingCondition3(), dto.getBillingCondition3()));
        }

        // 14. 转换是否参与分仓分渠道
        if (StringUtils.isNotBlank(dto.getParticipateAllocation())) {
            dto.setParticipateAllocationCode("是".equals(dto.getParticipateAllocation()) ? "1" : "0");
        } else {
            dto.setParticipateAllocationCode("0");
        }

        log.debug("中文值转换为code完成，行号: {}", dto.getRowIndex());
    }

    /**
     * 从字典映射中获取code
     *
     * @param dictCodeToValueMap 字典code到中文值的映射（itemText -> itemValue）
     * @param dictCode           字典code
     * @param chineseValue       中文值
     * @return 对应的itemValue（code值）
     */
    private String getCodeFromDict(Map<String, Map<String, String>> dictCodeToValueMap, String dictCode, String chineseValue) {
        if (StringUtils.isBlank(chineseValue)) {
            return null;
        }

        Map<String, String> textToValueMap = dictCodeToValueMap.get(dictCode);
        if (textToValueMap == null) {
            log.warn("未找到字典: {}", dictCode);
            return chineseValue; // 找不到就返回原值
        }

        return textToValueMap.getOrDefault(chineseValue, chineseValue);
    }

    /**
     * 从字典映射中获取code（灵活模式：忽略大小写和空格）
     * 适用于像 "to C"、"To C"、"TO C"、"toC" 这样的值需要被视为相同的场景
     *
     * @param dictCodeToValueMap 字典code到中文值的映射（itemText -> itemValue）
     * @param chineseValue       中文值
     * @return 对应的itemValue（code值）
     */
    private String getCodeFromDictFlexible(Map<String, Map<String, String>> dictCodeToValueMap, String chineseValue) {
        if (StringUtils.isBlank(chineseValue)) {
            return null;
        }

        Map<String, String> textToValueMap = dictCodeToValueMap.get(WarehousePriceCardValidator.DICT_ORDER_ATTR);
        if (textToValueMap == null) {
            log.warn("未找到字典: {}", WarehousePriceCardValidator.DICT_ORDER_ATTR);
            return chineseValue; // 找不到就返回原值
        }

        // 先尝试精确匹配
        if (textToValueMap.containsKey(chineseValue)) {
            return textToValueMap.get(chineseValue);
        }

        // 标准化输入值（去空格、转小写）
        String normalizedInput = normalizeValue(chineseValue);

        // 在字典中查找匹配的标准化值
        for (Map.Entry<String, String> entry : textToValueMap.entrySet()) {
            if (normalizeValue(entry.getKey()).equals(normalizedInput)) {
                return entry.getValue();
            }
        }

        // 找不到匹配的，返回原值
        log.debug("字典 {} 中未找到匹配的值: {}（标准化后: {}）", WarehousePriceCardValidator.DICT_ORDER_ATTR, chineseValue, normalizedInput);
        return chineseValue;
    }

    /**
     * 获取字典code到value的映射
     */
    public Map<String, Map<String, String>> getDictCodeToValueMapFromCache() {
        // 字典code到value映射必须由外部设置
        if (dictCodeToValueMap == null) {
            log.error("字典code到value映射未设置，无法进行转换");
            return new HashMap<>();
        }
        return dictCodeToValueMap;
    }

    /**
     * 批量设置字典值映射
     * 由导入服务在校验前批量加载，避免在校验循环中重复查询数据库
     *
     * @param dictValuesMap 字典值映射 Map<dictCode, Set<itemText>>
     */
    public void setDictValuesMap(Map<String, Set<String>> dictValuesMap) {
        this.dictValuesMap = dictValuesMap;
        log.debug("设置字典值映射，共 {} 个字典", dictValuesMap != null ? dictValuesMap.size() : 0);
    }

    /**
     * 批量设置字典code到value的映射
     * 由导入服务在校验前批量加载，避免在校验循环中重复查询数据库
     *
     * @param dictCodeToValueMap 字典code到value的映射 Map<dictCode, Map<itemText(中文), itemValue(code)>>
     */
    public void setDictCodeToValueMap(Map<String, Map<String, String>> dictCodeToValueMap) {
        this.dictCodeToValueMap = dictCodeToValueMap;
        log.debug("设置字典code到value映射，共 {} 个字典", dictCodeToValueMap != null ? dictCodeToValueMap.size() : 0);
    }


    /**
     * 校验必填字段
     */
    public void validateRequiredFields(WarehousePriceCardImportDTO dto) {
        if (StringUtils.isBlank(dto.getFeeCategory())) {
            dto.addError(ImportErrorMessages.FEE_CATEGORY_REQUIRED);
        }

        if (StringUtils.isBlank(dto.getFeeItem())) {
            dto.addError(ImportErrorMessages.FEE_ITEM_REQUIRED);
        }

        if (StringUtils.isBlank(dto.getChargedAmount1())) {
            dto.addError(ImportErrorMessages.CHARGED_AMOUNT1_REQUIRED);
        }

        if (StringUtils.isBlank(dto.getBillingUnit1())) {
            dto.addError(ImportErrorMessages.BILLING_UNIT1_REQUIRED);
        }
    }

    /**
     * 校验数值字段
     * 包括：收费金额1、收费金额2、封顶费
     * 规则：
     * - 收费金额1、收费金额2：必须是数值类型（整数或浮点数），且必须 >= 0
     * - 封顶费：必须是正整数（> 0）
     */
    public void validateNumericFields(WarehousePriceCardImportDTO dto) {
        // 校验收费金额1
        validateNumericField(dto, dto.getChargedAmount1(), "【收费金额1】");

        // 校验收费金额2（可选）
        if (StringUtils.isNotBlank(dto.getChargedAmount2())) {
            validateNumericField(dto, dto.getChargedAmount2(), "【收费金额2】");
        }

        // 校验封顶费（可选，必须是正整数）
        if (StringUtils.isNotBlank(dto.getMaxCharge())) {
            validateMaxCharge(dto, dto.getMaxCharge());
        }
    }

    /**
     * 校验封顶费
     * 规则：必须是正整数（> 0）
     *
     * @param dto    导入数据对象
     * @param amount 封顶费
     */
    private void validateMaxCharge(WarehousePriceCardImportDTO dto, String amount) {
        try {
            BigDecimal maxCharge = new BigDecimal(amount.trim());
            // 1. 校验是否为正数
            if (maxCharge.compareTo(BigDecimal.ZERO) <= 0) {
                dto.addError(ImportErrorMessages.MAX_CHARGE_POSITIVE_INTEGER);
                return;
            }

            // 2. 校验是否为整数（没有小数部分）
            if (maxCharge.stripTrailingZeros().scale() > 0) {
                dto.addError(ImportErrorMessages.MAX_CHARGE_NO_DECIMAL);
            }
        } catch (Exception e) {
            dto.addError(ImportErrorMessages.MAX_CHARGE_INVALID);
        }
    }

    /**
     * 校验单个数值字段
     *
     * @param dto       导入数据对象
     * @param value     字段值
     * @param fieldName 字段名称（用于错误提示）
     */
    private void validateNumericField(WarehousePriceCardImportDTO dto, String value, String fieldName) {
        if (StringUtils.isBlank(value)) {
            return; // 空值由必填校验处理
        }

        try {
            // 尝试解析为BigDecimal（支持整数和浮点数）
            new BigDecimal(value.trim());
        } catch (NumberFormatException e) {
            // 不是有效的数值
            dto.addError(String.format(ImportErrorMessages.NUMERIC_INVALID, fieldName));
        }
    }

    /**
     * 校验费项分类是否为有效值（导入场景：校验中文值）
     * 有效值：入库费、仓租费、出库费
     */
    public void validateFeeCategory(WarehousePriceCardImportDTO dto) {
        String feeCategory = dto.getFeeCategory();

        if (StringUtils.isBlank(feeCategory)) {
            // 如果费项分类为空，会在必填字段校验中处理，这里不重复检查
            return;
        }

        // 同时支持中文名（导入场景）和code值（批量编辑场景）
        boolean isValid = FeeCategoryEnum.isValidName(feeCategory) || FeeCategoryEnum.isValidCode(feeCategory);

        if (!isValid) {
            dto.addError("【费项分类】无效，必须是以下之一：入库费、仓租费、出库费");
        }
    }

    /**
     * 解析费项分类枚举
     * 支持从中文名（导入场景）或code值（批量编辑场景）解析
     *
     * @param feeCategory 费项分类（中文名或code）
     * @return 费项分类枚举，如果解析失败返回null
     */
    private FeeCategoryEnum parseFeeCategoryEnum(String feeCategory) {
        if (StringUtils.isBlank(feeCategory)) {
            return null;
        }

        // 先尝试从中文名解析（导入场景）
        FeeCategoryEnum enumByName = FeeCategoryEnum.fromName(feeCategory);
        if (enumByName != null) {
            return enumByName;
        }

        // 再尝试从code解析（批量编辑场景）
        return FeeCategoryEnum.fromCode(feeCategory);
    }

    /**
     * 校验字典值
     */
    private void validateDictValues(WarehousePriceCardImportDTO dto) {
        // 从Guava缓存中获取字典值
        Map<String, Set<String>> dictValues = getDictValuesFromCache();

        // 校验费项分类
        validateDictField(dto, dto.getFeeCategory(), DICT_FEE_CATEGORY, dictValues,
                "费项分类");

        // 校验入库属性
        validateDictField(dto, dto.getInboundAttr(), DICT_INBOUND_ATTR, dictValues,
                "入库属性");

        // 校验国际运输方式
        validateDictField(dto, dto.getTransportMode(), DICT_TRANSPORT_MODE, dictValues,
                "国际运输方式");

        // 校验入库方式
        validateDictField(dto, dto.getInboundMode(), DICT_INBOUND_MODE, dictValues,
                "入库方式");

        // 校验库存类型
        validateDictField(dto, dto.getInventoryType(), DICT_INVENTORY_TYPE, dictValues,
                "库存类型");

        // 校验派送方式
        validateDictField(dto, dto.getDeliveryMode(), DICT_DELIVERY_MODE, dictValues,
                "派送方式");

        // 校验计费单位1
        validateDictField(dto, dto.getBillingUnit1(), DICT_BILLING_UNIT, dictValues,
                "计费单位1");

        // 校验计费单位2
        validateDictField(dto, dto.getBillingUnit2(), DICT_BILLING_UNIT, dictValues,
                "计费单位2");

        // 校验订单属性（特殊处理：忽略大小写和空格）
        validateDictFieldFlexible(dto, dto.getOrderAttr(), dictValues);

        // 校验是否参与分仓分渠道
        validateBooleanField(dto, dto.getParticipateAllocation()
        );
    }

    /**
     * 校验字典字段
     */
    private void validateDictField(WarehousePriceCardImportDTO dto, String fieldValue,
                                   String dictCode, Map<String, Set<String>> dictValues,
                                   String fieldName) {
        if (StringUtils.isBlank(fieldValue)) {
            return;
        }

        Set<String> allowedValues = dictValues.getOrDefault(dictCode, Collections.emptySet());
        boolean found = allowedValues.stream().anyMatch(s -> s.equalsIgnoreCase(fieldValue));
        if (!found) {
            // 动态生成错误提示，显示所有有效选项
            String validOptions = allowedValues.stream()
                    .filter(StringUtils::isNotBlank)
                    .sorted()
                    .collect(Collectors.joining("或"));
            dto.addError(String.format("【%s】只能填写：%s", fieldName, validOptions));
        }
    }

    /**
     * 校验字典字段（灵活模式：忽略大小写和空格）
     * 适用于像 "to C"、"To C"、"TO C"、"toC" 这样的值需要被视为相同的场景
     */
    private void validateDictFieldFlexible(WarehousePriceCardImportDTO dto, String fieldValue,
                                           Map<String, Set<String>> dictValues) {
        if (StringUtils.isBlank(fieldValue)) {
            return;
        }

        Set<String> allowedValues = dictValues.getOrDefault(WarehousePriceCardValidator.DICT_ORDER_ATTR, Collections.emptySet());

        // 标准化输入值（去空格、转小写）
        String normalizedInput = normalizeValue(fieldValue);

        // 检查是否存在匹配的标准化值
        boolean isValid = allowedValues.stream()
                .anyMatch(allowedValue -> normalizeValue(allowedValue).equals(normalizedInput));

        if (!isValid) {
            // 动态生成错误提示，显示所有有效选项
            String validOptions = allowedValues.stream()
                    .filter(StringUtils::isNotBlank)
                    .sorted()
                    .collect(Collectors.joining("或"));
            dto.addError(String.format("【订单属性】只能填写：%s", validOptions));
        }
    }

    /**
     * 标准化字典值（用于灵活匹配）
     * - 移除所有空格
     * - 转换为小写
     * 示例：
     * "to C" -> "toc"
     * "To B" -> "tob"
     * "TO C" -> "toc"
     */
    private String normalizeValue(String value) {
        if (value == null) {
            return "";
        }
        return value.replaceAll("\\s+", "").toLowerCase();
    }

    /**
     * 校验布尔类型字段（是/否）
     */
    private void validateBooleanField(WarehousePriceCardImportDTO dto, String fieldValue) {
        if (StringUtils.isBlank(fieldValue)) {
            return;
        }

        if (!"是".equals(fieldValue) && !"否".equals(fieldValue)) {
            dto.addError(ImportErrorMessages.PARTICIPATE_ALLOCATION_DICT_ERROR);
        }
    }

    /**
     * 获取字典值
     */
    private Map<String, Set<String>> getDictValuesFromCache() {
        // 字典值映射必须由外部设置
        if (dictValuesMap == null) {
            log.error("字典值映射未设置，无法进行校验");
            return new HashMap<>();
        }
        return dictValuesMap;
    }

    /**
     * 获取计费条件字典（使用Redis缓存）
     */
    private List<PriceCardConditionDict> getConditionDictFromCache() {
        return priceCardConditionDictService.listAllEnabled();
    }

    /**
     * 获取中文到code的映射（使用Redis缓存）
     */
    private Map<String, String> getCnToCodeMapFromCache() {
        return priceCardConditionDictService.getCnToCodeMap();
    }


    /**
     * 根据费项分类校验条件字段
     */
    public void validateConditionalFields(WarehousePriceCardImportDTO dto) {
        String feeCategory = dto.getFeeCategory();

        if (StringUtils.isBlank(feeCategory)) {
            return;
        }

        // 解析费项分类枚举（支持中文名和code）
        FeeCategoryEnum feeCategoryEnum = parseFeeCategoryEnum(feeCategory);
        if (feeCategoryEnum == null) {
            // 无效的费项分类，已在validateFeeCategory中校验，这里直接返回
            return;
        }

        switch (feeCategoryEnum) {
            case INBOUND -> { // 入库费
                // 入库属性必填
                if (StringUtils.isBlank(dto.getInboundAttr())) {
                    dto.addError(ImportErrorMessages.INBOUND_FEE_INBOUND_ATTR_REQUIRED);
                }
                // 国际运输方式必填
                if (StringUtils.isBlank(dto.getTransportMode())) {
                    dto.addError(ImportErrorMessages.INBOUND_FEE_TRANSPORT_MODE_REQUIRED);
                }
                // 入库方式必填
                if (StringUtils.isBlank(dto.getInboundMode())) {
                    dto.addError(ImportErrorMessages.INBOUND_FEE_INBOUND_MODE_REQUIRED);
                }
            }
            case STORAGE -> { // 仓租费
                // 入库属性必填
                if (StringUtils.isBlank(dto.getInboundAttr())) {
                    dto.addError(ImportErrorMessages.STORAGE_FEE_INBOUND_ATTR_REQUIRED);
                }
                // 库存类型必填
                if (StringUtils.isBlank(dto.getInventoryType())) {
                    dto.addError(ImportErrorMessages.STORAGE_FEE_INVENTORY_TYPE_REQUIRED);
                }
            }
            case OUTBOUND -> { // 出库费
                // 派送方式必填
                if (StringUtils.isBlank(dto.getDeliveryMode())) {
                    dto.addError(ImportErrorMessages.OUTBOUND_FEE_DELIVERY_MODE_REQUIRED);
                }
                // 订单属性必填
                if (StringUtils.isBlank(dto.getOrderAttr())) {
                    dto.addError(ImportErrorMessages.OUTBOUND_FEE_ORDER_ATTR_REQUIRED);
                }
            }
            case VAS_FEE -> { // 增值费
                // 订单属性必填
                if (StringUtils.isBlank(dto.getOrderAttr())) {
                    dto.addError(ImportErrorMessages.OUTBOUND_FEE_ORDER_ATTR_REQUIRED);
                }
            }
        }
    }

    /**
     * 清理不属于当前费项分类的字段
     * <p>
     * 根据费项分类，将不属于该分类的字段置空，确保数据库中只保存有效字段
     * <p>
     * 字段映射关系：
     * - 入库费：入库属性、国际运输方式、入库方式
     * - 仓租费：入库属性、库存类型
     * - 出库费：派送方式、订单属性
     *
     * @param dto 导入数据对象
     */
    public void cleanupIrrelevantFields(WarehousePriceCardImportDTO dto) {
        String feeCategory = dto.getFeeCategory();

        if (StringUtils.isBlank(feeCategory)) {
            return; // 如果费项分类为空，则不进行清理操作
        }

        // 解析费项分类枚举（支持中文名和code）
        FeeCategoryEnum feeCategoryEnum = parseFeeCategoryEnum(feeCategory);
        if (feeCategoryEnum == null) {
            return; // 无效的费项分类，直接返回
        }

        switch (feeCategoryEnum) {
            case INBOUND -> { // 入库费
                // 保留：入库属性、国际运输方式、入库方式
                // 清理：库存类型、派送方式、订单属性
                dto.setInventoryType(null);
                dto.setInventoryTypeCode(null);
                dto.setOrderAttr(null);
                dto.setOrderAttrCode(null);
                log.debug("入库费：清理了库存类型、订单属性字段，行号: {}", dto.getRowIndex());
            }
            case STORAGE -> { // 仓租费
                // 保留：入库属性、库存类型
                // 清理：国际运输方式、入库方式、派送方式、订单属性
                dto.setTransportMode(null);
                dto.setTransportModeCode(null);
                dto.setInboundMode(null);
                dto.setInboundModeCode(null);
                dto.setDeliveryMode(null);
                dto.setDeliveryModeCode(null);
                dto.setOrderAttr(null);
                dto.setOrderAttrCode(null);
                log.debug("仓租费：清理了国际运输方式、入库方式、派送方式、订单属性字段，行号: {}", dto.getRowIndex());
            }
            case OUTBOUND -> { // 出库费
                // 保留：派送方式、订单属性
                // 清理：入库属性、国际运输方式、入库方式、库存类型
                dto.setInboundAttr(null);
                dto.setInboundAttrCode(null);
                dto.setTransportMode(null);
                dto.setTransportModeCode(null);
                dto.setInboundMode(null);
                dto.setInboundModeCode(null);
                dto.setInventoryType(null);
                dto.setInventoryTypeCode(null);
                log.debug("出库费：清理了入库属性、国际运输方式、入库方式、库存类型字段，行号: {}", dto.getRowIndex());
            }
            case VAS_FEE -> { // 增值费
                // 保留：订单属性
                // 清理：入库属性、派送方式、国际运输方式、入库方式、库存类型
                dto.setInboundAttr(null);
                dto.setInboundAttrCode(null);
                dto.setDeliveryMode(null);
                dto.setDeliveryModeCode(null);
                dto.setTransportMode(null);
                dto.setTransportModeCode(null);
                dto.setInboundMode(null);
                dto.setInboundModeCode(null);
                dto.setInventoryType(null);
                dto.setInventoryTypeCode(null);
                log.debug("增值费：清理了入库属性、派送方式、国际运输方式、入库方式、库存类型字段，行号: {}", dto.getRowIndex());
            }
        }
    }

    /**
     * 校验计费条件和规则（固定3个）
     */
    public void validateBillingConditionsAndRules(WarehousePriceCardImportDTO dto) {
        // 计费条件1和规则1
        dto.setBillingCondition1(StorageAgeProcessor.extractStorageUnit(dto.getBillingCondition1()));
        dto.setConditionRule1(StorageAgeProcessor.extractStorageUnit(dto.getConditionRule1()));
        validateConditionAndRule(dto, dto.getBillingCondition1(), dto.getConditionRule1(), 1);

        // 计费条件2和规则2
        dto.setBillingCondition2(StorageAgeProcessor.extractStorageUnit(dto.getBillingCondition2()));
        dto.setConditionRule2(StorageAgeProcessor.extractStorageUnit(dto.getConditionRule2()));
        validateConditionAndRule(dto, dto.getBillingCondition2(), dto.getConditionRule2(), 2);

        // 计费条件3和规则3
        dto.setBillingCondition3(StorageAgeProcessor.extractStorageUnit(dto.getBillingCondition3()));
        dto.setConditionRule3(StorageAgeProcessor.extractStorageUnit(dto.getConditionRule3()));
        validateConditionAndRule(dto, dto.getBillingCondition3(), dto.getConditionRule3(), 3);
    }

    /**
     * 校验库龄与计费单位的匹配关系
     * 当计费条件是库龄(月)或库龄(天)时，计费单位必须匹配
     */
    public void validateStorageAgeUnitMatch(WarehousePriceCardImportDTO dto) {
        // 校验计费条件1和计费单位1的匹配
        validateSingleStorageAgeUnitMatch(dto, dto.getBillingCondition1(), dto.getBillingUnit1(), 1);

        // 校验计费条件2和计费单位2的匹配
        validateSingleStorageAgeUnitMatch(dto, dto.getBillingCondition2(), dto.getBillingUnit2(), 2);

        // 校验计费条件3和计费单位1或2（如果条件3是库龄，需要检查单位1和单位2）
        if (StringUtils.isNotBlank(dto.getBillingCondition3())) {
            String conditionNameCn = StringUtils.trimToEmpty(dto.getBillingCondition3());
            Map<String, String> cnToCodeMap = getCnToCodeMapFromCache();
            String conditionCode = cnToCodeMap.get(conditionNameCn);

            if (StorageAgeUnitEnum.isStorageAgeParam(conditionCode)) {
                // 条件3是库龄，检查单位1和单位2
                boolean unit1Valid = checkStorageAgeUnitMatch(conditionCode, dto.getBillingUnit1());
                boolean unit2Valid = StringUtils.isNotBlank(dto.getBillingUnit2()) &&
                        checkStorageAgeUnitMatch(conditionCode, dto.getBillingUnit2());

                if (!unit1Valid && !unit2Valid) {
                    // 两个单位都不匹配
                    StorageAgeUnitEnum storageAgeUnit = StorageAgeUnitEnum.fromParamCode(conditionCode);
                    if (storageAgeUnit != null) {
                        dto.addError(String.format(ImportErrorMessages.STORAGE_AGE_UNIT_MISMATCH,
                                3, storageAgeUnit.getDescription(), 1, storageAgeUnit.getUnitText()));
                    }
                }
            }
        }
    }

    /**
     * 校验单个库龄条件与计费单位的匹配
     */
    private void validateSingleStorageAgeUnitMatch(WarehousePriceCardImportDTO dto,
                                                   String condition, String billingUnit, int index) {
        if (StringUtils.isBlank(condition) || StringUtils.isBlank(billingUnit)) {
            return; // 条件或单位为空，不校验
        }

        // 获取条件的code
        String conditionNameCn = StringUtils.trimToEmpty(condition);
        Map<String, String> cnToCodeMap = getCnToCodeMapFromCache();
        String conditionCode = cnToCodeMap.get(conditionNameCn);

        if (conditionCode == null) {
            return; // 条件不存在，不校验（前面已经校验过）
        }

        // 检查是否为库龄参数
        if (!StorageAgeUnitEnum.isStorageAgeParam(conditionCode)) {
            return; // 不是库龄参数，不校验
        }

        // 检查单位是否匹配
        if (!checkStorageAgeUnitMatch(conditionCode, billingUnit)) {
            StorageAgeUnitEnum storageAgeUnit = StorageAgeUnitEnum.fromParamCode(conditionCode);
            if (storageAgeUnit != null) {
                dto.addError(String.format(ImportErrorMessages.STORAGE_AGE_UNIT_MISMATCH,
                        index, storageAgeUnit.getDescription(), index, storageAgeUnit.getUnitText()));
            }
        }
    }

    /**
     * 检查库龄参数与计费单位是否匹配
     *
     * @param conditionCode 库龄条件code（inventoryAgeDay 或 inventoryAgeMonth）
     * @param billingUnit   计费单位
     * @return true-匹配, false-不匹配
     */
    private boolean checkStorageAgeUnitMatch(String conditionCode, String billingUnit) {
        if (StringUtils.isBlank(billingUnit)) {
            return true; // 单位为空，不校验
        }

        // 获取库龄类型
        StorageAgeUnitEnum storageAgeUnit = StorageAgeUnitEnum.fromParamCode(conditionCode);
        if (storageAgeUnit == null) {
            return true; // 不是库龄参数
        }

        String unit = billingUnit.trim();

        // 从 BillingUnitEnum 中获取所有库龄类型的单位
        Set<String> storageAgeUnits = getStorageAgeUnitsFromEnum();

        // 如果不在库龄单位列表中，直接返回true（不校验）
        if (!storageAgeUnits.contains(unit)) {
            return true;
        }

        // 检查单位是否包含对应的时间单位
        String requiredTimeUnit = storageAgeUnit.getUnitText(); // "天" 或 "月"
        return unit.contains(requiredTimeUnit);
    }

    /**
     * 从 BillingUnitEnum 中获取所有库龄类型的单位
     * 包括：体积类（按天）、体积类（按月）、托数类
     *
     * @return 库龄单位集合
     */
    private Set<String> getStorageAgeUnitsFromEnum() {
        Set<String> units = new HashSet<>();
        for (BillingUnitEnum billingUnit : BillingUnitEnum.values()) {
            // 只获取库龄类型的单位（VOLUME 和 PALLET 类型）
            if (billingUnit.isStorageAgeType()) {
                units.add(billingUnit.getUnit());
            }
        }
        return units;
    }

    /**
     * 校验标签数参数是否冲突
     * 箱唛数、托唛数、更换标签数、SKU标签数只能出现一个
     */
    public void validateTagCountConflict(WarehousePriceCardImportDTO dto) {
        // 标签数相关的参数代码
        Set<String> tagCountParams = Set.of(
                "boxMarkCount",      // 箱唛数
                "palletMarkCount",   // 托唛数
                "changeTagCount",    // 更换标签数
                "trnTagCount",       // 透明标签数
                "skuTagCount"        // SKU标签数
        );

        // 获取计费条件中文到code的映射
        Map<String, String> cnToCodeMap = getCnToCodeMapFromCache();

        // 收集当前行中出现的标签数参数
        List<String> foundTagParams = new ArrayList<>();

        // 检查计费条件1
        if (StringUtils.isNotBlank(dto.getBillingCondition1())) {
            String conditionCode = cnToCodeMap.get(StringUtils.trimToEmpty(dto.getBillingCondition1()));
            if (conditionCode != null && tagCountParams.contains(conditionCode)) {
                foundTagParams.add(conditionCode);
            }
        }

        // 检查计费条件2
        if (StringUtils.isNotBlank(dto.getBillingCondition2())) {
            String conditionCode = cnToCodeMap.get(StringUtils.trimToEmpty(dto.getBillingCondition2()));
            if (conditionCode != null && tagCountParams.contains(conditionCode)) {
                foundTagParams.add(conditionCode);
            }
        }

        // 检查计费条件3
        if (StringUtils.isNotBlank(dto.getBillingCondition3())) {
            String conditionCode = cnToCodeMap.get(StringUtils.trimToEmpty(dto.getBillingCondition3()));
            if (conditionCode != null && tagCountParams.contains(conditionCode)) {
                foundTagParams.add(conditionCode);
            }
        }

        // 如果出现了多个标签数参数，报错
        if (foundTagParams.size() > 1) {
            dto.addError(ImportErrorMessages.TAG_COUNT_CONFLICT);
            log.warn("标签数参数冲突，行号: {}, 出现的参数: {}", dto.getRowIndex(), foundTagParams);
        }
    }

    /**
     * 校验单个计费条件和规则
     */
    private void validateConditionAndRule(WarehousePriceCardImportDTO dto, String condition, String rule, int index) {
        condition = StringUtils.trimToEmpty(condition);
        rule = StringUtils.trimToEmpty(rule);

        // 如果条件为空
        if (StringUtils.isBlank(condition)) {
            // 新增：如果条件规则有值，则条件必须有值
            if (StringUtils.isNotBlank(rule)) {
                dto.addError(String.format(ImportErrorMessages.CONDITION_RULE_EXISTS_CONDITION_REQUIRED, index, index));
            }
            return;
        }

        // 获取计费条件配置
        PriceCardConditionDict conditionDict = getConditionDictByName(condition);
        if (conditionDict == null) {
            dto.addError(String.format(ImportErrorMessages.BILLING_CONDITION_INVALID, index, condition));
            return;
        }

        // 如果条件不为空，规则也不能为空（除了自提标签和加急标签）
        if (StringUtils.isBlank(rule)) {
            if (Objects.equals(conditionDict.getDisplayType(), DisplayTypeEnum.DISPLAY.getCode())) {
                dto.addError(String.format(ImportErrorMessages.CONDITION_EXISTS_RULE_REQUIRED, index, index));
                return;
            }
            // 布尔标签类型，规则为空时直接返回（保存时会使用默认值true）
            return;
        }

        // 三边之和和重量的单位校验
        if (needsUnitValidation(conditionDict.getConditionCode())) {
            boolean isValid = validateUnitInRule(dto, conditionDict.getConditionCode(), rule, index);
            if (!isValid) {
                return; // 单位不合法，已添加错误，直接返回
            }
        }

        if (StringUtils.isBlank(condition) || StringUtils.isBlank(rule)) {
            return; // 条件和规则都为空，不处理
        }

        // 根据条件类型进行校验
        validateConditionRuleByType(dto, conditionDict, rule, index);
    }

    /**
     * 判断是否为布尔标签类型条件（自提标签、加急标签）
     */
    private boolean isBooleanFlagCondition(String conditionCode) {
        return "selfPickupFlag".equals(conditionCode) || "urgentFlag".equals(conditionCode);
    }

    /**
     * 判断是否需要单位校验
     */
    private boolean needsUnitValidation(String conditionCode) {
        List<String> sideUnits = Arrays.asList("edgeSum", "height", "width", "length", "weight", "weightSku", "weightBox");
        return sideUnits.contains(conditionCode);
    }

    /**
     * 校验条件规则中的单位是否合法
     *
     * @param dto           导入数据对象
     * @param conditionCode 条件Code (edgeSum / weight)
     * @param rule          条件规则文本 (如: "0<三边之和≤120 inch")
     * @param index         条件序号 (1/2/3)
     * @return true=单位合法或无需单位, false=单位不合法
     */
    private boolean validateUnitInRule(WarehousePriceCardImportDTO dto, String conditionCode, String rule, int index) {
        // 1. 提取单位
        String unit = extractUnitFromRule(rule);

        if (StringUtils.isBlank(unit)) {
            // 未找到单位，允许通过（解析时会使用默认单位：重量默认kg，长度默认cm）
            log.debug("未找到单位，将使用默认单位: {}", conditionCode);
            return true;
        }

        // 2. 检查单位是否合法
        boolean isValid = isValidUnit(conditionCode, unit);

        if (!isValid) {
            dto.addError(String.format(ImportErrorMessages.CONDITION_RULE_UNRECOGNIZED, index));
            return false;
        }

        return true;
    }

    /**
     * 从条件规则文本中提取单位
     * <p>
     * 示例：
     * "0<三边之和≤120 inch" → "inch"
     * "1<重量≤3lb" → "lb"
     * "重量>20 kg" → "kg"
     */
    private String extractUnitFromRule(String rule) {
        // 定义所有可能的单位（按长度排序，长的在前）
        List<String> allUnits = Arrays.asList(
                "inch", "cm", "INCH", "CM", "厘米", "英寸",  // 长度单位
                "lb", "kg", "LB", "KG", "磅", "千克"  // 重量单位（去除公斤）
        );

        // 从文本中查找单位
        for (String unit : allUnits) {
            if (rule.contains(unit)) {
                return unit;
            }
        }

        return null; // 未找到单位
    }

    /**
     * 检查单位是否合法
     *
     * @param conditionCode edgeSum / weight
     * @param unit          提取的单位
     * @return true=合法, false=不合法
     */
    private boolean isValidUnit(String conditionCode, String unit) {
        List<String> sideUnits = Arrays.asList("edgeSum", "height", "width", "length");
        if (sideUnits.contains(conditionCode)) {
            // 三边之和：只允许 inch、cm、厘米、英寸
            return "inch".equalsIgnoreCase(unit) || "cm".equalsIgnoreCase(unit) ||
                    "厘米".equals(unit) || "英寸".equals(unit);
        } else if ("weight".equals(conditionCode) || "weightSku".equals(conditionCode) || "weightBox".equals(conditionCode)) {
            // 重量：只允许 lb、kg、磅、千克（去除公斤）
            return "lb".equalsIgnoreCase(unit) || "kg".equalsIgnoreCase(unit) ||
                    "磅".equals(unit) || "千克".equals(unit);
        }

        return false;
    }

    /**
     * 根据条件名称（中文或code）获取计费条件配置（使用Redis缓存）
     */
    private PriceCardConditionDict getConditionDictByName(String conditionName) {
        log.debug("根据条件名称（中文或code）获取计费条件配置: {}", conditionName);
        return priceCardConditionDictService.getConditionDictByName(conditionName);
    }

    /**
     * 根据条件类型校验规则
     */
    private void validateConditionRuleByType(WarehousePriceCardImportDTO dto,
                                             PriceCardConditionDict conditionDict,
                                             String rule, int index) {
        String conditionType = conditionDict.getConditionType();

        switch (conditionType) {
            case "ENUM" -> validateEnumConditionRule(dto, conditionDict, rule, index);
            case "RANGE" -> validateRangeConditionRule(dto, conditionDict, rule, index);
            case "DATE_RANGE" -> validateDateRangeConditionRule(dto, rule, index);
            default -> log.warn("未知的条件类型: {}", conditionType);
        }
    }

    /**
     * 校验枚举类型条件
     */
    private void validateEnumConditionRule(WarehousePriceCardImportDTO dto,
                                           PriceCardConditionDict conditionDict,
                                           String rule, int index) {
        String allowedValuesJson = conditionDict.getAllowedValues();
        if (StringUtils.isBlank(allowedValuesJson)) {
            log.warn("枚举类型条件 {} 的允许值为空", conditionDict.getConditionCode());
            return;
        }

        try {
            // 解析允许的值（简单的JSON数组解析）
            List<String> allowedValues = parseJsonArray(allowedValuesJson);

            if (!allowedValues.contains(rule)) {
                String valuesStr = String.join("、", allowedValues);
                dto.addError(String.format(ImportErrorMessages.ENUM_CONDITION_VALUE_ERROR,
                        index, conditionDict.getConditionNameCn(), valuesStr));
            }
        } catch (Exception e) {
            log.error("解析允许值失败: {}", allowedValuesJson, e);
            dto.addError(String.format(ImportErrorMessages.BILLING_CONDITION_CONFIG_ERROR, index));
        }
    }

    /**
     * 校验范围类型条件（数值）
     * 支持格式：
     * - 条件名称 > 数字（支持>、＞、>=、≥）
     * - 条件名称 < 数字（支持<、＜、<=、≤）
     * - 数字 < 条件名称 < 数字
     * - 数字 > 条件名称 > 数字
     * - 数字 < 条件名称
     * - 数字 > 条件名称
     * - 超出数字的部分（特殊格式）
     */
    private void validateRangeConditionRule(WarehousePriceCardImportDTO dto,
                                            PriceCardConditionDict conditionDict,
                                            String rule, int index) {
        String conditionNameCn = conditionDict.getConditionNameCn();

        if (!checkIsValidRange(rule, conditionNameCn)) {
            // 统一错误提示
            dto.addError(String.format(ImportErrorMessages.CONDITION_RULE_UNRECOGNIZED, index));
        }
    }

    /**
     * 校验范围格式是否有效
     * 支持中英文、全角半角的大于、小于、大于等于、小于等于符号
     * 支持特殊格式："超出数字的部分"
     * 支持带单位的表达式："0<重量≤1 kg"、"超出3 lb的部分"
     *
     * @param range         范围表达式
     * @param conditionName 条件名称（如：重量、箱数等）
     * @return 是否有效
     */
    private boolean checkIsValidRange(String range, String conditionName) {
        // 移除可能存在的单位（用于校验格式，不影响实际解析）
        String rangeWithoutUnit = removeUnitFromRange(range);

        rangeWithoutUnit = rangeWithoutUnit.replaceAll("\\s+", "");
        // 转义条件名称中的特殊字符
        String escapedName = Pattern.quote(conditionName);

        // 数字正则（支持整数和小数，包括BigDecimal格式）
        String numberPattern = "([0-9]+(\\.[0-9]+)?)";

        // 运算符正则（支持中英文、全角半角、两字符组合）
        // 注意：要先匹配两字符的 >= 和 <=，然后才匹配单字符的
        String gtePattern = "(>=|>|＞|≥)";    // 大于等于：支持 >=、>、＞、≥
        String ltePattern = "(<=|<|＜|≤)";    // 小于等于：支持 <=、<、＜、≤

        // 定义各种格式的正则表达式
        // 1. 条件名称 > 数字
        String conditionGtNumber = "^" + escapedName + "\\s*" + gtePattern + "\\s*" + numberPattern + "$";

        // 2. 条件名称 < 数字
        String conditionLtNumber = "^" + escapedName + "\\s*" + ltePattern + "\\s*" + numberPattern + "$";

        // 3. 数字 < 条件名称 < 数字
        String numberLtConditionLtNumber = "^" + numberPattern + "\\s*" + ltePattern + "\\s*" + escapedName + "\\s*" + ltePattern + "\\s*" + numberPattern + "$";

        // 4. 数字 > 条件名称 > 数字
        String numberGtConditionGtNumber = "^" + numberPattern + "\\s*" + gtePattern + "\\s*" + escapedName + "\\s*" + gtePattern + "\\s*" + numberPattern + "$";

        // 5. 数字 < 条件名称
        String numberLtCondition = "^" + numberPattern + "\\s*" + ltePattern + "\\s*" + escapedName + "$";

        // 6. 数字 > 条件名称
        String numberGtCondition = "^" + numberPattern + "\\s*" + gtePattern + "\\s*" + escapedName + "$";

        // 7. 超出数字的部分（特殊格式）
        // 格式：包含“超出”+至少一个数字
        String exceedPattern = "^(?=.*超出)(?=.*\\d).*$";

        return rangeWithoutUnit.matches(conditionGtNumber) ||
                rangeWithoutUnit.matches(conditionLtNumber) ||
                rangeWithoutUnit.matches(numberLtConditionLtNumber) ||
                rangeWithoutUnit.matches(numberGtConditionGtNumber) ||
                rangeWithoutUnit.matches(numberLtCondition) ||
                rangeWithoutUnit.matches(numberGtCondition) ||
                rangeWithoutUnit.matches(exceedPattern);
    }

    /**
     * 从范围表达式中移除单位
     * 支持的单位：kg、lb、cm、inch、千克、磅、厘米、英寸
     */
    private String removeUnitFromRange(String range) {
        // 定义所有可能的单位
        String[] units = {"inch", "cm", "INCH", "CM", "厘米", "英寸", "lb", "kg", "LB", "KG", "磅", "千克"};

        String result = range;
        for (String unit : units) {
            result = result.replace(unit, "");
        }

        return result;
    }

    /**
     * 校验布尔类型条件
     */
    private void validateBooleanConditionRule(WarehousePriceCardImportDTO dto,
                                              PriceCardConditionDict conditionDict,
                                              String rule, int index) {
        if (!"true".equalsIgnoreCase(rule) && !"false".equalsIgnoreCase(rule) &&
                !"是".equals(rule) && !"否".equals(rule)) {
            dto.addError(String.format(ImportErrorMessages.BOOLEAN_CONDITION_VALUE_ERROR,
                    index, conditionDict.getConditionNameCn()));
        }
    }

    /**
     * 校验日期范围类型条件
     */
    private void validateDateRangeConditionRule(WarehousePriceCardImportDTO dto,
                                                String rule, int index) {
        if (!isValidDateRange(rule)) {
            // 统一错误提示
            dto.addError(String.format(ImportErrorMessages.CONDITION_RULE_UNRECOGNIZED, index));
        }
    }


    /**
     * 简单的JSON数组解析（去除首尾方括号，按逗号分割）
     * 例如: ["20GP", "40GP", "40HQ"] -> [20GP, 40GP, 40HQ]
     */
    private List<String> parseJsonArray(String jsonArray) {
        if (StringUtils.isBlank(jsonArray)) {
            return Collections.emptyList();
        }

        // 去除首尾空格和方括号
        String content = jsonArray.trim();
        if (content.startsWith("[") && content.endsWith("]")) {
            content = content.substring(1, content.length() - 1);
        }

        // 按逗号分割并去除引号和空格
        return Arrays.stream(content.split(","))
                .map(String::trim)
                .map(s -> s.replaceAll("^\"|\"$", "")) // 去除首尾引号
                .filter(StringUtils::isNotBlank)
                .collect(Collectors.toList());
    }

    /**
     * 校验日期范围格式
     * 支持格式：
     * - 单个日期：2025-01-01 或 2025/01/01 或 2025/1/1
     * - 日期范围：2025-01-01~2025-12-31 或 2025/10/16~2026/1/16
     * 日期分隔符：-或/
     * 范围分隔符：~（可选）
     * 月份和日期支持1-2位数字
     */
    private boolean isValidDateRange(String dateRange) {
        // 支持两种日期格式：yyyy-mm-dd 或 yyyy/mm/dd
        // 月份和日期支持1-2位数字（\d{1,2}）
        // 支持单个日期或日期范围（用~分隔）
        // (\s*~\s*\d{4}[-/]\d{1,2}[-/]\d{1,2})? 表示范围部分可选
        String pattern = "\\d{4}[-/]\\d{1,2}[-/]\\d{1,2}(\\s*~\\s*\\d{4}[-/]\\d{1,2}[-/]\\d{1,2})?";
        return dateRange.matches(pattern);
    }

}

