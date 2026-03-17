package org.bsq.tms.fee.modules.pricecard.validator;

import cn.hutool.core.util.StrUtil;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.bsq.tms.fee.common.constants.TobImportErrorMessages;
import org.bsq.tms.fee.modules.pricecard.domain.dto.TobPriceCardImportDTO;
import org.bsq.tms.fee.modules.base.service.IBaseWarehouseFcCodeService;
import org.jeecg.common.util.RedisUtil;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.*;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * ToB价卡校验器
 *
 * <p>主要用于导入场景，校验中文值并转换为code值。
 * <p>批量编辑场景可复用部分方法（如必填字段、FC code校验、价格校验等），
 * 但字典值校验需要单独实现（批量编辑传入的是code，导入传入的是中文）。
 */
@Component
@Slf4j
public class TobPriceCardValidator {

    @Resource
    private RedisUtil redisUtil;

    @Resource
    private IBaseWarehouseFcCodeService baseWarehouseFcCodeService;

    // 字典code常量
    public static final String DICT_DELIVERY_MODE = "price_card_tob_delivery_method";  // 运输方式（卡派/搬仓）
    public static final String DICT_SHIPPING_MODE = "price_card_shipment_mode";  // 发货模式（按车/按托）
    public static final String DICT_PALLET_TYPE = "price_card_pallet_type";  // 托盘类型（标准/超长）

    public static final String DICT_CURRENT = "currency";

    // 所有需要的字典code列表
    public static final List<String> DICT_CODES = Arrays.asList(
            DICT_DELIVERY_MODE,
            DICT_SHIPPING_MODE,
            DICT_PALLET_TYPE
    );

    // FC code缓存key前缀
    private static final String FC_CODE_CACHE_PREFIX = "base:warehouse:fc_code:";
    private static final int FC_CODE_CACHE_EXPIRE_SECONDS = 3600; // 1小时

    /**
     * 存在的FC Code集合（由导入服务在校验前批量加载）
     * 用于避免在校验循环中重复查询数据库
     * 注意：ToB价卡只需要验证FC Code是否存在，不需要Warehouse Code映射
     */
    private Set<String> existingFcCodes;

    /**
     * 字典值映射（由导入服务在校验前批量加载）
     * Map<dictCode, Set<itemText>>
     */
    private Map<String, Set<String>> dictValuesMap;

    /**
     * 字典值映射（由导入服务在校验前批量加载）
     * Map<dictCode, Set<itemText>>
     */
    private Map<String, Set<String>> dictCodesMap;

    /**
     * 字典code到value的映射（由导入服务在校验前批量加载）
     * Map<dictCode, Map<itemText(中文), itemValue(code)>>
     */
    private Map<String, Map<String, String>> dictCodeToValueMap;

    /**
     * 校验ToB价卡导入数据（导入场景专用）
     *
     * <p>此方法会校验中文值并转换为code值，适用于Excel导入场景。
     * <p>批量编辑场景请不要直接调用此方法，因为批量编辑传入的已经是code值，
     * 应该单独实现校验逻辑（参考 TobPriceCardItemBatchEditServiceImpl#validateSingleItem）。
     */
    public void validate(TobPriceCardImportDTO dto) {
        // 1. 必填项校验
        validateRequiredFields(dto);

        // 2. FC code存在性校验
        validateFcCodeExists(dto);

        // 3. 起始仓与目的仓不能相同
        validateFcCodeNotSame(dto);

        // 4. 运输方式校验
        validateDeliveryMode(dto);

        // 5. 发货模式校验
        validateShippingMode(dto);

        // 6. 托盘类型校验
        validatePalletType(dto);

        // 7. 数量范围格式校验
        validateQuantityRange(dto);

        // 8. 价格校验
        validatePrice(dto);

        // 9. 单位校验
        validateUnit(dto);

        // 10. 币种校验
        validateCurrency(dto);

        // 11. 生效日期校验
        validateEffectiveDate(dto);

        // 12. 转换中文值为code（无论是否有错误，都需要转换以便后续的区间交叉校验能够正确分组）
        // 注意：即使前面的校验有错误，我们也需要转换code，否则区间交叉校验无法正确分组
        try {
            convertChineseToCode(dto);
        } catch (Exception e) {
            log.warn("第 {} 行转换中文为code时发生异常: {}", dto.getRowIndex(), e.getMessage());
            // 转换失败不影响后续流程，只记录日志
        }
    }

