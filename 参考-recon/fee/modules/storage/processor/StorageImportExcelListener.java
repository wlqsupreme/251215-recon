package org.bsq.tms.fee.modules.storage.processor;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.excel.context.AnalysisContext;
import com.alibaba.excel.event.AnalysisEventListener;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.fee.common.enums.StorageBillImportEnums;
import org.bsq.tms.fee.modules.accrual.domain.dto.StorageBillImportUserConfigItemSaveRequest;
import org.bsq.tms.fee.modules.storage.domain.entity.StorageBillImportRecord;

import java.util.*;
import java.util.function.Consumer;
import java.util.stream.Collectors;

/**
 * Storage导入Excel监听器（EasyExcel流式读取）
 * <p>
 * 功能：
 * 1. 流式读取Excel数据，按chunk处理
 * 2. 检测第二列为空时停止当前Sheet读取
 * 3. 表头匹配和数据转换
 * 4. 每个chunk处理完后回调
 */
@Slf4j
public class StorageImportExcelListener extends AnalysisEventListener<Map<Integer, String>> {

    private static final int DEFAULT_CHUNK_SIZE = 500;
    private static final int SECOND_COLUMN_INDEX = 1;

    private final Long recordId;
    private final String sheetName;
    private final SheetParseContext context;
    private final ImportErrorCollector errorCollector;
    private final Consumer<List<Map<String, Object>>> chunkProcessor;
    private final List<StorageBillImportUserConfigItemSaveRequest> userConfigItems;
    private final Set<String> missingHeaderSkipDbFields;

    // 当前状态
    private Map<Integer, String> headerIndexMap; // 列索引 -> Excel列名
    private List<Map<String, Object>> currentChunk;
    private boolean shouldStopSheet;
    private int headerRowIndex;
    private int dataStartRowIndex;
    private int currentRowIndex;
    private int processedRowCount;
    private final Set<String> reportedMissingHeaders;
    private boolean headerValidationCompleted;

    public StorageImportExcelListener(
            StorageBillImportRecord record,
            String sheetName,
            SheetParseContext context,
            ImportErrorCollector errorCollector,
            Consumer<List<Map<String, Object>>> chunkProcessor,
            List<StorageBillImportUserConfigItemSaveRequest> userConfigItems,
            Set<String> missingHeaderSkipDbFields) {
        this.recordId = record.getId();
        this.sheetName = sheetName;
        this.context = context;
        this.errorCollector = errorCollector;
        this.chunkProcessor = chunkProcessor;
        this.userConfigItems = userConfigItems != null ? userConfigItems : Collections.emptyList();
        this.missingHeaderSkipDbFields = missingHeaderSkipDbFields != null ? missingHeaderSkipDbFields : Collections.emptySet();

        this.currentChunk = new ArrayList<>();
        this.shouldStopSheet = false;
        int resolvedHeaderRowIndex = context.getHeaderRowIndex() != null ? context.getHeaderRowIndex() : 0;
        // 如果未指定数据起始行，则默认从表头下一行开始
        int resolvedDataStartRowIndex = context.getDataStartRowIndex() != null
                ? context.getDataStartRowIndex()
                : resolvedHeaderRowIndex + 1;

        this.headerRowIndex = resolvedHeaderRowIndex;
        this.dataStartRowIndex = resolvedDataStartRowIndex;
        this.currentRowIndex = 0;
        this.processedRowCount = 0;
        this.reportedMissingHeaders = new HashSet<>();
        this.headerValidationCompleted = false;
    }

    /**
     * 读取表头
     */
    @Override
    public void invokeHeadMap(Map<Integer, String> headMap, AnalysisContext analysisContext) {
        if (shouldStopSheet) {
            return;
        }

        // 获取当前行号（EasyExcel从0开始）
        int rowIndex = analysisContext.readRowHolder().getRowIndex();
        
        // 如果是表头行，进行匹配
        if (rowIndex == headerRowIndex) {
            List<String> actualHeaders = new ArrayList<>();
            // 保存表头到索引的映射
            headerIndexMap = new HashMap<>();
            // 按列索引排序
            List<Integer> sortedIndices = new ArrayList<>(headMap.keySet());
            Collections.sort(sortedIndices);
            
            for (Integer index : sortedIndices) {
                String header = headMap.get(index);
                if (StrUtil.isNotBlank(header)) {
                    String trimmedHeader = header.trim();
                    actualHeaders.add(trimmedHeader);
                    headerIndexMap.put(index, trimmedHeader);
                }
            }

            log.info("{} Sheet表头解析 | sheet={}, columns={}", 
                    logPrefix("EXTRACT"), sheetName, actualHeaders.size());

            log.info("{} Sheet表头匹配完成 | sheet={}, columns={}", 
                    logPrefix("EXTRACT"), sheetName, headerIndexMap.size());

            checkMissingMappedHeaders(actualHeaders);
            checkNewFeeHeaders(actualHeaders);
        }
    }

