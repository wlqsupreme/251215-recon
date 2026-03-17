package org.bsq.tms.fee.modules.storage.processor;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.fee.common.enums.StorageBillImportEnums;
import org.bsq.tms.fee.common.enums.YesNoEnum;
import org.bsq.tms.fee.modules.accrual.domain.dto.StorageBillImportUserConfigItemSaveRequest;
import org.bsq.tms.fee.modules.storage.domain.entity.StorageBillImportUserConfig;
import org.bsq.tms.fee.modules.accrual.service.StorageBillImportConfigAppService;
import org.bsq.tms.fee.modules.storage.service.StorageBillImportUserConfigService;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * 配置加载器：从数据库加载用户配置并合并默认配置
 * - required、valueType 使用默认配置的值
 * - vendorHeaderList、mappingMode、content 等映射信息使用用户配置的值
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ConfigLoader {

    private final StorageBillImportUserConfigService userConfigService;
    private final StorageBillImportConfigAppService configAppService;
    private final UserConfigConverter userConfigConverter;

    private final Map<String, List<StorageBillImportUserConfigItemSaveRequest>> userConfigItemsMap = new ConcurrentHashMap<>();

    private static final int DEFAULT_HEADER_ROW_INDEX = 0;
    private static final int DEFAULT_DATA_START_ROW_INDEX = 1;
    private static final int DEFAULT_MAX_ROWS = 100000;
    private static final boolean DEFAULT_SKIP_EMPTY_ROWS = true;
    private static final boolean DEFAULT_HEADER_CHANGE_ALERT = true;

    /**
     * 加载用户配置并合并默认配置，缓存合并后的配置项
     *
     * @param configType 配置类型（BILL/RENT）
     * @param vendorCode 服务商编码
     * @return Sheet解析上下文Map
     */
    public Map<String, SheetParseContext> loadConfigsSmartly(String configType, String vendorCode) {
        log.info("开始智能加载配置 | configType={}, vendorCode={}", configType, vendorCode);

        userConfigItemsMap.clear();

        // 1. 加载默认配置（包含 required、valueType 等字段定义）
        StorageBillImportEnums.Type typeEnum = StorageBillImportEnums.Type.fromCode(configType.toUpperCase());
        List<StorageBillImportUserConfigItemSaveRequest> defaultConfigItems = configAppService.loadDefaultConfig(typeEnum);

        // 构建默认配置的索引（以 dbField 为键）
        Map<String, StorageBillImportUserConfigItemSaveRequest> defaultConfigMap = new HashMap<>();
        if (CollUtil.isNotEmpty(defaultConfigItems)) {
            for (StorageBillImportUserConfigItemSaveRequest item : defaultConfigItems) {
                if (StrUtil.isNotBlank(item.getDbField())) {
                    defaultConfigMap.put(item.getDbField(), item);
                }
            }
            log.info("默认配置加载完成 | configType={}, defaultItemCount={}", configType, defaultConfigItems.size());
        } else {
            log.warn("未找到默认配置 | configType={}", configType);
        }

        // 2. 加载用户配置（包含映射信息）
        List<StorageBillImportUserConfig> allUserConfigs = userConfigService.list(new LambdaQueryWrapper<StorageBillImportUserConfig>().eq(StorageBillImportUserConfig::getConfigType, configType).eq(StorageBillImportUserConfig::getVendorCode, vendorCode).eq(StorageBillImportUserConfig::getIsDeleted, YesNoEnum.NO.getCode()));

        if (CollUtil.isEmpty(allUserConfigs)) {
            log.warn("未找到用户配置 | configType={}, vendorCode={}", configType, vendorCode);
            return new LinkedHashMap<>();
        }

        Map<String, SheetParseContext> result = new LinkedHashMap<>();

        // 3. 处理每个Sheet的用户配置，并与默认配置合并
        for (StorageBillImportUserConfig config : allUserConfigs) {
            String sheetName = config.getSheetName();

            if (StrUtil.isBlank(sheetName)) {
                log.warn("用户配置Sheet名称为空，跳过 | configId={}", config.getId());
                continue;
            }

            try {
                List<StorageBillImportUserConfigItemSaveRequest> userConfigItems = JSON.parseArray(config.getConfigPayload().toString(), StorageBillImportUserConfigItemSaveRequest.class);

                if (CollUtil.isEmpty(userConfigItems)) {
                    log.warn("用户配置项为空 | configType={}, vendorCode={}, sheetName={}", configType, vendorCode, sheetName);
                    continue;
                }

                // 4. 合并默认配置和用户配置
                List<StorageBillImportUserConfigItemSaveRequest> mergedConfigItems = mergeConfigItems(defaultConfigMap, userConfigItems);

                // 5. 缓存合并后的配置项
                userConfigItemsMap.put(sheetName, mergedConfigItems);

                // 6. 转换为SheetParseContext
                SheetParseContext context = userConfigConverter.convertToSheetParseContext(mergedConfigItems, sheetName, null);

                if (context != null) {
                    result.put(sheetName, context);
                    log.debug("配置加载成功 | sheetName={}, mergedItemCount={}", sheetName, mergedConfigItems.size());
                } else {
                    log.warn("配置转换失败 | sheetName={}", sheetName);
                }
            } catch (Exception e) {
                log.error("用户配置解析失败 | configType={}, vendorCode={}, sheetName={}, error={}", configType, vendorCode, sheetName, e.getMessage(), e);
            }
        }

        // 7. 确保所有Sheet都有配置（如果用户配置解析失败，使用默认配置）
        List<String> allSheetNames = allUserConfigs.stream().map(StorageBillImportUserConfig::getSheetName).filter(StrUtil::isNotBlank).distinct().collect(Collectors.toList());

        for (String sheetName : allSheetNames) {
            if (!result.containsKey(sheetName)) {
                SheetParseContext defaultConfig = createDefaultSheetContext(sheetName);
                result.put(sheetName, defaultConfig);
                log.warn("用户配置解析失败，使用默认Sheet配置 | sheetName={}", sheetName);
            } else {
                log.info("使用合并后的配置 | sheetName={}", sheetName);
            }
        }

        log.info("智能配置加载完成 | configType={}, vendorCode={}, sheetCount={}, mergedConfigCount={}", configType, vendorCode, result.size(), userConfigItemsMap.size());

        return result;
    }

    /**
     * 合并默认配置和用户配置
     * @param defaultConfigMap 默认配置Map（key=dbField）
     * @param userConfigItems  用户配置项列表
     * @return 合并后的配置项列表
     */
    private List<StorageBillImportUserConfigItemSaveRequest> mergeConfigItems(Map<String, StorageBillImportUserConfigItemSaveRequest> defaultConfigMap, List<StorageBillImportUserConfigItemSaveRequest> userConfigItems) {

        for (StorageBillImportUserConfigItemSaveRequest userItem : userConfigItems) {
            String dbField = userItem.getDbField();
            if (StrUtil.isBlank(dbField)) {
                continue;
            }
            // 从默认配置获取 required 和 valueType（必须从默认配置获取）
            StorageBillImportUserConfigItemSaveRequest defaultItem = defaultConfigMap.getOrDefault(dbField, null);
            if (defaultItem != null) {
                // 使用默认配置的 required 和 valueType
                userItem.setRequired(defaultItem.getRequired());
                userItem.setValueType(defaultItem.getValueType());
                userItem.setSort(userItem.getSort());
            }
        }

        return userConfigItems;
    }

    private SheetParseContext createDefaultSheetContext(String sheetName) {
        return SheetParseContext.builder().sheetName(sheetName).headerRowIndex(DEFAULT_HEADER_ROW_INDEX).dataStartRowIndex(DEFAULT_DATA_START_ROW_INDEX).maxRows(DEFAULT_MAX_ROWS).skipEmptyRows(DEFAULT_SKIP_EMPTY_ROWS).headerChangeAlert(DEFAULT_HEADER_CHANGE_ALERT).build();
    }

    /**
     * 获取用户配置项（从缓存中获取，需先调用 loadConfigsSmartly）
     *
     * @param sheetName Sheet名称（例如："Sheet1_2024"）
     * @param contains 是否使用模糊匹配（包含匹配）
     *                 如果为 true，则查找所有配置的 sheetName，如果传入的 sheetName 包含配置的 sheetName，则匹配成功
     *                 例如：传入 "Sheet1_2024"，配置是 "Sheet1"，则匹配成功（因为 "Sheet1_2024".contains("Sheet1") = true）
     *                 如果为 false，则使用精确匹配（sheetName 必须完全等于配置的 sheetName）
     * @return 配置项列表（如果匹配到多个配置，会合并所有匹配的配置项）
     */
    public List<StorageBillImportUserConfigItemSaveRequest> getUserConfigItems(String sheetName, boolean contains) {
        if (StrUtil.isBlank(sheetName)) {
            return Collections.emptyList();
        }

        // 精确匹配
        if (!contains) {
            return userConfigItemsMap.getOrDefault(sheetName, Collections.emptyList());
        }

        // 模糊匹配：查找所有配置的 sheetName，如果传入的 sheetName 包含配置的 sheetName，则匹配成功
        // 例如：传入 "Sheet1_2024"，配置是 "Sheet1"，则匹配成功
        for (Map.Entry<String, List<StorageBillImportUserConfigItemSaveRequest>> entry : userConfigItemsMap.entrySet()) {
            String configSheetName = entry.getKey();
            if (StrUtil.isNotBlank(configSheetName) && sheetName.contains(configSheetName)) {
                List<StorageBillImportUserConfigItemSaveRequest> configItems = entry.getValue();
                return configItems;
            }
        }
        return Collections.emptyList();
    }

    public Map<String, Map<String, Object>> buildOptimizedConfigMap(Map<String, SheetParseContext> sheetContextMap) {
        Map<String, Map<String, Object>> optimizedConfigMap = new LinkedHashMap<>();

        for (Map.Entry<String, SheetParseContext> entry : sheetContextMap.entrySet()) {
            String sheetName = entry.getKey();
            SheetParseContext context = entry.getValue();

            // 获取用户配置项
            List<StorageBillImportUserConfigItemSaveRequest> userConfigItems = getUserConfigItems(sheetName, true);

            Map<String, Object> sheetConfig = new LinkedHashMap<>();
            Map<String, List<StorageBillImportUserConfigItemSaveRequest>> excelToMappingsMap = new LinkedHashMap<>();

            // 基于 userConfigItems 构建索引
            if (CollUtil.isNotEmpty(userConfigItems)) {
                for (StorageBillImportUserConfigItemSaveRequest item : userConfigItems) {
                    // 只处理 MAPPING 和 FIXED 模式的配置项（SPLIT 和 ROW_TO_COLUMN 在其他地方处理）
                    if (item.getMappingMode() != StorageBillImportEnums.MappingMode.MAPPING && item.getMappingMode() != StorageBillImportEnums.MappingMode.FIXED) {
                        continue;
                    }

                    List<String> vendorHeaders = item.getVendorHeaderList();
                    if (CollUtil.isEmpty(vendorHeaders)) {
                        continue;
                    }

                    // 将每个 vendorHeader 都加入索引（支持别名匹配）
                    for (String vendorHeader : vendorHeaders) {
                        if (StrUtil.isNotBlank(vendorHeader)) {
                            excelToMappingsMap.computeIfAbsent(vendorHeader, k -> new ArrayList<>()).add(item);
                        }
                    }
                }
            }

            sheetConfig.put("excelToMappingsMap", excelToMappingsMap);
            sheetConfig.put("originalContext", context);

            optimizedConfigMap.put(sheetName, sheetConfig);
        }

        return optimizedConfigMap;
    }
}

