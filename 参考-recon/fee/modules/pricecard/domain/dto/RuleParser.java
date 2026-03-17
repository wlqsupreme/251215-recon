package org.bsq.tms.fee.modules.pricecard.domain.dto;

import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.bsq.tms.fee.common.constants.PriceCardConstants;
import org.bsq.tms.fee.common.converter.LengthConverter;
import org.bsq.tms.fee.common.converter.UnitConverter;
import org.bsq.tms.fee.common.converter.WeightConverter;
import org.bsq.tms.fee.modules.pricecard.domain.entity.PriceCardConditionDict;
import org.bsq.tms.fee.modules.pricecard.service.IPriceCardConditionDictService;
import org.jeecg.bestqi.dict.DictHandler;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 规则解析器
 * 负责解析Excel中的计费条件规则文本，生成condition_param和condition_expression
 */
@Component
@Slf4j
public class RuleParser {

    @Resource
    private IPriceCardConditionDictService priceCardConditionDictService;

    // 单位换算器Map
    private static final Map<String, UnitConverter> CONVERTERS = Map.of(
            "edgeSum", new LengthConverter(),
            "height", new LengthConverter(),
            "width", new LengthConverter(),
            "length", new LengthConverter(),
            "weight", new WeightConverter(),
            "weightSku", new WeightConverter(),
            "weightBox", new WeightConverter()
    );
    @Autowired
    private DictHandler dictHandler;

    /**
     * 解析条件规则（主入口）
     *
     * @param conditionCode 条件Code
     * @param ruleText      规则文本（可能为null或空字符串）
     * @return 解析结果
     */
    public ConditionRuleResult parse(String conditionCode, String ruleText) {
        log.debug("开始解析条件规则 - conditionCode: {}, ruleText: {}", conditionCode, ruleText);
        
        // 1. 获取条件字典配置
        PriceCardConditionDict dict = getConditionDict(conditionCode);
        if (Objects.isNull(dict)) {
            log.warn("未找到条件字典配置: {}", conditionCode);
            return null;
        }
        
        log.debug("找到条件字典配置 - conditionType: {}", dict.getConditionType());

        // 2. 特殊处理：布尔标签类型（自提标签、加急标签）允许规则为空，默认为true
        if ("BOOLEAN".equals(dict.getConditionType())) {
            log.debug("布尔类型条件，使用默认值");
            return parseBooleanDefault(dict);
        }

        if (ruleText == null || ruleText.trim().isEmpty()) {
            log.debug("规则文本为空，返回null");
            return null;
        }

        // 3. 检查是否需要单位换算
        if (needsUnitConversion(conditionCode)) {
            log.debug("需要单位换算，使用parseWithUnitConversion");
            return parseWithUnitConversion(conditionCode, ruleText);
        }

        // 4. 根据类型分发解析
        ConditionRuleResult result = switch (dict.getConditionType()) {
            case "ENUM" -> parseEnum(ruleText, dict);
            case "RANGE" -> parseRange(ruleText, conditionCode);
            case "DATE_RANGE" -> parseDateRange(ruleText, dict);
            default -> null;
        };
        
        log.debug("解析条件规则完成 - expression: {}", result);
        return result;
    }

    /**
     * 解析布尔类型默认值
     */
    private ConditionRuleResult parseBooleanDefault(PriceCardConditionDict dict) {
        Map<String, Object> params = new HashMap<>();
        params.put("value", true);

        // 从模板生成表达式
        String expression = dict.getConditionExpression()
                .replace("${value}", String.valueOf(true));

        return new ConditionRuleResult(params, expression);
    }

    /**
     * 获取条件字典配置（使用Redis缓存）
     */
    private PriceCardConditionDict getConditionDict(String conditionCode) {
        log.debug("获取条件字典配置 - conditionCode: {}", conditionCode);
        return priceCardConditionDictService.getByConditionCode(conditionCode);
    }

    /**
     * 判断是否需要单位换算
     */
    private boolean needsUnitConversion(String conditionCode) {
        return "edgeSum".equals(conditionCode) || "weight".equals(conditionCode) || "weightSku".equals(conditionCode) || "weightBox".equals(conditionCode) || "length".equals(conditionCode)
                || "width".equals(conditionCode)|| "height".equals(conditionCode);
    }

