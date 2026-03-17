package org.bsq.tms.fee.modules.storage.processor;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.fee.common.enums.StorageBillImportEnums;
import org.bsq.tms.fee.modules.accrual.domain.dto.StorageBillImportUserConfigItemSaveRequest;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 数据校验器：校验转换后的数据是否符合业务规则
 * 
 * 支持的数据类型：
 * - string：字符串类型（或不配置时默认，不进行类型校验）
 * - decimal：小数类型
 * - integer：整数类型
 * - double：双精度浮点数类型
 * - datetime：日期时间类型（支持多种格式，从storage_system_config读取）
 */
@Slf4j
@Component
public class DataValidator {

    private static final SimpleDateFormat outputFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");

    public ValidationResult validate(Map<String, Object> data, List<StorageBillImportUserConfigItemSaveRequest> userConfigItems, List<SimpleDateFormat> dateFormats) {
        if (data == null || CollUtil.isEmpty(userConfigItems)) {
            return ValidationResult.pass();
        }

        List<String> errorMessages = new ArrayList<>();
        Map<String, String> fieldHeaderMap = extractFieldHeaderMap(data);

        for (StorageBillImportUserConfigItemSaveRequest item : userConfigItems) {
            // 只校验 MAPPING 模式的配置项（其他模式由对应的 Handler 处理）
            if (item.getMappingMode() != StorageBillImportEnums.MappingMode.MAPPING) {
                continue;
            }

            String dbField = item.getDbField();
            if (StrUtil.isBlank(dbField)) {
                continue;
            }

            Object value = data.get(dbField);
            String valueType = item.getValueType();

            // 如果配置为 string 或未配置，则不进行类型校验
            if (StrUtil.isBlank(valueType) || "string".equalsIgnoreCase(valueType)) {
                continue;
            }

            // 如果值为空，跳过类型校验（必填校验由其他逻辑处理）
            if (value == null) {
                continue;
            }

            // 根据数据类型进行校验
            String fieldLabel = resolveFieldLabel(dbField, item, fieldHeaderMap);
            String error = validateDataType(value, valueType, dbField, fieldLabel, dateFormats, data);
            if (StrUtil.isNotBlank(error)) {
                errorMessages.add(error);
            }
        }

        if (CollUtil.isEmpty(errorMessages)) {
            return ValidationResult.pass();
        } else {
            return ValidationResult.fail(errorMessages);
        }
    }

    /**
     * 校验数据类型
     */
    private String validateDataType(Object value, String dataType, String fieldName,
                                   String fieldLabel, List<SimpleDateFormat> dateFormats,
                                   Map<String, Object> data) {
        String labelForMessage = StrUtil.isNotBlank(fieldLabel) ? fieldLabel : fieldName;
        try {
            switch (dataType.toLowerCase()) {
                case "decimal":
                    return validateDecimal(value, fieldName, labelForMessage, data);
                case "integer":
                    return validateInteger(value, fieldName, labelForMessage, data);
                case "double":
                    return validateDouble(value, fieldName, labelForMessage, data);
                case "datetime":
                    return validateDateTime(value, fieldName, labelForMessage, dateFormats, data);
                default:
                    log.warn("不支持的数据类型 | dataType={}, fieldName={}", dataType, fieldName);
                    return null;
            }
        } catch (Exception e) {
            log.error("数据类型校验异常 | dataType={}, fieldName={}, value={}, error={}", 
                    dataType, fieldName, value, e.getMessage(), e);
            return String.format("字段[%s]数据类型校验失败：%s", labelForMessage, e.getMessage());
        }
    }

    /**
     * 校验decimal类型
     * 统一转换为BigDecimal类型
     */
    private String validateDecimal(Object value, String fieldName, String fieldLabel, Map<String, Object> data) {
        try {
            if (value instanceof BigDecimal) {
                return null; // 已经是BigDecimal类型
            }
            // 统一转换为String，然后通过BigDecimal解析
            String strValue = value.toString().trim();
            BigDecimal bd = new BigDecimal(strValue);
            
            // 更新data中的值为BigDecimal类型（保持类型一致性）
            if (data != null && fieldName != null) {
                data.put(fieldName, bd);
            }
            return null;
        } catch (Exception e) {
            return String.format("字段[%s]必须是小数类型，当前值：%s", fieldLabel, value);
        }
    }

