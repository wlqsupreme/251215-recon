package org.bsq.tms.fee.modules.storage.processor;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.fee.common.enums.StorageBillImportEnums;
import org.bsq.tms.fee.modules.storage.domain.entity.StorageBillImportRecord;
import org.bsq.tms.fee.modules.storage.domain.entity.StorageBillRentWideStaging;
import org.bsq.tms.fee.modules.storage.domain.entity.StorageBillWideStaging;
import org.bsq.tms.fee.modules.storage.processor.StorageImportSystemConfigProvider.SystemConfigSnapshot;
import org.bsq.tms.fee.modules.storage.processor.StorageImportSystemConfigProvider.VendorSkuPrefixConfig;
import org.springframework.stereotype.Component;

import java.beans.PropertyDescriptor;
import java.math.BigDecimal;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Map;

/**
 * 实体工厂：创建中间表实体并填充字段
 * <p>
 * 职责：
 * 1. 根据导入类型创建对应的中间表实体（StorageBillWideStaging 或 StorageBillRentWideStaging）
 * 2. 将映射后的数据填充到实体字段
 * 3. 填充公共字段（recordId、vendorName、processStatus等）
 */
@Slf4j
@Component
public class EntityFactory {

    /**
     * 创建业务实体并填充字段
     * <p>
     * 入参：
     * - data: 映射后的数据，Key=实体字段名(String), Value=字段值(Object)
     * - record: 导入记录（StorageBillImportRecord）
     * - excelRowNumber: Excel行号(Integer)
     * - systemConfigSnapshot: 系统配置快照（包含overseasSku前缀去除配置等）
     * <p>
     * 出参：Object - 中间表实体（StorageBillWideStaging 或 StorageBillRentWideStaging）
     * <p>
     * 创建流程：
     * 1. 根据importType创建对应中间表实体
     * 2. 字段值转换：trim()去除首尾空格
     * 3. 填充业务字段：使用BeanUtils.copyProperties直接复制
     * 4. 填充公共字段：recordId、vendorName、processStatus、创建时间等
     * 5. 处理overseasSku前缀去除
     */
    public Object createEntity(Map<String, Object> data, StorageBillImportRecord record, Integer excelRowNumber, SystemConfigSnapshot systemConfigSnapshot) {
        if (data == null || data.isEmpty()) {
            return null;
        }

        try {
            // 【步骤1】根据导入类型创建对应中间表实体
            StorageBillImportEnums.Type importType = StorageBillImportEnums.Type.fromCode(record.getImportType());
            Object entity = createByType(importType);
            if (entity == null) {
                log.warn("无法创建实体 | importType={}", record.getImportType());
                return null;
            }

            // 【步骤2】字段值转换：trim()去除首尾空格，过滤空key
            Map<String, Object> cleanedData = cleanData(data);

            // 【步骤3】填充业务字段：使用BeanUtils直接复制（跳过内部字段）
            List<SimpleDateFormat> dateFormats = systemConfigSnapshot != null ? systemConfigSnapshot.getDateFormats() : null;
            copyBusinessFields(entity, cleanedData, dateFormats);

            // 【步骤4】填充公共字段：recordId、vendorName、processStatus等
            fillCommonFields(entity, record, excelRowNumber,
                    (String) data.get(DataRowConstants.SHEET_NAME_KEY));

            // 【步骤5】处理overseasSku前缀去除
            processOverseasSkuPrefix(entity, record.getVendorCode(), systemConfigSnapshot);

            return entity;

        } catch (Exception e) {
            log.error("创建实体失败 | importId={}, error={}", record.getId(), e.getMessage(), e);
            return null;
        }
    }

    /**
     * 【步骤1】根据导入类型创建对应中间表实体
     */
    private Object createByType(StorageBillImportEnums.Type importType) {
        if (importType == null) {
            return null;
        }
        if (StorageBillImportEnums.Type.BILL == importType) {
            return new StorageBillWideStaging();
        }
        if (StorageBillImportEnums.Type.RENT == importType) {
            return new StorageBillRentWideStaging();
        }
        return null;
    }

