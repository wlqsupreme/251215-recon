package org.bsq.tms.fee.modules.storage.processor;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Component
public class RowFilter {


    /**
     * 行过滤器：过滤空行和合计行
     * <p>
     * 入参：data-原始数据列表, sheetContextMap-Sheet配置Map
     * 出参：List<Map<String,Object>> - 过滤后的数据列表
     * <p>
     * 过滤规则：
     * 1. 空行：所有非内部字段（__开头）都为null或空字符串
     * 2. 合计行：第一列为空的行（简单的汇总行判断）
     */
    public List<Map<String, Object>> filterRows(List<Map<String, Object>> data,
                                                Map<String, SheetParseContext> sheetContextMap) {
        if (data == null || data.isEmpty()) return data;

        return data.stream()
                .filter(row -> !isEmptyRow(row) && !isSummaryRow(row, sheetContextMap))
                .collect(Collectors.toList());
    }

    private boolean isEmptyRow(Map<String, Object> row) {
        if (row == null || row.isEmpty()) return true;

        return row.entrySet().stream()
                .filter(e -> !e.getKey().startsWith("__"))
                .allMatch(e -> e.getValue() == null || e.getValue().toString().trim().isEmpty());
    }

    private boolean isSummaryRow(Map<String, Object> row, Map<String, SheetParseContext> sheetContextMap) {
        // 汇总行配置已移除，仅保留第一列为空的简单判断
        // sheetContextMap 参数保留以保持方法签名兼容性，但不再使用
        if (row == null || row.isEmpty()) return false;

        // 检查第一列是否为空（简单的汇总行判断）
        return isSummaryRowByEmptyFirstColumn(row);
    }

    /**
     * 判断是否为汇总行：基于第一列是否为空
     * <p>
     * 判断规则：如果第一列为空，则认为该行为汇总行
     * 使用DataExtractor预处理的第一列值（__first_column_value__）
     *
     * @param row 数据行
     * @return 如果第一列为空则返回true，表示该行为汇总行；如果无法判断则返回false
     */
    public boolean isSummaryRowByEmptyFirstColumn(Map<String, Object> row) {
        if (row == null || row.isEmpty()) return false;

        // 检查是否有第一列数据（区分"没有表头"和"第一列为空"）
        if (!row.containsKey("__first_column_value__")) {
            return false; // 没有表头数据，无法判断
        }

        // 使用DataExtractor预处理的第一列值
        Object firstColumnValue = row.get("__first_column_value__");
        return firstColumnValue == null || firstColumnValue.toString().trim().isEmpty();
    }

}

