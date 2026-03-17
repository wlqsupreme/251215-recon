package org.bsq.tms.fee.modules.storage.processor;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson.JSON;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.fee.modules.storage.domain.entity.StorageSystemConfig;
import org.bsq.tms.fee.modules.storage.mapper.StorageSystemConfigMapper;
import org.bsq.tms.fee.modules.storage.processor.SplitFieldHandler.DimensionsSplitConfig;
import org.springframework.stereotype.Component;

import java.text.SimpleDateFormat;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 统一加载 storage_system_config 中和导入流程相关的配置项
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class StorageImportSystemConfigProvider {

    private static final String CONFIG_KEY_DATETIME_FORMATS = "datetime_formats";
    private static final String CONFIG_KEY_DIMENSIONS_SPLIT = "dimensions_split_config";
    private static final String CONFIG_KEY_MISSING_HEADER_SKIP_DB_FIELDS = "missing_header_skip_db_fields";
    private static final String CONFIG_KEY_OVERSEAS_SKU_PREFIX_REMOVAL = "overseas_sku_prefix_removal_config";

    private final StorageSystemConfigMapper storageSystemConfigMapper;
    private final DataValidator dataValidator;

    public SystemConfigSnapshot loadSnapshot() {
        try {
            List<String> keys = List.of(
                    CONFIG_KEY_DATETIME_FORMATS,
                    CONFIG_KEY_DIMENSIONS_SPLIT,
                    CONFIG_KEY_MISSING_HEADER_SKIP_DB_FIELDS,
                    CONFIG_KEY_OVERSEAS_SKU_PREFIX_REMOVAL);

            List<StorageSystemConfig> configs = storageSystemConfigMapper.selectList(
                    new LambdaQueryWrapper<StorageSystemConfig>()
                            .in(StorageSystemConfig::getConfigKey, keys)
                            .eq(StorageSystemConfig::getIsEnabled, 1));

            Map<String, StorageSystemConfig> configMap = configs.stream()
                    .collect(Collectors.toMap(StorageSystemConfig::getConfigKey, c -> c, (a, b) -> a, LinkedHashMap::new));

            List<SimpleDateFormat> dateFormats = dataValidator.buildDateTimeFormats(
                    parseStringList(configMap.get(CONFIG_KEY_DATETIME_FORMATS)));
            DimensionsSplitConfig dimensionsSplitConfig = parseDimensionsSplitConfig(configMap.get(CONFIG_KEY_DIMENSIONS_SPLIT));
            Set<String> missingHeaderSkipDbFields = parseLowercaseFieldSet(configMap.get(CONFIG_KEY_MISSING_HEADER_SKIP_DB_FIELDS));
            List<VendorSkuPrefixConfig> vendorSkuPrefixConfigs = parseVendorSkuPrefixConfigs(configMap.get(CONFIG_KEY_OVERSEAS_SKU_PREFIX_REMOVAL));

            return new SystemConfigSnapshot(dateFormats, dimensionsSplitConfig, missingHeaderSkipDbFields, vendorSkuPrefixConfigs);
        } catch (Exception e) {
            log.warn("[ETL] 系统配置加载失败，使用默认值 | error={}", e.getMessage());
            return new SystemConfigSnapshot(
                    dataValidator.buildDateTimeFormats(Collections.emptyList()),
                    null,
                    Collections.emptySet(),
                    Collections.emptyList());
        }
    }

    private List<String> parseStringList(StorageSystemConfig config) {
        if (config == null || config.getConfigValue() == null) {
            return Collections.emptyList();
        }
        Object value = config.getConfigValue();
        try {
            if (value instanceof List) {
                @SuppressWarnings("unchecked")
                List<Object> rawList = (List<Object>) value;
                return rawList.stream()
                        .filter(Objects::nonNull)
                        .map(Object::toString)
                        .collect(Collectors.toList());
            }
            return JSON.parseArray(value.toString(), String.class);
        } catch (Exception e) {
            log.warn("[ETL] 配置解析失败 | key={}, error={}", config.getConfigKey(), e.getMessage());
            return Collections.emptyList();
        }
    }

    private DimensionsSplitConfig parseDimensionsSplitConfig(StorageSystemConfig config) {
        if (config == null || config.getConfigValue() == null) {
            return null;
        }
        try {
            return JSON.parseObject(config.getConfigValue().toString(), DimensionsSplitConfig.class);
        } catch (Exception e) {
            log.warn("[ETL] 尺寸拆分配置解析失败 | error={}", e.getMessage());
            return null;
        }
    }

    private Set<String> parseLowercaseFieldSet(StorageSystemConfig config) {
        List<String> fields = parseStringList(config);
        if (CollUtil.isEmpty(fields)) {
            return Collections.emptySet();
        }
        return fields.stream()
                .filter(StrUtil::isNotBlank)
                .map(field -> field.trim().toLowerCase(Locale.ROOT))
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    /**
     * 解析海外仓SKU前缀去除配置
     * 配置格式: [{"vendorCode":"PJOMS","substringList":["BESTQI-","PMUK-","PM-"]}]
     */
    private List<VendorSkuPrefixConfig> parseVendorSkuPrefixConfigs(StorageSystemConfig config) {
        if (config == null || config.getConfigValue() == null) {
            return Collections.emptyList();
        }
        try {
            String jsonStr = config.getConfigValue().toString();
            if (StrUtil.isBlank(jsonStr)) {
                return Collections.emptyList();
            }
            List<VendorSkuPrefixConfig> configs = JSON.parseArray(jsonStr, VendorSkuPrefixConfig.class);
            if (configs == null || configs.isEmpty()) {
                log.warn("[ETL] 海外仓SKU前缀去除配置解析结果为空 | jsonStr={}", jsonStr);
                return Collections.emptyList();
            }
            return configs;
        } catch (Exception e) {
            log.warn("[ETL] 海外仓SKU前缀去除配置解析失败 | jsonStr={}, error={}", 
                    config.getConfigValue(), e.getMessage(), e);
            return Collections.emptyList();
        }
    }

    @Getter
    public static class SystemConfigSnapshot {
        private final List<SimpleDateFormat> dateFormats;
        private final DimensionsSplitConfig dimensionsSplitConfig;
        private final Set<String> missingHeaderSkipDbFields;
        private final List<VendorSkuPrefixConfig> vendorSkuPrefixConfigs;

        public SystemConfigSnapshot(List<SimpleDateFormat> dateFormats,
                                    DimensionsSplitConfig dimensionsSplitConfig,
                                    Set<String> missingHeaderSkipDbFields,
                                    List<VendorSkuPrefixConfig> vendorSkuPrefixConfigs) {
            this.dateFormats = dateFormats != null ? dateFormats : Collections.emptyList();
            this.dimensionsSplitConfig = dimensionsSplitConfig;
            this.missingHeaderSkipDbFields = missingHeaderSkipDbFields != null ? missingHeaderSkipDbFields : Collections.emptySet();
            this.vendorSkuPrefixConfigs = vendorSkuPrefixConfigs != null ? vendorSkuPrefixConfigs : Collections.emptyList();
        }
    }

    /**
     * 服务商SKU前缀去除配置
     */
    @Getter
    @Setter
    public static class VendorSkuPrefixConfig {
        /**
         * 服务商编码
         */
        private String vendorCode;

        /**
         * 需要去除的前缀列表
         */
        private List<String> substringList;
    }
}

