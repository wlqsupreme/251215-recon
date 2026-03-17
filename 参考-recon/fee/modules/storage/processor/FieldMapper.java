package org.bsq.tms.fee.modules.storage.processor;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.fee.common.enums.StorageBillImportEnums;
import org.bsq.tms.fee.modules.accrual.domain.dto.StorageBillImportUserConfigItemSaveRequest;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Component
public class FieldMapper {

    /**
     * 字段映射器：将Excel列名映射为实体字段名
     * 
     * 入参：rawRow-原始行数据(Excel列名->值), optimizedConfig-优化配置（预构建的映射索引）
     * 出参：Map<String,Object> - 映射后数据(实体字段名->值)
     * 
     * 映射规则：
     * 1. 支持一对多映射：一个Excel列可映射到多个字段（通过多个配置项实现）
     * 2. 默认值填充：当Excel单元格为空且配置了FIXED模式时使用固定值
     * 3. 必填字段：当字段未映射但required=true且有FIXED模式时填充固定值
     * 4. 透传字段：无映射配置的字段直接透传（如Pivot生成的字段）
     * 
     * 注意：字段拆分（SPLIT模式）在 SplitFieldHandler 中处理，不在此处处理
     */
    public Map<String, Object> mapFieldsWithOptimizedConfig(
            Map<String, Object> rawRow, Map<String, Object> optimizedConfig) {

        if (rawRow == null || rawRow.isEmpty() || optimizedConfig == null) {
            return new HashMap<>();
        }

        @SuppressWarnings("unchecked")
        Map<String, List<StorageBillImportUserConfigItemSaveRequest>> excelToMappingsMap = 
                (Map<String, List<StorageBillImportUserConfigItemSaveRequest>>) optimizedConfig.get("excelToMappingsMap");

        if (excelToMappingsMap == null || excelToMappingsMap.isEmpty()) {
            return new HashMap<>();
        }

        Map<String, Object> mappedData = new HashMap<>();
        Map<String, String> fieldHeaderMap = new HashMap<>();

        for (Map.Entry<String, Object> entry : rawRow.entrySet()) {
            String excelColumnName = entry.getKey();
            Object value = entry.getValue();

            List<StorageBillImportUserConfigItemSaveRequest> mappings = excelToMappingsMap.get(excelColumnName);
            
            if (mappings == null || mappings.isEmpty()) {
                mappedData.put(excelColumnName, value);
                continue;
            }

            for (StorageBillImportUserConfigItemSaveRequest item : mappings) {
                // 只处理 MAPPING 模式的配置项（FIXED 模式会在后面统一处理）
                if (item.getMappingMode() != StorageBillImportEnums.MappingMode.MAPPING) {
                    continue;
                }

                String dbField = item.getDbField();
                if (StrUtil.isBlank(dbField)) {
                    continue;
                }

                // 普通字段映射
                mappedData.put(dbField, value);
                fieldHeaderMap.put(dbField, excelColumnName);
            }
        }

        // 处理 FIXED 模式：填充固定值（如果字段未映射或值为空）
        for (List<StorageBillImportUserConfigItemSaveRequest> mappings : excelToMappingsMap.values()) {
            for (StorageBillImportUserConfigItemSaveRequest item : mappings) {
                if (item.getMappingMode() == StorageBillImportEnums.MappingMode.FIXED) {
                    String dbField = item.getDbField();
                    if (StrUtil.isBlank(dbField)) {
                        continue;
                    }

                    // 如果字段未映射或值为空，使用 FIXED 模式的固定值
                    if (!mappedData.containsKey(dbField) || mappedData.get(dbField) == null) {
                        List<String> vendorHeaders = item.getVendorHeaderList();
                        if (CollUtil.isNotEmpty(vendorHeaders)) {
                            mappedData.put(dbField, vendorHeaders.get(0));
                        }
                    }
                } else if (item.getMappingMode() == StorageBillImportEnums.MappingMode.MAPPING) {
                    // 处理必填字段的默认值（如果有配置 content 作为默认值）
                    String dbField = item.getDbField();
                    if (Boolean.TRUE.equals(item.getRequired()) && 
                        StrUtil.isNotBlank(dbField) &&
                        !mappedData.containsKey(dbField) &&
                        StrUtil.isNotBlank(item.getContent())) {
                        mappedData.put(dbField, item.getContent());
                    }
                }
            }
        }

        if (!fieldHeaderMap.isEmpty()) {
            mappedData.put(DataRowConstants.FIELD_HEADER_MAP_KEY, fieldHeaderMap);
        }

        return mappedData;
    }
}