    /**
     * 校验integer类型
     * 对于包含小数的数字，自动取整
     */
    private String validateInteger(Object value, String fieldName, String fieldLabel, Map<String, Object> data) {
        try {
            if (value instanceof Integer || value instanceof Long) {
                return null;
            }
            // 统一转换为String，然后通过BigDecimal解析并取整
            String strValue = value.toString().trim();
            BigDecimal bd = new BigDecimal(strValue);
            long longValue = bd.longValue();
            
            // 更新data中的值为Long类型
            if (data != null && fieldName != null) {
                data.put(fieldName, longValue);
            }
            return null;
        } catch (Exception e) {
            return String.format("字段[%s]必须是整数类型，当前值：%s", fieldLabel, value);
        }
    }

    /**
     * 校验double类型
     * 统一转换为Double类型
     */
    private String validateDouble(Object value, String fieldName, String fieldLabel, Map<String, Object> data) {
        try {
            if (value instanceof Double) {
                return null; // 已经是Double类型
            }
            // 统一转换为String，然后通过BigDecimal解析并转换为Double
            String strValue = value.toString().trim();
            BigDecimal bd = new BigDecimal(strValue);
            double doubleValue = bd.doubleValue();
            
            // 更新data中的值为Double类型（保持类型一致性）
            if (data != null && fieldName != null) {
                data.put(fieldName, doubleValue);
            }
            return null;
        } catch (Exception e) {
            return String.format("字段[%s]必须是小数类型，当前值：%s", fieldLabel, value);
        }
    }

    /**
     * 校验datetime类型
     * 使用预创建的 SimpleDateFormat 列表进行校验
     * 校验通过后，将日期格式统一转换为 yyyy-MM-dd HH:mm:ss
     */
    private String validateDateTime(Object value, String fieldName, String fieldLabel,
                                    List<SimpleDateFormat> dateFormats, Map<String, Object> data) {
        if (CollUtil.isEmpty(dateFormats)) {
            // 如果没有配置格式，使用默认格式
            dateFormats = createDefaultDateFormats();
        }

        String valueStr = value.toString();
        boolean isValid = false;
        for (SimpleDateFormat sdf : dateFormats) {
            try {
                sdf.parse(valueStr);
                isValid = true;
                break; // 任一格式成功即通过
            } catch (ParseException e) {
                // 继续尝试下一个格式
            }
        }

        if (!isValid) {
            // 构建格式字符串列表用于错误信息
            List<String> formatStrings = dateFormats.stream()
                    .map(sdf -> sdf.toPattern())
                    .collect(java.util.stream.Collectors.toList());
            return String.format("字段[%s]必须是日期时间类型，目前格式不支持，当前值：%s", valueStr);
        }

        // 校验通过后，将日期格式统一转换为 yyyy-MM-dd HH:mm:ss
        // 使用传入的 dateFormats 来解析日期，然后转换为标准格式
        try {
            String normalizedDate = normalizeDateFormat(valueStr, dateFormats);
            if (normalizedDate != null && data != null) {
                data.put(fieldName, normalizedDate);
            }
        } catch (IllegalArgumentException e) {
            // 规范化失败，抛出异常
            return String.format("字段[%s]日期格式规范化失败：%s", fieldLabel, e.getMessage());
        }

        return null; // 校验通过
    }