    /**
     * 解析带单位换算的规则
     */
    private ConditionRuleResult parseWithUnitConversion(String conditionCode, String ruleText) {
        log.debug("解析带单位换算的规则 - conditionCode: {}, ruleText: {}", conditionCode, ruleText);
        
        // 1. 提取单位，如果没有单位则使用默认单位
        String unit = extractUnit(ruleText);
        if (unit == null) {
            // 使用默认单位：重量默认kg，长度默认cm
            unit = getDefaultUnit(conditionCode);
            log.debug("未找到单位，使用默认单位: {}", unit);
        } else {
            log.debug("提取到单位: {}", unit);
        }

        // 2. 获取换算器
        UnitConverter converter = CONVERTERS.get(conditionCode);
        if (converter == null) {
            log.warn("未找到换算器: {}", conditionCode);
            return null;
        }

        // 3. 检测"超出"关键字
        if (ruleText.contains(PriceCardConstants.EXCEED)) {
            return parseExcessRuleWithUnit(ruleText, conditionCode, unit, converter);
        }

        // 4. 移除单位后解析数值和操作符
        String textWithoutUnit = removeUnit(ruleText, unit);

        // 5. 解析范围
        RangeParseResult rangeResult = parseRangeText(textWithoutUnit);

        // 6. 构建结果
        Map<String, Object> params = new HashMap<>();
        params.put("unit", unit.toLowerCase(Locale.ROOT));

        StringBuilder expression = new StringBuilder();

        if (rangeResult.isDoubleRange) {
            // 双边范围：0 < X ≤ 120
            params.put("operator", rangeResult.operator);
            params.put("operator2", rangeResult.operator2);
            params.put("minValue", rangeResult.minValue);
            params.put("maxValue", rangeResult.maxValue);

            // 换算
            double standardMin = round(converter.convert(rangeResult.minValue, unit), 2);
            double standardMax = round(converter.convert(rangeResult.maxValue, unit), 2);
            params.put("standardMinValue", standardMin);
            params.put("standardMaxValue", standardMax);

            // 生成表达式
            expression.append(conditionCode).append(" ").append(rangeResult.operator).append(" ").append(standardMin);
            expression.append(" && ");
            expression.append(conditionCode).append(" ").append(rangeResult.operator2).append(" ").append(standardMax);

        } else {
            // 单边范围：X ≤ 120
            params.put("operator", rangeResult.operator);
            params.put("value", rangeResult.value);

            // 换算
            double standardValue = round(converter.convert(rangeResult.value, unit), 2);
            params.put("standardValue", standardValue);

            // 生成表达式
            expression.append(conditionCode).append(" ").append(rangeResult.operator).append(" ").append(standardValue);
        }

        return new ConditionRuleResult(params, expression.toString());
    }

    /**
     * 解析带单位的超出规则："超出3 lb的部分"
     */
    private ConditionRuleResult parseExcessRuleWithUnit(String ruleText, String conditionCode,
                                                        String unit, UnitConverter converter) {
        // 提取数字：超出3 lb的部分 → 3
        Pattern pattern = Pattern.compile("([0-9.]+)");
        Matcher matcher = pattern.matcher(ruleText);

        if (!matcher.find()) {
            throw new IllegalArgumentException("无法解析超出规则: " + ruleText);
        }

        double originalValue = Double.parseDouble(matcher.group(1));

        // 单位换算
        double standardValue = round(converter.convert(originalValue, unit), 4);

        Map<String, Object> params = new HashMap<>();
        params.put("operator", ">");
        params.put("value", originalValue);
        params.put("unit", unit);
        params.put("standardValue", standardValue);

        // 生成表达式（使用标准单位的值）
        String expression = conditionCode + " > " + standardValue;

        return new ConditionRuleResult(params, expression);
    }

