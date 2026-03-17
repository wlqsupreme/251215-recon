package org.bsq.tms.fee.common.util;

import cn.hutool.core.collection.CollUtil;
import org.apache.commons.lang3.StringUtils;
import org.bsq.tms.fee.modules.base.domain.vo.TableHeadEntity;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * @description: Excel表头构建器
 *  用于构建EasyExcel动态二级表头
 * @author: Awei
 * @date: 2025/12/23
 */
public class ExcelHeaderBuilder {

    /**
     * 根据TableHeadEntity列表构建EasyExcel动态二级表头
     * EasyExcel二级表头格式：List<List<String>>，每个内层List代表一个列的表头层级
     * 例如：{"一级表头", "二级表头"} 或 {"", "二级表头"}
     * 
     * @param tableHeadList 表头配置列表（已按colOrder排序）
     * @param selectedFields 选中的字段列表（colName），如果为空则使用所有未隐藏的字段
     * @return EasyExcel表头格式：List<List<String>>
     */
    public static List<List<String>> buildDynamicHeader(List<TableHeadEntity> tableHeadList, List<String> selectedFields) {
        if (CollUtil.isEmpty(tableHeadList)) {
            return new ArrayList<>();
        }

        // 过滤出需要导出的字段
        List<TableHeadEntity> exportHeads;
        if (CollUtil.isNotEmpty(selectedFields)) {
            exportHeads = tableHeadList.stream()
                    .filter(head -> selectedFields.contains(head.getColName()))
                    .collect(Collectors.toList());
        } else {
            // 如果没有指定选中字段，使用所有未隐藏的字段
            exportHeads = tableHeadList.stream()
                    .filter(head -> head.getHidden() == null || head.getHidden() == 0)
                    .collect(Collectors.toList());
        }

        // 按colOrder排序
        exportHeads.sort((a, b) -> {
            Integer orderA = a.getColOrder() != null ? a.getColOrder() : Integer.MAX_VALUE;
            Integer orderB = b.getColOrder() != null ? b.getColOrder() : Integer.MAX_VALUE;
            return orderA.compareTo(orderB);
        });

        // 构建EasyExcel表头格式
        List<List<String>> headers = new ArrayList<>();
        for (TableHeadEntity head : exportHeads) {
            List<String> headerColumn = new ArrayList<>();
            
            // 一级表头：如果parentHeader为空，则使用空字符串
            String parentHeader = StringUtils.isNotBlank(head.getFirstHeader())
                    ? head.getFirstHeader()
                    : "";
            headerColumn.add(parentHeader);
            
            // 二级表头：使用colNameCn
            String secondHeader = StringUtils.isNotBlank(head.getColNameCn()) 
                    ? head.getColNameCn() 
                    : head.getColName();
            headerColumn.add(secondHeader);
            
            headers.add(headerColumn);
        }

        return headers;
    }

    /**
     * 根据TableHeadEntity列表构建EasyExcel动态二级表头（使用所有未隐藏的字段）
     * 
     * @param tableHeadList 表头配置列表（已按colOrder排序）
     * @return EasyExcel表头格式：List<List<String>>
     */
    public static List<List<String>> buildDynamicHeader(List<TableHeadEntity> tableHeadList) {
        return buildDynamicHeader(tableHeadList, null);
    }
}