    /**
     * 规范化日期格式为 yyyy-MM-dd HH:mm:ss
     * 使用预创建的 SimpleDateFormat 列表来解析日期，然后统一转换为标准格式
     * 如果所有配置的格式都无法解析，抛出异常
     * 
     * @param dateStr 日期字符串
     * @param dateFormats 预创建的 SimpleDateFormat 列表（从 storage_system_config 加载）
     * @return 规范化后的日期字符串（yyyy-MM-dd HH:mm:ss）
     * @throws IllegalArgumentException 如果所有配置的格式都无法解析
     */
    private String normalizeDateFormat(String dateStr, List<SimpleDateFormat> dateFormats) {
        if (dateStr == null || dateStr.trim().isEmpty()) {
            return null;
        }

        String trimmed = dateStr.trim();

        // 如果已经是完整格式，直接返回
        if (trimmed.length() == 19 && trimmed.matches("\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}:\\d{2}")) {
            return trimmed;
        }

        
        // 如果 dateFormats 为空，使用默认格式列表
        if (CollUtil.isEmpty(dateFormats)) {
            dateFormats = createDefaultDateFormats();
        }

        // 尝试使用配置的格式解析日期
        for (SimpleDateFormat sdf : dateFormats) {
            try {
                Date date = sdf.parse(trimmed);
                // 解析成功，直接格式化为标准格式
                return outputFormat.format(date);
            } catch (ParseException e) {
                // 继续尝试下一个格式
            }
        }

        // 如果所有配置的格式都无法解析，抛出异常
        List<String> formatStrings = dateFormats.stream()
                .map(sdf -> sdf.toPattern())
                .collect(java.util.stream.Collectors.toList());
        throw new IllegalArgumentException(
                String.format("无法解析日期字符串：%s，目前格式不支持", trimmed, String.join(", ", formatStrings)));
    }

    /**
     * 创建默认的日期格式列表（SimpleDateFormat 对象）
     */
    private List<SimpleDateFormat> createDefaultDateFormats() {
        List<String> formatStrings = List.of("yyyy-MM-dd HH:mm:ss", "yyyy-MM-dd HH:mm", "yyyy-MM-dd", "yyyy-MM",
                "yyyy/MM/dd HH:mm:ss", "yyyy/MM/dd HH:mm", "yyyy/MM/dd",
                "yyyy年MM月dd日 HH:mm:ss", "yyyy年MM月dd日 HH:mm", "yyyy年MM月dd日");
        
        return buildSimpleDateFormatList(formatStrings);
    }

    /**
     * 根据字符串列表构建 SimpleDateFormat 列表；空列表时返回默认格式
     * 对于包含英文月份（MMM、MMMM）的格式，自动设置 Locale.ENGLISH
     */
    public List<SimpleDateFormat> buildDateTimeFormats(List<String> formatStrings) {
        if (CollUtil.isEmpty(formatStrings)) {
            return createDefaultDateFormats();
        }
        return buildSimpleDateFormatList(formatStrings);
    }

    /**
     * 构建 SimpleDateFormat 列表
     * 对于包含英文月份（MMM、MMMM）的格式，自动设置 Locale.ENGLISH
     * 
     * @param formatStrings 日期格式字符串列表
     * @return SimpleDateFormat 列表
     */
    private List<SimpleDateFormat> buildSimpleDateFormatList(List<String> formatStrings) {
        return formatStrings.stream()
                .map(format -> {
                    SimpleDateFormat sdf;
                    // 检测格式是否包含英文月份（MMM 或 MMMM）
                    if (containsEnglishMonth(format)) {
                        // 包含英文月份，使用 Locale.ENGLISH
                        sdf = new SimpleDateFormat(format, Locale.ENGLISH);
                    } else {
                        // 不包含英文月份，使用默认 Locale（中文环境）
                        sdf = new SimpleDateFormat(format);
                    }
                    sdf.setLenient(false);
                    return sdf;
                })
                .collect(java.util.stream.Collectors.toList());
    }

    /**
     * 检测日期格式字符串是否包含英文月份
     * 支持的格式：MMM（3个字母缩写，如 Nov）、MMMM（完整月份名，如 November）
     * 
     * 检测规则：格式中包含至少3个连续的 M（MMM、MMMM、MMMMM等）
     * 这表示格式中包含英文月份（缩写或完整名称），需要设置 Locale.ENGLISH
     * 
     * @param format 日期格式字符串
     * @return 如果包含英文月份返回 true，否则返回 false
     */
    private boolean containsEnglishMonth(String format) {
        if (format == null || format.isEmpty()) {
            return false;
        }
        // 使用正则表达式检测是否包含至少3个连续的 M
        // 匹配模式：MMM+（3个或更多连续的M）
        // 这样可以匹配：MMM、MMMM、MMMMM 等所有英文月份格式
        // 示例格式：
        // - "dd-MMM-yyyy" → "03-Nov-2025" ✓
        // - "MMM dd, yyyy" → "Nov 03, 2025" ✓
        // - "MMMM dd, yyyy" → "November 03, 2025" ✓
        return format.matches(".*MMM+.*");
    }