    /**
     * 【步骤2】字段值转换：trim()去除首尾空格，过滤空key和内部字段
     */
    private Map<String, Object> cleanData(Map<String, Object> data) {
        Map<String, Object> cleaned = new java.util.HashMap<>();
        for (Map.Entry<String, Object> entry : data.entrySet()) {
            String key = entry.getKey();
            // 跳过空key和内部字段（以__开头）
            if (key == null || key.isEmpty() || key.startsWith("__")) {
                continue;
            }

            Object value = entry.getValue();
            if (value == null) {
                cleaned.put(key, null);
            } else if (value instanceof String) {
                cleaned.put(key, ((String) value).trim());
            } else {
                // 非String类型转换为String并trim
                cleaned.put(key, String.valueOf(value).trim());
            }
        }
        return cleaned;
    }

    /**
     * 【步骤3】填充业务字段：使用BeanWrapper设置属性，支持类型转换
     */
    private void copyBusinessFields(Object entity, Map<String, Object> data, List<SimpleDateFormat> dateFormats) {
        try {
            // 使用Spring的BeanWrapper来设置属性
            org.springframework.beans.BeanWrapper wrapper =
                    new org.springframework.beans.BeanWrapperImpl(entity);
            for (Map.Entry<String, Object> entry : data.entrySet()) {
                try {
                    String fieldName = entry.getKey();
                    Object value = entry.getValue();

                    // 获取目标字段的类型
                    PropertyDescriptor pd =
                            wrapper.getPropertyDescriptor(fieldName);
                    if (pd == null || pd.getWriteMethod() == null) {
                        // 字段不存在或不可写，跳过
                        continue;
                    }

                    Class<?> targetType = pd.getPropertyType();
                    Object convertedValue = convertValue(value, targetType, dateFormats);

                    wrapper.setPropertyValue(fieldName, convertedValue);
                } catch (Exception e) {
                    // 忽略无法设置的字段（可能是类型不匹配或字段不存在）
                    log.debug("跳过字段设置 | field={}, value={}, error={}",
                            entry.getKey(), entry.getValue(), e.getMessage());
                }
            }
        } catch (Exception e) {
            log.warn("复制业务字段失败 | error={}", e.getMessage());
        }
    }

    /**
     * 类型转换：将值转换为目标类型
     * 支持：String -> Date, Long, BigDecimal
     * 转换失败时抛出异常
     */
    private Object convertValue(Object value, Class<?> targetType, List<SimpleDateFormat> dateFormats) {
        if (value == null) {
            return null;
        }

        // 如果已经是目标类型，直接返回
        if (targetType.isAssignableFrom(value.getClass())) {
            return value;
        }

        // 统一转换为String，然后通过BigDecimal解析
        String strValue = value.toString().trim();
        if (strValue.isEmpty()) {
            return null;
        }

        try {
            // 转换为Date类型
            if (targetType == Date.class) {
                return parseDate(strValue, dateFormats);
            }

            // 转换为Long类型（支持包含小数的字符串，自动取整）
            if (targetType == Long.class || targetType == long.class) {
                BigDecimal bd = new BigDecimal(strValue);
                return bd.longValue();
            }

            // 转换为Integer类型（支持包含小数的字符串，自动取整）
            if (targetType == Integer.class || targetType == int.class) {
                BigDecimal bd = new BigDecimal(strValue);
                return bd.intValue();
            }

            // 转换为Double类型（统一通过BigDecimal解析）
            if (targetType == Double.class || targetType == double.class) {
                BigDecimal bd = new BigDecimal(strValue);
                return bd.doubleValue();
            }

            // 转换为BigDecimal类型
            if (targetType == BigDecimal.class) {
                return new BigDecimal(strValue);
            }
        } catch (Exception e) {
            // 类型转换失败时抛出异常
            throw new IllegalArgumentException(
                    String.format("字段类型转换失败 | value=%s, targetType=%s, error=%s",
                            strValue, targetType.getName(), e.getMessage()), e);
        }

        return value;
    }