    /**
     * 从文本中提取单位
     */
    private String extractUnit(String text) {
        // 定义所有可能的单位（按长度排序，长的在前）
        String[] allUnits = {"inch", "cm", "INCH", "CM", "厘米", "英寸", "lb", "kg", "LB", "KG", "磅", "千克"};

        for (String unit : allUnits) {
            if (text.contains(unit)) {
                return unit;
            }
        }

        return null;
    }

    /**
     * 获取默认单位
     *
     * @param conditionCode 条件code
     * @return 默认单位（重量默认kg，长度默认cm）
     */
    private String getDefaultUnit(String conditionCode) {
        return switch (conditionCode) {
            case "weight" -> "kg";      // 重量默认千克
            case "edgeSum" -> "cm";     // 三边之和默认厘米
            case "height" -> "cm";     // 三边之和默认厘米
            case "width" -> "cm";     // 三边之和默认厘米
            case "length" -> "cm";     // 三边之和默认厘米
            default -> "kg";             // 其他默认千克
        };
    }

    /**
     * 移除单位
     */
    private String removeUnit(String text, String unit) {
        return text.replace(unit, "").trim();
    }

    /**
     * 解析范围文本
     * 支持格式：0<X≤120, 0＜X≤120, 0<=X<=120, 0>=X>=120, X≤120, X>=5, X<=100, 30<=X
     */
    private RangeParseResult parseRangeText(String text) {
        // 标准化双字符运算符为单字符（>= -> ≥, <= -> ≤）
        text = text.replaceAll("\\s+", "")
                .replace(">=", "≥").replace("<=", "≤");

        // 数字正则（支持整数和小数，包括BigDecimal格式）
        String numberPattern = "([0-9]+(\\.[0-9]+)?)";
        String escapedName = "数量";
        String eqPattern = "(=|＝)";          // 等于：支持 =、＝

        // 数字 = 条件名称 = 数字 (相等值)
        String numberEqConditionEqNumber = "^" + numberPattern + "\\s*" + eqPattern + "\\s*" + escapedName + "\\s*" + eqPattern + "\\s*" + numberPattern + "$";
        String numberEqConditionEqLeft = "^" + numberPattern + "\\s*" + eqPattern + "\\s*" + escapedName + "$";
        String numberEqConditionEqRight = "^" + escapedName + "\\s*" + eqPattern + "\\s*" + numberPattern + "$";

        boolean isValid = text.matches(numberEqConditionEqLeft) ||
                text.matches(numberEqConditionEqRight) ||
                text.matches(numberEqConditionEqNumber);

        if (isValid) {
            try {
                Pattern pattern = Pattern.compile(numberPattern);
                Matcher matcher = pattern.matcher(text);

                // 双边范围
                RangeParseResult result = new RangeParseResult();
                result.isDoubleRange = true;

                // 确保能匹配到数字
                if (matcher.find()) {
                    result.minValue = Double.parseDouble(matcher.group(1));
                    // 如果还有下一个数字，则也提取出来
                    if (matcher.find()) {
                        result.maxValue = Double.parseDouble(matcher.group(1));
                    } else {
                        // 如果没有第二个数字，使用第一个数字作为最大值
                        result.maxValue = result.minValue;
                    }
                }

                // 设置操作符为等号
                result.operator = "=";
                result.operator2 = "=";
                return result;
            } catch (NumberFormatException | IllegalStateException e) {
                log.warn("解析等值范围表达式时出错: {}", text, e);
                throw new IllegalArgumentException("无法解析范围: " + text, e);
            }
        }

        // 双边范围正则：0<X≤120, 0＜X≤120
        String doubleRangePattern = "([0-9.]+)\\s*([<＜≤≥>＞])\\s*[^0-9]+\\s*([<＜≤≥>＞])\\s*([0-9.]+)";
        Pattern pattern = Pattern.compile(doubleRangePattern);
        Matcher matcher = pattern.matcher(text);

        if (matcher.find()) {
            try {
                // 双边范围
                RangeParseResult result = new RangeParseResult();
                result.isDoubleRange = true;
                result.minValue = Double.parseDouble(matcher.group(1));
                String firstOperator = normalizeOperator(matcher.group(2));
                // 第一个运算符需要反转：10 < X 应该变成 X > 10
                result.operator = reverseOperator(firstOperator);
                result.operator2 = normalizeOperator(matcher.group(3));
                result.maxValue = Double.parseDouble(matcher.group(4));
                return result;
            } catch (NumberFormatException | IllegalStateException e) {
                log.warn("解析双边范围表达式时出错: {}", text, e);
                throw new IllegalArgumentException("无法解析范围: " + text, e);
            }
        }

        // 单边范围正则：X≤120, X＞100, 30≤X, 30>=X
        // 匹配模式：数字+运算符+非数字 或 非数字+运算符+数字
        String singleRangePattern = "([0-9.]+)\\s*([<＜≤≥>＞])\\s*([^0-9]+)|([^0-9]+)\\s*([<＜≤≥>＞])\\s*([0-9.]+)";
        pattern = Pattern.compile(singleRangePattern);
        matcher = pattern.matcher(text);

        if (matcher.find()) {
            try {
                RangeParseResult result = new RangeParseResult();
                result.isDoubleRange = false;

                // 确定匹配的是哪种模式
                if (matcher.group(1) != null) {
                    // 模式1: 数字+运算符+非数字 (例如: 30<=X)
                    double value = Double.parseDouble(matcher.group(1));
                    String operator = normalizeOperator(matcher.group(2));
                    // 需要反转运算符，因为形式是 数字<=X，需要转换为 X>=数字
                    result.operator = reverseOperator(operator);
                    result.value = value;
                } else {
                    // 模式2: 非数字+运算符+数字 (例如: X<=120)
                    String operator = normalizeOperator(matcher.group(5));
                    double value = Double.parseDouble(matcher.group(6));
                    result.operator = operator;
                    result.value = value;
                }
                return result;
            } catch (NumberFormatException | IllegalStateException e) {
                log.warn("解析单边范围表达式时出错: {}", text, e);
                throw new IllegalArgumentException("无法解析范围: " + text, e);
            }
        }

        throw new IllegalArgumentException("无法解析范围: " + text);
    }