    /**
     * 必填项校验
     */
    public void validateRequiredFields(TobPriceCardImportDTO dto) {
        List<String> requiredFields = new ArrayList<>();

        if (StringUtils.isBlank(dto.getOriginFcCode())) {
            requiredFields.add("起始仓FC code");
        }
        if (StringUtils.isBlank(dto.getDestFcCode())) {
            requiredFields.add("目的仓FC code");
        }
        if (StringUtils.isBlank(dto.getDeliveryMode())) {
            requiredFields.add("运输方式");
        }
        if (StringUtils.isBlank(dto.getShippingMode())) {
            requiredFields.add("发货模式");
        }
        if (StringUtils.isBlank(dto.getPrice())) {
            requiredFields.add("价格");
        }
        if (StringUtils.isBlank(dto.getCurrency())) {
            requiredFields.add("币种");
        }
        if (StringUtils.isBlank(dto.getUnit())) {
            requiredFields.add("单位");
        }
        if (StringUtils.isBlank(dto.getEffectiveDate())) {
            requiredFields.add("生效日期");
        }

        if (!requiredFields.isEmpty()) {
            String filed = String.join(StrUtil.COMMA, requiredFields);
            dto.addError(filed + TobImportErrorMessages.REQUIRED_FIELD_INCOMPLETE);
        }
    }

    /**
     * FC code存在性校验
     */
    public void validateFcCodeExists(TobPriceCardImportDTO dto) {
        // 校验起始仓FC code
        if (StringUtils.isNotBlank(dto.getOriginFcCode())) {
            if (!isFcCodeExists(dto.getOriginFcCode())) {
                dto.addError(TobImportErrorMessages.ORIGIN_FC_CODE_NOT_EXISTS);
            }
        }

        // 校验目的仓FC code
        if (StringUtils.isNotBlank(dto.getDestFcCode())) {
            if (!isFcCodeExists(dto.getDestFcCode())) {
                dto.addError(TobImportErrorMessages.DEST_FC_CODE_NOT_EXISTS);
            }
        }
    }

    /**
     * 检查FC code是否存在
     * <p>
     * 查询逻辑：
     * 1. 优先从批量加载的Map中查询（性能最优）
     * 2. Map未命中时，从Redis缓存读取
     * 3. Redis缓存未命中时，从base_warehouse_fc_code表查询
     * 4. 将数据库查询结果缓存到Redis（1小时过期）
     *
     * @param fcCode FC编码
     * @return true-存在，false-不存在
     */
    private boolean isFcCodeExists(String fcCode) {
        if (StringUtils.isBlank(fcCode)) {
            return false;
        }

        // 1. 优先从批量加载的Set中查询（性能最优，避免Redis和数据库开销）
        if (existingFcCodes != null) {
            boolean exists = existingFcCodes.contains(fcCode);
            log.debug("从内存Set获取FC Code [{}] 存在性: {}", fcCode, exists);
            return exists;
        }

        // 2. Map未命中，从Redis缓存查询
        String cacheKey = FC_CODE_CACHE_PREFIX + fcCode;
        Object cacheValue = redisUtil.get(cacheKey);

        if (cacheValue != null) {
            boolean exists = Boolean.TRUE.equals(cacheValue);
            log.debug("从Redis缓存获取FC Code [{}] 存在性: {}", fcCode, exists);
            return exists;
        }

        // 3. Redis缓存未命中，从base_warehouse_fc_code表查询
        String warehouseCode = baseWarehouseFcCodeService.getWarehouseCodeByFcCode(fcCode);
        boolean exists = StringUtils.isNotBlank(warehouseCode);

        log.debug("从数据库查询FC Code [{}] 存在性: {}, warehouseCode: {}", fcCode, exists, warehouseCode);

        // 4. 将查询结果缓存到Redis（1小时过期）
        redisUtil.set(cacheKey, exists, FC_CODE_CACHE_EXPIRE_SECONDS);

        return exists;
    }