    /**
     * 解析日期字符串为Date对象
     * 优先使用配置的日期格式列表进行解析
     * 如果配置的格式都无法解析，尝试处理不完整的标准格式（yyyy-MM-dd HH:mm:ss）
     */
    private Date parseDate(String dateStr, List<SimpleDateFormat> dateFormats) throws ParseException {
        if (dateStr == null || dateStr.trim().isEmpty()) {
            return null;
        }

        String trimmed = dateStr.trim();

        // 如果提供了配置的日期格式列表，优先使用配置的格式进行解析
        if (dateFormats != null && !dateFormats.isEmpty()) {
            for (SimpleDateFormat sdf : dateFormats) {
                try {
                    return sdf.parse(trimmed);
                } catch (ParseException e) {
                    // 继续尝试下一个格式
                }
            }
        }

        // 如果配置的格式都无法解析，尝试使用标准格式（向后兼容）
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        sdf.setLenient(false);

        try {
            // 尝试直接解析完整格式
            return sdf.parse(trimmed);
        } catch (ParseException e) {
            // 如果解析失败，尝试处理不完整的格式
            String normalizedDate = normalizeDateFormat(trimmed);
            if (normalizedDate != null) {
                try {
                    return sdf.parse(normalizedDate);
                } catch (ParseException e2) {
                    throw new ParseException(
                            String.format("日期格式解析失败，无法匹配任何配置的格式，实际值：%s", trimmed),
                            e2.getErrorOffset());
                }
            }
            throw new ParseException(
                    String.format("日期格式解析失败，无法匹配任何配置的格式，实际值：%s", trimmed),
                    e.getErrorOffset());
        }
    }

    /**
     * 规范化日期格式
     * 将不完整的日期格式补全为 yyyy-MM-dd HH:mm:ss
     * 例如：
     * - "2024-01-01" -> "2024-01-01 00:00:00"
     * - "2024-01-01 12:30" -> "2024-01-01 12:30:00"
     */
    private String normalizeDateFormat(String dateStr) {
        if (dateStr == null || dateStr.trim().isEmpty()) {
            return null;
        }

        String trimmed = dateStr.trim();

        // 如果已经是完整格式，直接返回
        if (trimmed.length() == 19 && trimmed.matches("\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}:\\d{2}")) {
            return trimmed;
        }

        // 处理只有日期的情况：yyyy-MM-dd -> yyyy-MM-dd 00:00:00
        if (trimmed.matches("\\d{4}-\\d{2}-\\d{2}")) {
            return trimmed + " 00:00:00";
        }

        // 处理日期+时间（无秒）的情况：yyyy-MM-dd HH:mm -> yyyy-MM-dd HH:mm:00
        if (trimmed.matches("\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}")) {
            return trimmed + ":00";
        }

        // 无法规范化，返回null
        return null;
    }

    /**
     * 【步骤4】填充公共字段：recordId、vendorName、processStatus等
     */
    private void fillCommonFields(Object entity, StorageBillImportRecord record,
                                  Integer excelRowNumber, String sheetName) {
        if (entity == null || record == null) {
            return;
        }

        Date now = new Date();

        // 获取服务商名称
        String vendorName = record.getVendorName();
        String invoiceNo = record.getInvoiceNo();
        String countryCode = record.getCountryCode();
        // 将 Date 转换为 YYYY-MM 格式的字符串
        String monty = formatYearMonthToString(record.getImportYearMonth());

        if (entity instanceof StorageBillWideStaging) {
            StorageBillWideStaging staging = (StorageBillWideStaging) entity;
            staging.setRecordId(record.getId());
            staging.setImportYearMonth(record.getImportYearMonth());
            staging.setVendorName(vendorName);
            staging.setVendorCode(record.getVendorCode());
            staging.setInvoiceNo(invoiceNo);
            staging.setCountryCode(countryCode);
            staging.setMonth(monty);
            staging.setProcessStatus(StorageBillImportLoadService.ProcessStatus.DRAFT.name());
            staging.setCreatedTime(now);
            staging.setUpdatedTime(now);
            staging.setExcelRowNumber(excelRowNumber);
            staging.setSheetName(sheetName);
        } else if (entity instanceof StorageBillRentWideStaging) {
            StorageBillRentWideStaging staging = (StorageBillRentWideStaging) entity;
            staging.setRecordId(record.getId());
            staging.setVendorName(vendorName);
            staging.setVendorCode(record.getVendorCode());
            staging.setInvoiceNo(invoiceNo);
            staging.setCountryCode(countryCode);
            staging.setMonth(monty);
            staging.setProcessStatus(StorageBillImportLoadService.ProcessStatus.DRAFT.name());
            staging.setCreatedTime(now);
            staging.setUpdatedTime(now);
            staging.setExcelRowNumber(excelRowNumber);
            staging.setSheetName(sheetName);
        }
    }