    /**
     * 解析ENUM类型
     */
    private ConditionRuleResult parseEnum(String ruleText, PriceCardConditionDict dict) {
        String trimmedValue = ruleText.trim();
        String conditionCode = dict.getConditionCode();

        // 对于 ENUM 类型，尝试将中文值转换为字典code
        // 字典code命名约定：price_card_ + conditionCode转snake_case
        String dictCode = generateDictCode(conditionCode);
        String codeValue = convertChineseToCode(dictCode, trimmedValue);

        // 额外防护：如果转换结果为null（理论上不应该发生，但增加保护），使用原值
        if (codeValue == null) {
            log.warn("枚举类型转换结果为null，使用原值: {}", trimmedValue);
            codeValue = trimmedValue;
        }

        log.debug("枚举类型转换: {} -> {} (字典: {})", trimmedValue, codeValue, dictCode);

        Map<String, Object> params = new HashMap<>();
        params.put("value", codeValue);

        // 从模板生成表达式，使用字典code
        String expression = dict.getConditionExpression()
                .replace("${value}", codeValue);

        return new ConditionRuleResult(params, expression);
    }

    /**
     * 生成字典code
     * 命名约定：price_card_ + conditionCode转snake_case
     * 例如：palletType -> price_card_pallet_type
     *
     * @param conditionCode 条件code（camelCase格式）
     * @return 字典code（snake_case格式）
     */
    private String generateDictCode(String conditionCode) {
        // 将 camelCase 转换为 snake_case
        String snakeCase = conditionCode.replaceAll("([a-z])([A-Z])", "$1_$2").toLowerCase();
        return "price_card_" + snakeCase;
    }

