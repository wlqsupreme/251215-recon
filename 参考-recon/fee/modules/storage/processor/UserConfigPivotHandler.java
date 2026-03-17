package org.bsq.tms.fee.modules.storage.processor;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.fee.common.enums.StorageBillImportEnums;
import org.bsq.tms.fee.modules.accrual.domain.dto.StorageBillImportUserConfigItemSaveRequest;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 用户配置列转行处理器：处理用户配置的复杂列转行逻辑（多组列转行、笛卡尔积）
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class UserConfigPivotHandler {

    /**
     * 处理用户配置的列转行（支持多组列转行、笛卡尔积）
     */
    public List<Map<String, Object>> pivotUserConfig(
            Map<String, Object> rawRow,
            List<StorageBillImportUserConfigItemSaveRequest> userConfigItems) {

        if (rawRow == null || rawRow.isEmpty() || CollUtil.isEmpty(userConfigItems)) {
            return Collections.singletonList(rawRow);
        }

        // 1. 筛选出 ROW_TO_COLUMN 类型的配置项
        List<StorageBillImportUserConfigItemSaveRequest> pivotItems = userConfigItems.stream()
                .filter(item -> item.getMappingMode() == StorageBillImportEnums.MappingMode.ROW_TO_COLUMN)
                .filter(item -> CollUtil.isNotEmpty(item.getVendorHeaderList()))
                .collect(Collectors.toList());

        if (CollUtil.isEmpty(pivotItems)) {
            return Collections.singletonList(rawRow);
        }

        // 2. 根据 content 值（excel_cost_rules）分组
        Map<String, List<StorageBillImportUserConfigItemSaveRequest>> groupedItems = pivotItems.stream()
                .collect(Collectors.groupingBy(
                        item -> StrUtil.isNotBlank(item.getContent()) ? item.getContent() : "default"));

        // 3. 分离 sku_cost_split 组和其他组
        List<StorageBillImportUserConfigItemSaveRequest> skuGroup = 
                groupedItems.getOrDefault(StorageBillImportEnums.ExcelCostRule.SKU_COST_SPLIT.getCode(), 
                        Collections.emptyList());
        List<StorageBillImportUserConfigItemSaveRequest> otherGroups = new ArrayList<>();
        
        for (Map.Entry<String, List<StorageBillImportUserConfigItemSaveRequest>> entry : groupedItems.entrySet()) {
            if (!StorageBillImportEnums.ExcelCostRule.SKU_COST_SPLIT.getCode().equals(entry.getKey())) {
                otherGroups.addAll(entry.getValue());
            }
        }

        // 4. 构建列转行组
        List<List<ColumnGroup>> allGroups = new ArrayList<>();
        
        if (CollUtil.isNotEmpty(otherGroups)) {
            List<ColumnGroup> otherGroup = buildColumnGroup(otherGroups, rawRow);
            if (CollUtil.isNotEmpty(otherGroup)) {
                allGroups.add(otherGroup);
            }
        }
        
        if (CollUtil.isNotEmpty(skuGroup)) {
            List<ColumnGroup> skuGroupList = buildColumnGroup(skuGroup, rawRow);
            if (CollUtil.isNotEmpty(skuGroupList)) {
                allGroups.add(skuGroupList);
            }
        }

        if (CollUtil.isEmpty(allGroups)) {
            return Collections.singletonList(rawRow);
        }

        // 5. 计算笛卡尔积
        List<Map<String, Object>> result = calculateCartesianProduct(rawRow, allGroups);
        
        log.debug("用户配置列转行完成 | input=1, output={}, groups={}", 
                result.size(), allGroups.size());
        
        return result;
    }

    /**
     * 构建列转行组
     */
    private List<ColumnGroup> buildColumnGroup(
            List<StorageBillImportUserConfigItemSaveRequest> items,
            Map<String, Object> rawRow) {

        List<ColumnGroup> groups = new ArrayList<>();

        for (StorageBillImportUserConfigItemSaveRequest item : items) {
            List<String> vendorHeaders = item.getVendorHeaderList();
            if (CollUtil.isEmpty(vendorHeaders)) {
                continue;
            }

            StorageBillImportEnums.ExcelCostRule costRule = 
                    StorageBillImportEnums.ExcelCostRule.fromCode(item.getContent());
            
            ColumnGroup group = new ColumnGroup();
            group.setDbField(item.getDbField());
            group.setCostRule(costRule);

            // 根据 costRule 决定读取方式
            List<ColumnValue> columnValues = new ArrayList<>();
            for (String header : vendorHeaders) {
                ColumnValue value = new ColumnValue();
                value.setHeaderName(header);

                if (costRule == StorageBillImportEnums.ExcelCostRule.COST_UNPIVOT) {
                    // cost_unpivot：直接读取表头值
                    value.setValue(header);
                } else {
                    // amount_unpivot 或 sku_cost_split：读取cell值
                    value.setValue(rawRow.get(header));
                }

                columnValues.add(value);
            }

            group.setColumnValues(columnValues);
            groups.add(group);
        }

        return groups;
    }

    /**
     * 计算笛卡尔积
     * 例如：第一组有3个字段，每个字段有3个值，则第一组有3个组合
     *      第二组有2个字段，每个字段有5个值，则第二组有5个组合
     *      最终1行转换为3*5=15行
     */
    private List<Map<String, Object>> calculateCartesianProduct(
            Map<String, Object> rawRow,
            List<List<ColumnGroup>> allGroups) {

        if (CollUtil.isEmpty(allGroups)) {
            return Collections.singletonList(rawRow);
        }

        // 1. 为每组生成所有组合
        List<List<Map<String, Object>>> groupCombinations = new ArrayList<>();
        for (List<ColumnGroup> groups : allGroups) {
            List<Map<String, Object>> combinations = generateGroupCombinations(groups);
            if (CollUtil.isEmpty(combinations)) {
                return Collections.singletonList(rawRow);
            }
            groupCombinations.add(combinations);
        }

        // 2. 计算每组的大小
        List<Integer> groupSizes = groupCombinations.stream()
                .map(List::size)
                .collect(Collectors.toList());

        // 3. 计算总行数（笛卡尔积）
        int totalRows = groupSizes.stream()
                .reduce(1, (a, b) -> a * b);

        // 4. 生成所有组合的笛卡尔积
        List<Map<String, Object>> result = new ArrayList<>();
        for (int i = 0; i < totalRows; i++) {
            Map<String, Object> newRow = new HashMap<>(rawRow);

            // 计算当前行在每个组中的索引
            int currentIndex = i;
            for (int groupIndex = 0; groupIndex < groupCombinations.size(); groupIndex++) {
                List<Map<String, Object>> combinations = groupCombinations.get(groupIndex);
                int groupSize = groupSizes.get(groupIndex);

                int indexInGroup = currentIndex % groupSize;
                currentIndex = currentIndex / groupSize;

                // 将当前组的组合值添加到新行
                Map<String, Object> combination = combinations.get(indexInGroup);
                newRow.putAll(combination);
            }

            result.add(newRow);
        }

        return result;
    }

    /**
     * 生成一组内所有字段的组合
     * 每组组合数 = 该组内所有字段的 vendorHeaderList 中，数量最多的那个
     * 例如：费用项有3个值，单价有2个值，费率有1个值
     *      则最多3个值，生成3个组合，每个组合包含费用项、单价、费率各一个值
     */
    private List<Map<String, Object>> generateGroupCombinations(List<ColumnGroup> groups) {
        if (CollUtil.isEmpty(groups)) {
            return Collections.emptyList();
        }

        // 计算该组内所有字段的 columnValues 中，数量最多的那个
        int maxColumnCount = groups.stream()
                .mapToInt(g -> g.getColumnValues().size())
                .max()
                .orElse(0);

        if (maxColumnCount == 0) {
            return Collections.emptyList();
        }

        // 生成组合：每个索引位置的所有字段值组成一个组合
        // 组合数 = 该组内最多的headerList数
        List<Map<String, Object>> combinations = new ArrayList<>();
        for (int i = 0; i < maxColumnCount; i++) {
            Map<String, Object> combination = new HashMap<>();
            for (ColumnGroup group : groups) {
                // 如果当前索引超出某个字段的值数量，使用最后一个值或null
                if (i < group.getColumnValues().size()) {
                    ColumnValue columnValue = group.getColumnValues().get(i);
                    combination.put(group.getDbField(), columnValue.getValue());
                } else if (!group.getColumnValues().isEmpty()) {
                    // 如果索引超出，使用最后一个值
                    ColumnValue lastValue = group.getColumnValues().get(group.getColumnValues().size() - 1);
                    combination.put(group.getDbField(), lastValue.getValue());
                }
            }
            if (!combination.isEmpty()) {
                combinations.add(combination);
            }
        }

        return combinations;
    }

    /**
     * 列组内部类
     */
    @lombok.Data
    private static class ColumnGroup {
        private String dbField;
        private StorageBillImportEnums.ExcelCostRule costRule;
        private List<ColumnValue> columnValues;
    }

    /**
     * 列值内部类
     */
    @lombok.Data
    private static class ColumnValue {
        private String headerName;
        private Object value;
    }
}