    /**
     * 读取数据行
     */
    @Override
    public void invoke(Map<Integer, String> data, AnalysisContext analysisContext) {
        if (shouldStopSheet) {
            return;
        }

        currentRowIndex = analysisContext.readRowHolder().getRowIndex();

        // 跳过表头行之前的数据
        if (currentRowIndex < dataStartRowIndex) {
            return;
        }

        // 检测第二列（索引为1）是否为空
        String secondColumnValue = data.get(SECOND_COLUMN_INDEX);
        if (isCellEmpty(secondColumnValue)) {
            log.info("{} 检测到第二列为空，停止读取 | sheet={}, row={}", 
                    logPrefix("EXTRACT"), sheetName, currentRowIndex + 1);
            shouldStopSheet = true;
            // 刷新当前chunk
            flushChunk();
            return;
        }

        try {
            // 转换为Map<String, Object>格式
            Map<String, Object> rowData = convertToRowData(data);
            rowData.put(DataRowConstants.SHEET_NAME_KEY, sheetName);
            rowData.put(DataRowConstants.ROW_NUMBER_KEY, currentRowIndex + 1);
            
            currentChunk.add(rowData);
            processedRowCount++;

            // 达到chunk大小，刷新
            if (currentChunk.size() >= DEFAULT_CHUNK_SIZE) {
                flushChunk();
            }
        } catch (Exception e) {
            log.error("{} 数据转换失败 | sheet={}, row={}, error={}", 
                    logPrefix("EXTRACT"), sheetName, currentRowIndex + 1, e.getMessage(), e);
            // 记录错误但继续处理
            errorCollector.addBlockingError(sheetName, currentRowIndex + 1, 
                    "数据转换失败: " + e.getMessage());
        }
    }

    /**
     * Sheet读取完成
     */
    @Override
    public void doAfterAllAnalysed(AnalysisContext analysisContext) {
        // 刷新剩余数据
        flushChunk();
        
        log.info("{} Sheet读取完成 | sheet={}, processedRows={}", 
                logPrefix("EXTRACT"), sheetName, processedRowCount);
    }

    /**
     * 刷新当前chunk（处理并清空）
     */
    private void flushChunk() {
        if (CollUtil.isEmpty(currentChunk)) {
            return;
        }

        try {
            // 调用chunk处理器（Extract → Transform → Load）
            chunkProcessor.accept(new ArrayList<>(currentChunk));
            
            log.debug("{} Chunk处理完成 | sheet={}, chunkSize={}", 
                    logPrefix("EXTRACT"), sheetName, currentChunk.size());
        } catch (Exception e) {
            log.error("{} Chunk处理失败 | sheet={}, chunkSize={}, error={}",
                    logPrefix("EXTRACT"), sheetName, currentChunk.size(), e.getMessage(), e);
            // 记录错误
            for (Map<String, Object> row : currentChunk) {
                Integer rowNumber = (Integer) row.get(DataRowConstants.ROW_NUMBER_KEY);
                errorCollector.addBlockingError(sheetName, rowNumber != null ? rowNumber : 0,
                        "Chunk处理失败: " + e.getMessage());
            }
        } finally {
            // 清空chunk
            currentChunk.clear();
        }
    }

    /**
     * 将EasyExcel的Map<Integer, String>转换为Map<String, Object>
     */
    private Map<String, Object> convertToRowData(Map<Integer, String> data) {
        Map<String, Object> rowData = new HashMap<>();

        if (headerIndexMap == null || headerIndexMap.isEmpty()) {
            for (Map.Entry<Integer, String> entry : data.entrySet()) {
                rowData.put("COL_" + entry.getKey(), entry.getValue());
            }
        } else {
            for (Map.Entry<Integer, String> entry : data.entrySet()) {
                String headerName = headerIndexMap.get(entry.getKey());
                rowData.put(StrUtil.isNotBlank(headerName) ? headerName : "COL_" + entry.getKey(), entry.getValue());
            }
        }

        // 同时保存第一列的值（用于RowFilter判断汇总行）
        String firstColumnValue = data.get(0);
        rowData.put("__first_column_value__", firstColumnValue);

        return rowData;
    }

    /**
     * 判断单元格是否为空
     */
    private boolean isCellEmpty(String value) {
        return value == null || value.trim().isEmpty();
    }