    /**
     * 将中文值转换为字典code
     *
     * @param dictCode     字典code
     * @param chineseValue 中文值
     * @return 字典item的value（code），如果转换失败或找不到则返回原值
     */
    private String convertChineseToCode(String dictCode, String chineseValue) {
        try {
            Map<String, Map<String, String>> dictCodeToValueMap = dictHandler.queryDictCodeToItemTextToValueByCodeList(Collections.singletonList(dictCode));
            if (dictCodeToValueMap == null || dictCodeToValueMap.get(dictCode) == null) {
                log.warn("字典不存在: {}, 返回原值: {}", dictCode, chineseValue);
                return chineseValue;
            }
            
            String codeValue = dictCodeToValueMap.get(dictCode).get(chineseValue);
            if (codeValue == null) {
                log.warn("字典值不存在: {} -> {}, 返回原值", dictCode, chineseValue);
                return chineseValue;
            }
            
            return codeValue;
        } catch (Exception e) {
            log.error("转换字典值失败: {} -> {}", chineseValue, dictCode, e);
            return chineseValue;
        }
    }

    /**
     * 公共方法：将条件规则中的中文值转换为字典code
     * 用于在保存 condition_expression_name 时也进行转换
     * <p>
     * 通过查询 price_card_condition_dict 表判断条件类型：
     * - 如果 condition_type = "ENUM"，则进行字典转换
     * - 否则返回原值
     *
     * @param conditionCode 条件code（如：palletType）
     * @param chineseValue  中文值（如：标准托盘）
     * @return 字典code（如：standard_pallet），如果不需要转换或转换失败则返回原值
     */
    public String convertValueToCode(String conditionCode, String chineseValue) {
        if (StringUtils.isBlank(chineseValue) || StringUtils.isBlank(conditionCode)) {
            return chineseValue;
        }

        try {
            // 1. 查询条件字典配置
            PriceCardConditionDict dict = getConditionDict(conditionCode);
            if (dict == null) {
                log.debug("未找到条件配置: {}, 不进行转换", conditionCode);
                return chineseValue;
            }

            // 2. 判断是否为 ENUM 类型
            if (!"ENUM".equals(dict.getConditionType())) {
                log.debug("条件 {} 不是 ENUM 类型，不进行转换", conditionCode);
                return chineseValue;
            }

            // 3. 生成字典code并转换
            String dictCode = generateDictCode(conditionCode);
            return convertChineseToCode(dictCode, chineseValue);

        } catch (Exception e) {
            log.error("转换条件值失败: {} -> {}", conditionCode, chineseValue, e);
            return chineseValue;
        }
    }

    /**
     * 解析RANGE类型
     */
    private ConditionRuleResult parseRange(String ruleText, String conditionCode) {
        // 检测"超出"关键字
        if (ruleText.contains(PriceCardConstants.EXCEED)) {
            return parseExcessRule(ruleText, conditionCode);
        }

        // 解析范围
        RangeParseResult rangeResult = parseRangeText(ruleText);

        Map<String, Object> params = new HashMap<>();
        StringBuilder expression = new StringBuilder();

        if (rangeResult.isDoubleRange) {
            // 双边范围
            params.put("operator", rangeResult.operator);
            params.put("operator2", rangeResult.operator2);
            params.put("minValue", rangeResult.minValue);
            params.put("maxValue", rangeResult.maxValue);

            if ("=".equals(rangeResult.operator) && "=".equals(rangeResult.operator2)) {
                expression.append(conditionCode).append(" ").append("==").append(" ").append(rangeResult.minValue);
                expression.append(" && ");
                expression.append(conditionCode).append(" ").append("==").append(" ").append(rangeResult.maxValue);
            } else {
                expression.append(conditionCode).append(" ").append(rangeResult.operator).append(" ").append(rangeResult.minValue);
                expression.append(" && ");
                expression.append(conditionCode).append(" ").append(rangeResult.operator2).append(" ").append(rangeResult.maxValue);
            }

        } else {
            // 单边范围
            params.put("operator", rangeResult.operator);
            params.put("value", rangeResult.value);

            expression.append(conditionCode).append(" ").append(rangeResult.operator).append(" ").append(rangeResult.value);
        }

        return new ConditionRuleResult(params, expression.toString());
    }

