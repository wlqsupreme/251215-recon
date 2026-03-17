package org.bsq.tms.fee.modules.storage.processor;

import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.fee.modules.accrual.domain.dto.StorageBillImportUserConfigItemSaveRequest;
import org.bsq.tms.fee.modules.storage.domain.entity.StorageSystemConfig;
import org.bsq.tms.fee.modules.storage.mapper.StorageSystemConfigMapper;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.regex.Pattern;

/**
 * 字段拆分处理器：处理字段拆分和单位转换
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SplitFieldHandler {

//    private static final double INCH_TO_CM = 2.54;
    private final StorageSystemConfigMapper systemConfigMapper;
    
    // 【优化】缓存尺寸字段映射配置，避免重复查询数据库
    private volatile DimensionsSplitConfig cachedDimensionsSplitConfig = null;
    private final Object configLock = new Object();

    /**
     * 允许外部刷新尺寸拆分配置（例如在流程开始时统一加载）
     */
    public void refreshDimensionsSplitConfig(DimensionsSplitConfig config) {
        synchronized (configLock) {
            this.cachedDimensionsSplitConfig = config;
        }
    }

    /**
     * 处理字段拆分
     */
    public void processSplit(
            Object sourceValue,
            StorageBillImportUserConfigItemSaveRequest item,
            Map<String, Object> mappedData) {

        if (sourceValue == null || StrUtil.isBlank(item.getContent())) {
            return;
        }

        String valueStr = sourceValue.toString().trim();
        String delimiter = item.getContent();

        // 1. 拆分值
        String[] parts = valueStr.split(Pattern.quote(delimiter));
        if (parts.length < 3) {
            log.warn("拆分值格式不正确 | value={}, delimiter={}", valueStr, delimiter);
            return;
        }

        // 2. 加载尺寸字段映射配置
        DimensionsSplitConfig config = loadDimensionsSplitConfig();
        if (config == null) {
            log.warn("尺寸字段映射配置不存在");
            return;
        }

        // 3. 智能判断单位
        String sourceField = item.getDbField();
        boolean isCm = StrUtil.containsIgnoreCase(sourceField, "cm");
        boolean isInch = StrUtil.containsIgnoreCase(sourceField, "in") || 
                        StrUtil.containsIgnoreCase(sourceField, "inch");

        // 4. 填充字段值
        try {
            if (isCm) {
                // 使用 cm 字段
                fillCmFields(parts, config, mappedData, valueStr);
            } else if (isInch) {
                // 使用 inch 字段，并转换为 cm
                fillInchFields(parts, config, mappedData, valueStr);
            } else {
                // 无法判断单位，使用默认字段
                log.warn("无法判断单位，使用默认字段 | sourceField={}", sourceField);
                if (StrUtil.isNotBlank(config.getDimensionsCmText())) {
                    mappedData.put(config.getDimensionsCmText(), valueStr);
                } else if (StrUtil.isNotBlank(config.getDimensionsInchText())) {
                    mappedData.put(config.getDimensionsInchText(), valueStr);
                }
            }
        } catch (Exception e) {
            log.error("字段拆分处理失败 | value={}, error={}", valueStr, e.getMessage(), e);
        }
    }

    /**
     * 填充 cm 字段
     */
    private void fillCmFields(String[] parts, DimensionsSplitConfig config, 
                              Map<String, Object> mappedData, String originalValue) {
        double length = parseDouble(parts[0]);
        double width = parseDouble(parts[1]);
        double height = parseDouble(parts[2]);

        if (StrUtil.isNotBlank(config.getLengthCm())) {
            mappedData.put(config.getLengthCm(), length);
        }
        if (StrUtil.isNotBlank(config.getWidthCm())) {
            mappedData.put(config.getWidthCm(), width);
        }
        if (StrUtil.isNotBlank(config.getHeightCm())) {
            mappedData.put(config.getHeightCm(), height);
        }
        if (StrUtil.isNotBlank(config.getDimensionsCmText())) {
            mappedData.put(config.getDimensionsCmText(), originalValue);
        }
    }

    /**
     * 填充 inch 字段并转换为 cm
     */
    private void fillInchFields(String[] parts, DimensionsSplitConfig config, 
                                Map<String, Object> mappedData, String originalValue) {
        double lengthIn = parseDouble(parts[0]);
        double widthIn = parseDouble(parts[1]);
        double heightIn = parseDouble(parts[2]);

        // inch 字段
        if (StrUtil.isNotBlank(config.getLengthIn())) {
            mappedData.put(config.getLengthIn(), lengthIn);
        }
        if (StrUtil.isNotBlank(config.getWidthIn())) {
            mappedData.put(config.getWidthIn(), widthIn);
        }
        if (StrUtil.isNotBlank(config.getHeightIn())) {
            mappedData.put(config.getHeightIn(), heightIn);
        }
        if (StrUtil.isNotBlank(config.getDimensionsInchText())) {
            mappedData.put(config.getDimensionsInchText(), originalValue);
        }

//        // 转换为 cm
//        if (StrUtil.isNotBlank(config.getLengthCm())) {
//            mappedData.put(config.getLengthCm(), lengthIn * INCH_TO_CM);
//        }
//        if (StrUtil.isNotBlank(config.getWidthCm())) {
//            mappedData.put(config.getWidthCm(), widthIn * INCH_TO_CM);
//        }
//        if (StrUtil.isNotBlank(config.getHeightCm())) {
//            mappedData.put(config.getHeightCm(), heightIn * INCH_TO_CM);
//        }
    }

    /**
     * 加载尺寸字段映射配置（带缓存，避免重复查询数据库）
     * <p>
     * 优化：使用双重检查锁定模式，确保配置只加载一次
     * </p>
     */
    private DimensionsSplitConfig loadDimensionsSplitConfig() {
        // 双重检查锁定：先检查缓存，避免不必要的同步
        if (cachedDimensionsSplitConfig != null) {
            return cachedDimensionsSplitConfig;
        }
        
        synchronized (configLock) {
            // 再次检查缓存（防止并发情况下重复加载）
            if (cachedDimensionsSplitConfig != null) {
                return cachedDimensionsSplitConfig;
            }
            
            // 从数据库加载配置
            StorageSystemConfig config = systemConfigMapper.selectOne(
                    new LambdaQueryWrapper<StorageSystemConfig>()
                            .eq(StorageSystemConfig::getConfigKey, "dimensions_split_config")
                            .eq(StorageSystemConfig::getIsEnabled, 1)
                            .last("LIMIT 1"));

            if (config == null || config.getConfigValue() == null) {
                log.warn("尺寸字段映射配置不存在");
                return null;
            }

            try {
                cachedDimensionsSplitConfig = JSON.parseObject(config.getConfigValue().toString(), DimensionsSplitConfig.class);
                log.debug("尺寸字段映射配置加载成功并缓存");
                return cachedDimensionsSplitConfig;
            } catch (Exception e) {
                log.error("尺寸字段映射配置解析失败 | error={}", e.getMessage(), e);
                return null;
            }
        }
    }

    /**
     * 解析字符串为 double
     */
    private double parseDouble(String str) {
        if (StrUtil.isBlank(str)) {
            return 0.0;
        }
        try {
            return Double.parseDouble(str.trim());
        } catch (NumberFormatException e) {
            log.warn("无法解析为数字 | str={}", str);
            return 0.0;
        }
    }

    /**
     * 尺寸字段映射配置
     */
    @Data
    public static class DimensionsSplitConfig {
        private String lengthCm;
        private String widthCm;
        private String heightCm;
        private String lengthIn;
        private String widthIn;
        private String heightIn;
        private String dimensionsCmText;
        private String dimensionsInchText;
    }
}