    /**
     * 将 Date 转换为 YYYY-MM 格式的字符串
     */
    private String formatYearMonthToString(Date date) {
        if (date == null) {
            return null;
        }
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM");
        return sdf.format(date);
    }

    /**
     * 【步骤5】处理overseasSku前缀去除
     * 根据vendorCode匹配配置，如果overseasSku以配置的前缀开头，则去除该前缀
     */
    private void processOverseasSkuPrefix(Object entity, String vendorCode, SystemConfigSnapshot systemConfigSnapshot) {
        if (entity == null || StrUtil.isBlank(vendorCode) || systemConfigSnapshot == null) {
            return;
        }

        try {
            // 使用传入的配置快照
            List<VendorSkuPrefixConfig> configs = systemConfigSnapshot.getVendorSkuPrefixConfigs();
            
            if (CollUtil.isEmpty(configs)) {
                return;
            }

            // 查找匹配的vendorCode配置
            VendorSkuPrefixConfig matchedConfig = configs.stream()
                    .filter(config -> vendorCode.equals(config.getVendorCode()))
                    .findFirst()
                    .orElse(null);

            if (matchedConfig == null || CollUtil.isEmpty(matchedConfig.getSubstringList())) {
                return;
            }

            // 获取overseasSku字段值
            String overseasSku = null;
            if (entity instanceof StorageBillWideStaging) {
                overseasSku = ((StorageBillWideStaging) entity).getOverseasSku();
            } else if (entity instanceof StorageBillRentWideStaging) {
                overseasSku = ((StorageBillRentWideStaging) entity).getOverseasSku();
            }

            if (StrUtil.isBlank(overseasSku)) {
                return;
            }

            // 按配置顺序检查前缀，匹配到第一个就去除
            String processedSku = removePrefix(overseasSku, matchedConfig.getSubstringList());
            
            if (!overseasSku.equals(processedSku)) {
                // 设置处理后的值
                if (entity instanceof StorageBillWideStaging) {
                    ((StorageBillWideStaging) entity).setOverseasSku(processedSku);
                } else if (entity instanceof StorageBillRentWideStaging) {
                    ((StorageBillRentWideStaging) entity).setOverseasSku(processedSku);
                }
                log.debug("overseasSku前缀去除 | vendorCode={}, original={}, processed={}", 
                        vendorCode, overseasSku, processedSku);
            }

        } catch (Exception e) {
            log.warn("处理overseasSku前缀失败 | vendorCode={}, error={}", vendorCode, e.getMessage());
            // 不抛出异常，避免影响主流程
        }
    }

    /**
     * 去除SKU前缀
     * 如果SKU以配置中的某个前缀开头，则去除该前缀
     * 按配置顺序匹配，匹配到第一个就返回
     */
    private String removePrefix(String sku, List<String> prefixList) {
        if (StrUtil.isBlank(sku) || CollUtil.isEmpty(prefixList)) {
            return sku;
        }

        for (String prefix : prefixList) {
            if (StrUtil.isNotBlank(prefix) && sku.startsWith(prefix)) {
                return sku.substring(prefix.length());
            }
        }

        return sku;
    }

}