    /**
     * 设置存在的FC Code集合（由导入服务在校验前调用）
     *
     * @param existingFcCodes 存在的FC Code集合
     */
    public void setExistingFcCodes(Set<String> existingFcCodes) {
        this.existingFcCodes = existingFcCodes;
        log.debug("设置存在的FC Code集合，共 {} 个", existingFcCodes != null ? existingFcCodes.size() : 0);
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
     * 批量设置字典值映射
     * 由导入服务在校验前批量加载，避免在校验循环中重复查询数据库
     *
     * @param dictCodesMap 字典值映射 Map<dictCode, Set<itemText>>
     */
    public void setDictCodesMap(Map<String, Set<String>> dictCodesMap) {
        this.dictCodesMap = dictCodesMap;
        log.debug("设置字典值映射，共 {} 个字典", dictCodesMap != null ? dictCodesMap.size() : 0);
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
     * 获取字典code到value的映射
     * 供批量编辑场景调用
     */
    public Map<String, Map<String, String>> getDictCodeToValueMapFromCache() {
        if (dictCodeToValueMap == null) {
            log.error("字典code到value映射未设置");
            return new HashMap<>();
        }
        return dictCodeToValueMap;
    }

    /**
     * 获取存在的FC Code集合
     * 供批量编辑场景调用
     */
    public Set<String> getExistingFcCodes() {
        if (existingFcCodes == null) {
            log.error("FC Code集合未设置");
            return new HashSet<>();
        }
        return existingFcCodes;
    }

    /**
     * 起始仓与目的仓不能相同
     */
    public void validateFcCodeNotSame(TobPriceCardImportDTO dto) {
        if (StringUtils.isNotBlank(dto.getOriginFcCode())
                && StringUtils.isNotBlank(dto.getDestFcCode())
                && dto.getOriginFcCode().trim().equalsIgnoreCase(dto.getDestFcCode().trim())) {
            dto.addError(TobImportErrorMessages.FC_CODE_CANNOT_BE_SAME);
        }
    }

    /**
     * 运输方式校验
     */
    private void validateDeliveryMode(TobPriceCardImportDTO dto) {
        if (StringUtils.isBlank(dto.getDeliveryMode())) {
            return;
        }

        // 字典值映射必须由外部设置
        if (dictValuesMap == null) {
            log.error("字典值映射未设置，无法进行校验");
            dictValuesMap = new HashMap<>();
        }

        Set<String> validValues = dictValuesMap.get(DICT_DELIVERY_MODE);

        if (validValues == null || !validValues.contains(dto.getDeliveryMode().trim())) {
            // 动态生成错误提示，显示所有有效选项
            if (validValues != null && !validValues.isEmpty()) {
                String validOptions = validValues.stream()
                        .filter(StringUtils::isNotBlank)
                        .sorted()
                        .collect(Collectors.joining("或"));
                dto.addError(String.format("【运输方式】只能填写：%s", validOptions));
            } else {
                dto.addError("【运输方式】字典数据未加载");
            }
        }
    }

    /**
     * 发货模式校验
     */
    private void validateShippingMode(TobPriceCardImportDTO dto) {
        if (StringUtils.isBlank(dto.getShippingMode())) {
            return;
        }

        // 字典值映射必须由外部设置
        if (dictValuesMap == null) {
            log.error("字典值映射未设置，无法进行校验");
            dto.addError("【发货模式】字典数据未加载");
            return;
        }

        Set<String> validValues = dictValuesMap.get(DICT_SHIPPING_MODE);

        if (validValues == null || !validValues.contains(dto.getShippingMode().trim())) {
            // 动态生成错误提示，显示所有有效选项
            if (validValues != null && !validValues.isEmpty()) {
                String validOptions = validValues.stream()
                        .filter(StringUtils::isNotBlank)
                        .sorted()
                        .collect(Collectors.joining("或"));
                dto.addError(String.format("【发货模式】只能填写：%s", validOptions));
            } else {
                dto.addError("【发货模式】字典数据未加载");
            }
        }
    }

    /**
     * 托盘类型校验
     */
    private void validatePalletType(TobPriceCardImportDTO dto) {
        String shippingMode = dto.getShippingMode();
        String palletType = dto.getPalletType();

        // 如果发货模式=按托，托盘类型必填
        if ("按托".equals(shippingMode) && StringUtils.isBlank(palletType)) {
            dto.addError(TobImportErrorMessages.PALLET_TYPE_REQUIRED_WHEN_BY_PALLET);
            return;
        }

        // 如果发货模式!=按托，托盘类型不可填
        if (!"按托".equals(shippingMode) && StringUtils.isNotBlank(palletType)) {
            dto.addError(TobImportErrorMessages.CAR_TYPE_REQUIRED_WHEN_BY_PALLET);
            return;
        }

        // 如果托盘类型不为空，校验是否在字典中
        if (StringUtils.isNotBlank(palletType)) {
            // 字典值映射必须由外部设置
            if (dictValuesMap == null) {
                log.error("字典值映射未设置，无法进行校验");
                dto.addError("【托盘类型】字典数据未加载");
                return;
            }

            Set<String> validValues = dictValuesMap.get(DICT_PALLET_TYPE);

            if (validValues == null || !validValues.contains(palletType.trim())) {
                // 动态生成错误提示，显示所有有效选项
                if (validValues != null && !validValues.isEmpty()) {
                    String validOptions = validValues.stream()
                            .filter(StringUtils::isNotBlank)
                            .sorted()
                            .collect(Collectors.joining("或"));
                    dto.addError(String.format("【托盘类型】只能填写：%s", validOptions));
                } else {
                    dto.addError("【托盘类型】字典数据未加载");
                }
            }
        }
    }

    /**
     * 数量范围格式校验
     */
    public void validateQuantityRange(TobPriceCardImportDTO dto) {
        String quantityRange = dto.getQuantityRange();
        if (StringUtils.isBlank(quantityRange)) {
            return;
        }

        // 必须包含"数量"关键字
        if (!quantityRange.contains("数量")) {
            dto.addError(TobImportErrorMessages.QUANTITY_RANGE_MISSING_KEYWORD);
            return;
        }

        // 检查是否包含运算符
        boolean hasOperator = quantityRange.contains(">") || quantityRange.contains("≥")
                || quantityRange.contains("<") || quantityRange.contains("≤")
                || quantityRange.contains("=") || quantityRange.contains("＞")
                || quantityRange.contains("＜") || quantityRange.contains("＝")
                || quantityRange.contains(">=") || quantityRange.contains("<=");

        if (!hasOperator) {
            dto.addError(TobImportErrorMessages.QUANTITY_RANGE_MISSING_KEYWORD);
            return;
        }

        // 检查格式是否正确（参考仓库价卡的checkIsValidRange方法）
        if (!checkIsValidRange(quantityRange)) {
            dto.addError(TobImportErrorMessages.QUANTITY_RANGE_FORMAT_ERROR);
        }
    }

    /**
     * 检查范围格式是否正确
     * 支持格式：
     * - 条件名称 > 数字
     * - 条件名称 < 数字
     * - 数字 < 条件名称 < 数字
     * - 数字 > 条件名称 > 数字
     * - 数字 < 条件名称
     * - 数字 > 条件名称
     * - 条件名称 = 数字
     * - 数字 <= 条件名称 <= 数字 (相等边界)
     *
     * @param text 范围文本
     * @return true=格式正确, false=格式错误
     */
    private boolean checkIsValidRange(String text) {
        if (StringUtils.isBlank(text)) {
            return false;
        }

        // 移除空格
        text = text.replaceAll("\\s+", "");

        String escapedName = "数量";

        // 数字正则（支持整数和小数，包括BigDecimal格式）
        String numberPattern = "([0-9]+(\\.[0-9]+)?)";

        // 运算符正则（支持中英文、全角半角、两字符组合）
        // 注意：要先匹配两字符的 >= 和 <=，然后才匹配单字符的
        String gtePattern = "(>=|>|＞|≥)";    // 大于等于：支持 >=、>、＞、≥
        String ltePattern = "(<=|<|＜|≤)";    // 小于等于：支持 <=、<、＜、≤
        String eqPattern = "(=|＝)";          // 等于：支持 =、＝

        // 定义各种格式的正则表达式
        // 1. 条件名称 > 数字
        String conditionGtNumber = "^" + escapedName + "\\s*" + gtePattern + "\\s*" + numberPattern + "$";

        // 2. 条件名称 < 数字
        String conditionLtNumber = "^" + escapedName + "\\s*" + ltePattern + "\\s*" + numberPattern + "$";

        // 3. 条件名称 = 数字
        String conditionEqNumber = "^" + escapedName + "\\s*" + eqPattern + "\\s*" + numberPattern + "$";

        // 4. 数字 < 条件名称 < 数字
        String numberLtConditionLtNumber = "^" + numberPattern + "\\s*" + ltePattern + "\\s*" + escapedName + "\\s*" + ltePattern + "\\s*" + numberPattern + "$";

        // 5. 数字 > 条件名称 > 数字
        String numberGtConditionGtNumber = "^" + numberPattern + "\\s*" + gtePattern + "\\s*" + escapedName + "\\s*" + gtePattern + "\\s*" + numberPattern + "$";

        // 6. 数字 < 条件名称
        String numberLtCondition = "^" + numberPattern + "\\s*" + ltePattern + "\\s*" + escapedName + "$";

        // 7. 数字 > 条件名称
        String numberGtCondition = "^" + numberPattern + "\\s*" + gtePattern + "\\s*" + escapedName + "$";

        // 8. 数字 <= 条件名称 <= 数字 (相等边界)
        String numberLteConditionLteNumber = "^" + numberPattern + "\\s*" + ltePattern + "\\s*" + escapedName + "\\s*" + ltePattern + "\\s*" + numberPattern + "$";

        // 9. 数字 = 条件名称 = 数字 (相等值)
        String numberEqConditionEqNumber = "^" + numberPattern + "\\s*" + eqPattern + "\\s*" + escapedName + "\\s*" + eqPattern + "\\s*" + numberPattern + "$";
        String numberEqConditionEqLeft = "^" + numberPattern + "\\s*" + eqPattern + "\\s*" + escapedName + "$";
        String numberEqConditionEqRight = "^" + escapedName + "\\s*" + eqPattern + "\\s*" + numberPattern + "$";

        boolean isValid = text.matches(conditionGtNumber) ||
                text.matches(conditionLtNumber) ||
                text.matches(conditionEqNumber) ||
                text.matches(numberLtConditionLtNumber) ||
                text.matches(numberGtConditionGtNumber) ||
                text.matches(numberLtCondition) ||
                text.matches(numberGtCondition) ||
                text.matches(numberLteConditionLteNumber) ||
                text.matches(numberEqConditionEqLeft) ||
                text.matches(numberEqConditionEqRight) ||
                text.matches(numberEqConditionEqNumber);

        // 额外检查：对于类似 "数量<0" 或 "0>数量" 的情况，虽然格式正确但逻辑上不合理，应返回false
        if (isValid) {
            // 检查 "数量<数字" 或 "数量<=数字" 且数字为0或负数的情况
            String negativeCheckPattern = "^" + escapedName + "\\s*(<|<=|＜|≤)" + "\\s*(" + numberPattern + ")$";
            Pattern pattern = Pattern.compile(negativeCheckPattern);
            java.util.regex.Matcher matcher = pattern.matcher(text);
            if (matcher.matches()) {
                try {
                    String valueGroup = matcher.group(2);  // 第2组是数字
                    if (valueGroup != null) {
                        double value = Double.parseDouble(valueGroup);
                        if (value <= 0) {
                            return false; // 数量不能小于等于0
                        }
                    }
                } catch (NumberFormatException | IndexOutOfBoundsException | IllegalStateException e) {
                    log.warn("解析数值时出错: {}", text, e);
                    return false;
                }
            }
            
            // 检查 "数字>数量" 且数字为0或负数的情况
            String negativeCheckPattern2 = "^(" + numberPattern + ")\\s*(>|>=|＞|≥)" + "\\s*" + escapedName + "$";
            pattern = Pattern.compile(negativeCheckPattern2);
            matcher = pattern.matcher(text);
            if (matcher.matches()) {
                try {
                    String valueGroup = matcher.group(1);  // 第1组是数字
                    if (valueGroup != null) {
                        double value = Double.parseDouble(valueGroup);
                        if (value <= 0) {
                            return false; // 数量不能小于等于0
                        }
                    }
                } catch (NumberFormatException | IndexOutOfBoundsException | IllegalStateException e) {
                    log.warn("解析数值时出错: {}", text, e);
                    return false;
                }
            }
            
            // 检查 "数字<数量" 且数字为0或负数的情况
            String negativeCheckPattern3 = "^(" + numberPattern + ")\\s*(<|<=|＜|≤)" + "\\s*" + escapedName + "$";
            pattern = Pattern.compile(negativeCheckPattern3);
            matcher = pattern.matcher(text);
            if (matcher.matches()) {
                try {
                    String valueGroup = matcher.group(1);  // 第1组是数字
                    if (valueGroup != null) {
                        double value = Double.parseDouble(valueGroup);
                        if (value <= 0) {
                            return false; // 数量不能小于等于0
                        }
                    }
                } catch (NumberFormatException | IndexOutOfBoundsException | IllegalStateException e) {
                    log.warn("解析数值时出错: {}", text, e);
                    return false;
                }
            }

            // 检查双边范围中最小值大于等于最大值的情况（除了相等的情况）
            String doubleRangePattern = "([0-9.]+)\\s*([<＜>＞])\\s*[^0-9]+\\s*([<＜>＞])\\s*([0-9.]+)";
            pattern = Pattern.compile(doubleRangePattern);
            matcher = pattern.matcher(text);
            if (matcher.matches()) {
                try {
                    // 明确指定捕获组的名称，提高可读性
                    String minGroup = matcher.group(1);  // 第一个数字
                    // group(2) 是第一个操作符
                    // group(3) 是第二个操作符
                    String maxGroup = matcher.group(4);  // 第二个数字
                    
                    if (minGroup != null && maxGroup != null) {
                        double minValue = Double.parseDouble(minGroup);
                        double maxValue = Double.parseDouble(maxGroup);
                        // 如果最小值大于最大值，则无效
                        if (minValue > maxValue) {
                            return false;
                        }

                        if (minValue == maxValue) {
                            return false;
                        }
                    } else {
                        log.warn("无法获取有效的范围值: {}, minGroup={}, maxGroup={}", text, minGroup, maxGroup);
                        return false;
                    }
                } catch (NumberFormatException | IndexOutOfBoundsException | IllegalStateException e) {
                    log.warn("解析范围数值时出错: {}", text, e);
                    return false;
                }
            }
        }

        return isValid;
    }

    /**
     * 价格校验
     */
    public void validatePrice(TobPriceCardImportDTO dto) {
        String price = dto.getPrice();
        if (StringUtils.isBlank(price)) {
            return;
        }

        try {
            BigDecimal priceValue = new BigDecimal(price.trim());
            if (priceValue.compareTo(BigDecimal.ZERO) <= 0 || priceValue.compareTo(new BigDecimal("999999999")) >= 0) {
                dto.addError(TobImportErrorMessages.PRICE_INVALID_FORMAT);
            }
        } catch (NumberFormatException e) {
            dto.addError(TobImportErrorMessages.PRICE_INVALID_FORMAT);
        }
    }

    /**
     * 单位校验
     */
    public void validateUnit(TobPriceCardImportDTO dto) {
        String unit = dto.getUnit();
        if (StringUtils.isBlank(unit)) {
            return;
        }

        String unitTrimmed = unit.trim();
        if (!"/车".equals(unitTrimmed) && !"/托".equals(unitTrimmed)) {
            dto.addError(TobImportErrorMessages.UNIT_INVALID);
        }
    }

    /**
     * 币种校验
     */
    public void validateCurrency(TobPriceCardImportDTO dto) {
        if (StringUtils.isBlank(dto.getCurrency())) {
            return;
        }

        // 字典值映射必须由外部设置
        if (dictCodesMap == null) {
            log.error("字典值映射未设置，无法进行校验");
            dto.addError("【币种】字典数据未加载");
            return;
        }

        Set<String> validValues = dictCodesMap.get(DICT_CURRENT);
        String currencyUpper = dto.getCurrency().trim().toUpperCase();

        if (validValues == null || !validValues.contains(currencyUpper)) {
            // 币种选项太多，只提示不存在即可
            dto.addError(TobImportErrorMessages.CURRENCY_NOT_EXISTS);
        }
    }

    /**
     * 生效日期校验
     */
    public void validateEffectiveDate(TobPriceCardImportDTO dto) {
        String effectiveDate = dto.getEffectiveDate();
        if (StringUtils.isBlank(effectiveDate)) {
            return;
        }

        if (!isValidDateRange(effectiveDate.trim())) {
            dto.addError(TobImportErrorMessages.EFFECTIVE_DATE_FORMAT_ERROR);
        }
    }

    /**
     * 校验日期格式
     * 支持：yyyy-mm-dd 或 yyyy/mm/dd
     */
    private boolean isValidDateRange(String text) {
        if (StringUtils.isBlank(text)) {
            return false;
        }

        // 支持单个日期：yyyy-mm-dd 或 yyyy/mm/dd
        String datePattern = "\\d{4}[-/]\\d{1,2}[-/]\\d{1,2}";

        return Pattern.matches(datePattern, text);
    }

    /**
     * 中文字典值转换为code
     */
    public void convertChineseToCode(TobPriceCardImportDTO dto) {
        // 幂等性检查：如果发货模式code已经有值，说明已经转换过，直接返回
        if (StringUtils.isNotBlank(dto.getShippingModeCode())) {
            log.debug("第 {} 行数据已转换过code，跳过", dto.getRowIndex());
            return;
        }

        // 字典code到value映射必须由外部设置
        if (dictCodeToValueMap == null) {
            log.error("字典code到value映射未设置，无法进行转换");
            dto.addError("系统错误：字典数据未加载");
            return;
        }

        // 转换运输方式
        dto.setDeliveryModeCode(getCodeFromDict(dictCodeToValueMap, DICT_DELIVERY_MODE, dto.getDeliveryMode()));

        // 转换发货模式
        dto.setShippingModeCode(getCodeFromDict(dictCodeToValueMap, DICT_SHIPPING_MODE, dto.getShippingMode()));

        // 转换托盘类型
        dto.setPalletTypeCode(getCodeFromDict(dictCodeToValueMap, DICT_PALLET_TYPE, dto.getPalletType()));

        log.debug("第 {} 行数据code转换完成", dto.getRowIndex());
    }

    /**
     * 从字典映射中获取code
     */
    private String getCodeFromDict(Map<String, Map<String, String>> dictMap, String dictCode, String chineseValue) {
        if (StringUtils.isBlank(chineseValue)) {
            return null;
        }

        Map<String, String> codeMap = dictMap.get(dictCode);
        if (codeMap == null) {
            return null;
        }

        return codeMap.get(chineseValue.trim());
    }

}