    /**
     * 解析超出规则："超出500的部分"
     */
    private ConditionRuleResult parseExcessRule(String ruleText, String conditionCode) {
        // 提取数字：超出500的部分 → 500
        Pattern pattern = Pattern.compile("([0-9.]+)");
        Matcher matcher = pattern.matcher(ruleText);

        if (!matcher.find()) {
            throw new IllegalArgumentException("无法解析超出规则: " + ruleText);
        }

        try {
            double threshold = Double.parseDouble(matcher.group(1));

            Map<String, Object> params = new HashMap<>();
            params.put("operator", ">");
            params.put("value", threshold);

            // 生成表达式
            String expression = conditionCode + " > " + threshold;

            return new ConditionRuleResult(params, expression);
        } catch (NumberFormatException e) {
            log.warn("解析超出规则数值时出错: {}", ruleText, e);
            throw new IllegalArgumentException("无法解析超出规则: " + ruleText, e);
        }
    }

    /**
     * 解析DATE_RANGE类型
     */
    private ConditionRuleResult parseDateRange(String ruleText, PriceCardConditionDict dict) {
        // 分割日期范围：2025/10/16~2026/1/16
        String[] dates = ruleText.split("~");
        if (dates.length < 1) {
            throw new IllegalArgumentException("日期范围格式错误: " + ruleText);
        }

        String startDate = normalizeDate(dates[0].trim());
        String endDate = "";
        if (dates.length > 1) {
            endDate = normalizeDate(dates[1].trim());
        }
        if (StringUtils.isEmpty(endDate)) {
            endDate = "2099-12-31";
        }

        Map<String, Object> params = new HashMap<>();
        params.put("startDate", startDate);
        params.put("endDate", endDate);

        // 生成表达式
        String expression = dict.getConditionExpression()
                .replace("${startDate}", startDate)
                .replace("${endDate}", endDate);

        return new ConditionRuleResult(params, expression);
    }

    /**
     * 解析BOOLEAN类型
     */
    private ConditionRuleResult parseBoolean(String ruleText, PriceCardConditionDict dict) {
        boolean value = StringUtils.isEmpty(ruleText) || "是".equals(ruleText) || "true".equalsIgnoreCase(ruleText);

        Map<String, Object> params = new HashMap<>();
        params.put("value", value);

        // 从模板生成表达式
        String expression = dict.getConditionExpression()
                .replace("${value}", String.valueOf(value));

        return new ConditionRuleResult(params, expression);
    }

    /**
     * 标准化操作符（全角转半角）
     */
    private String normalizeOperator(String operator) {
        return operator.replace("＜", "<")
                .replace("＞", ">")
                .replace("≤", "<=")
                .replace("≥", ">=");
    }

    /**
     * 反转操作符（用于双边范围的第一个运算符）
     * 例如：10 < X 需要反转为 X > 10
     */
    private String reverseOperator(String operator) {
        return switch (operator) {
            case "<" -> ">";
            case "<=" -> ">=";
            case ">" -> "<";
            case ">=" -> "<=";
            default -> operator;
        };
    }

    /**
     * 标准化日期格式（yyyy/mm/dd → yyyy-mm-dd）
     */
    private String normalizeDate(String date) {
        return date.replace("/", "-");
    }

    /**
     * 四舍五入到指定小数位
     */
    private double round(double value, int scale) {
        return BigDecimal.valueOf(value)
                .setScale(scale, RoundingMode.HALF_UP)
                .doubleValue();
    }

    /**
     * 公共方法：解析范围文本（供外部调用）
     * 支持格式：0<X≤120, 0＜X≤120, 0<=X<=120, 0>=X>=120, X≤120, X>=5, X<=100
     *
     * @param ruleText 范围规则文本
     * @return 解析结果，如果解析失败返回null
     */
    public RangeParseResult parseRangeTextPublic(String ruleText) {
        if (StringUtils.isBlank(ruleText) || ruleText.contains(PriceCardConstants.EXCEED)) {
            return null;
        }

        try {
            return parseRangeText(ruleText);
        } catch (Exception e) {
            log.warn("解析范围失败: {}, 错误: {}", ruleText, e.getMessage());
            return null;
        }
    }

    /**
     * 范围解析结果（内部类）
     */
    public static class RangeParseResult {
        public boolean isDoubleRange;
        public String operator;
        public String operator2;
        public double minValue;
        public double maxValue;
        public double value;
    }
}