    private String logPrefix(String phase) {
        return String.format("[ETL] [recordId:%d] [%s]", recordId, phase);
    }

    /**
     * 检查映射字段是否在实际表头中存在，缺失时报非阻塞错误
     */
    private void checkMissingMappedHeaders(List<String> actualHeaders) {
        if (headerValidationCompleted) {
            return;
        }
        headerValidationCompleted = true;

        if (CollUtil.isEmpty(userConfigItems) || CollUtil.isEmpty(actualHeaders)) {
            return;
        }

        Set<String> normalizedHeaders = actualHeaders.stream()
                .filter(StrUtil::isNotBlank)
                .map(String::trim)
                .collect(Collectors.toSet());

        for (StorageBillImportUserConfigItemSaveRequest item : userConfigItems) {
            if (shouldSkipMissingHeaderCheck(item)) {
                continue;
            }
            if (!requiresVendorHeader(item)) {
                continue;
            }
            List<String> vendorHeaders = item.getVendorHeaderList();
            if (CollUtil.isEmpty(vendorHeaders)) {
                continue;
            }

            boolean matched = vendorHeaders.stream()
                    .filter(StrUtil::isNotBlank)
                    .map(String::trim)
                    .anyMatch(normalizedHeaders::contains);
            if (matched) {
                continue;
            }

            String vendorHeaderName = vendorHeaders.stream()
                    .filter(StrUtil::isNotBlank)
                    .findFirst()
                    .orElse(null);
            if (StrUtil.isBlank(vendorHeaderName)) {
                continue;
            }

            if (reportedMissingHeaders.add(vendorHeaderName)) {
                errorCollector.addNonBlockingError(String.format(
                        "账单中,%s(sheet名),映射时缺少%s(服务商账单字段名)",
                        sheetName,
                        vendorHeaderName));
            }
        }
    }

    /**
     * 检查列转行场景下是否存在新增的费用项列
     */
    private void checkNewFeeHeaders(List<String> actualHeaders) {
        if (CollUtil.isEmpty(userConfigItems) || CollUtil.isEmpty(actualHeaders)) {
            return;
        }

        List<StorageBillImportUserConfigItemSaveRequest> pivotItems = userConfigItems.stream()
                .filter(item -> item.getMappingMode() == StorageBillImportEnums.MappingMode.ROW_TO_COLUMN)
                .collect(Collectors.toList());
        if (CollUtil.isEmpty(pivotItems)) {
            return;
        }

        Set<String> configuredFeeHeaders = new HashSet<>();
        for (StorageBillImportUserConfigItemSaveRequest item : pivotItems) {
            List<String> vendorHeaders = item.getVendorHeaderList();
            if (CollUtil.isEmpty(vendorHeaders)) {
                continue;
            }
            for (String vendorHeader : vendorHeaders) {
                if (StrUtil.isNotBlank(vendorHeader)) {
                    configuredFeeHeaders.add(vendorHeader.trim());
                }
            }
        }

        Set<String> newFeeHeaders = new LinkedHashSet<>();
        for (String header : actualHeaders) {
            if (StrUtil.isBlank(header)) {
                continue;
            }
            String trimmedHeader = header.trim();
            if (!trimmedHeader.endsWith("费")) {
                continue;
            }
            if (!configuredFeeHeaders.contains(trimmedHeader)) {
                newFeeHeaders.add(trimmedHeader);
            }
        }

        if (CollUtil.isEmpty(newFeeHeaders)) {
            return;
        }

        errorCollector.addNonBlockingError(String.format(
                "%s(sheet名)新增了%s",
                sheetName,
                String.join(",", newFeeHeaders)));
    }

    private boolean requiresVendorHeader(StorageBillImportUserConfigItemSaveRequest item) {
        StorageBillImportEnums.MappingMode mappingMode = item.getMappingMode();
        if (mappingMode == null) {
            return true;
        }
        return mappingMode == StorageBillImportEnums.MappingMode.MAPPING
                || mappingMode == StorageBillImportEnums.MappingMode.ROW_TO_COLUMN
                || mappingMode == StorageBillImportEnums.MappingMode.SPLIT;
    }

    private boolean shouldSkipMissingHeaderCheck(StorageBillImportUserConfigItemSaveRequest item) {
        if (item == null || CollUtil.isEmpty(missingHeaderSkipDbFields)) {
            return false;
        }
        String dbField = item.getDbField();
        if (StrUtil.isBlank(dbField)) {
            return false;
        }
        return missingHeaderSkipDbFields.contains(dbField.trim().toLowerCase(Locale.ROOT));
    }
}