    @SuppressWarnings("unchecked")
    private Map<String, String> extractFieldHeaderMap(Map<String, Object> data) {
        if (data == null) {
            return Collections.emptyMap();
        }
        Object headerMapObj = data.get(DataRowConstants.FIELD_HEADER_MAP_KEY);
        if (headerMapObj instanceof Map) {
            return (Map<String, String>) headerMapObj;
        }
        return Collections.emptyMap();
    }

    private String resolveFieldLabel(String dbField, StorageBillImportUserConfigItemSaveRequest item,
                                     Map<String, String> fieldHeaderMap) {
        if (StrUtil.isNotBlank(dbField)) {
            String headerName = fieldHeaderMap.get(dbField);
            if (StrUtil.isNotBlank(headerName)) {
                return headerName;
            }
        }
        if (item != null && CollUtil.isNotEmpty(item.getVendorHeaderList())) {
            for (String header : item.getVendorHeaderList()) {
                if (StrUtil.isNotBlank(header)) {
                    return header;
                }
            }
        }
        if (item != null && StrUtil.isNotBlank(item.getDisplayName())) {
            return item.getDisplayName();
        }
        return dbField;
    }

    /**
     * 判断是否应该跳过记录：当 dbField 是 unitPrice 或 amount 时，如果两个字段的值都为空或都为0，则跳过
     * 
     * @param mappedData 映射后的数据
     * @return true 表示应该跳过该记录，false 表示不应该跳过
     */
    public boolean shouldSkipRecordForEmptyPriceAndAmount(Map<String, Object> mappedData) {
        if (mappedData == null || mappedData.isEmpty()) {
            return false;
        }

        // 检查是否包含 unitPrice 或 amount 字段
        boolean hasUnitPrice = mappedData.containsKey("unitPrice");
        boolean hasAmount = mappedData.containsKey("amount");

        // 如果两个字段都不存在，不需要跳过
        if (!hasUnitPrice && !hasAmount) {
            return false;
        }

        // 提取两个字段的值
        Object unitPriceValue = mappedData.get("unitPrice");
        Object amountValue = mappedData.get("amount");

        // 判断两个值是否都为空或都为0
        boolean unitPriceIsEmptyOrZero = isEmptyOrZero(unitPriceValue);
        boolean amountIsEmptyOrZero = isEmptyOrZero(amountValue);

        // 如果两个字段都存在且都为空或都为0，则跳过
        if (unitPriceIsEmptyOrZero && amountIsEmptyOrZero) {
            return true;
        }

        return false;
    }

    /**
     * 判断值是否为空或为0
     * 支持多种数据类型：String、BigDecimal、Number、null等
     * 
     * @param value 待判断的值
     * @return true 表示值为空或为0，false 表示值不为空且不为0
     */
    public boolean isEmptyOrZero(Object value) {
        if (value == null) {
            return true;
        }

        // 处理字符串类型
        if (value instanceof String) {
            String strValue = ((String) value).trim();
            if (StrUtil.isBlank(strValue)) {
                return true;
            }
            // 尝试转换为数字判断是否为0
            try {
                BigDecimal decimal = new BigDecimal(strValue);
                return decimal.compareTo(BigDecimal.ZERO) == 0;
            } catch (NumberFormatException e) {
                // 如果不是数字，返回false（认为有值）
                return false;
            }
        }

        // 处理 BigDecimal 类型
        if (value instanceof BigDecimal) {
            return ((BigDecimal) value).compareTo(BigDecimal.ZERO) == 0;
        }

        // 处理 Number 类型（Integer、Long、Double等，BigDecimal已在上面处理）
        if (value instanceof Number) {
            // 转换为 double 判断是否为0
            double doubleValue = ((Number) value).doubleValue();
            return doubleValue == 0.0;
        }

        // 其他类型，如果为空字符串则返回true
        String strValue = String.valueOf(value).trim();
        if (StrUtil.isBlank(strValue) || "null".equalsIgnoreCase(strValue)) {
            return true;
        }

        // 尝试转换为数字判断是否为0
        try {
            BigDecimal decimal = new BigDecimal(strValue);
            return decimal.compareTo(BigDecimal.ZERO) == 0;
        } catch (NumberFormatException e) {
            // 如果不是数字，返回false（认为有值）
            return false;
        }
    }
}

