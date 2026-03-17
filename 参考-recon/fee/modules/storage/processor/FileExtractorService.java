package org.bsq.tms.fee.modules.storage.processor;

import com.alibaba.excel.EasyExcelFactory;
import com.alibaba.excel.ExcelReader;
import com.alibaba.excel.read.metadata.ReadSheet;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.fee.modules.accrual.domain.dto.StorageBillImportUserConfigItemSaveRequest;
import org.bsq.tms.fee.modules.storage.domain.entity.StorageBillImportRecord;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

@Slf4j
@Service
@RequiredArgsConstructor
public class FileExtractorService {

    @Autowired
    private RowFilter rowFilter;
    @Autowired
    private SheetContextResolver sheetContextResolver;
    @Autowired
    private ConfigLoader configLoader;

    private static final String LOG_PREFIX = "[ETL]";

    private String logPrefix(Long importId, String phase) {
        return String.format("%s [ImportId:%d] [%s]", LOG_PREFIX, importId, phase);
    }


    /**
     * 流式处理文件（统一使用EasyExcel处理所有格式：Excel和CSV）
     *
     * @param record          导入记录
     * @param sheetContextMap Sheet配置Map
     * @param tempFile        已下载的临时文件
     * @param errorCollector  错误收集器
     * @param chunkProcessor  chunk处理器（Extract → Transform → Load）
     */
    public void extractDataStreaming(StorageBillImportRecord record,
                                     Map<String, SheetParseContext> sheetContextMap,
                                     File tempFile,
                                     ImportErrorCollector errorCollector,
                                     Consumer<List<Map<String, Object>>> chunkProcessor,
                                     Set<String> missingHeaderSkipDbFields) {
        Long importId = record.getId();
        long startTime = System.currentTimeMillis();

        try {
            if (tempFile == null || !tempFile.exists()) {
                throw new IllegalArgumentException("临时文件不存在: " + (tempFile != null ? tempFile.getAbsolutePath() : "null"));
            }

            // 统一使用EasyExcel处理所有格式（Excel和CSV）
            extractDataFromFile(tempFile, record, sheetContextMap, importId, errorCollector, chunkProcessor, missingHeaderSkipDbFields);

            log.info("{} Extract耗时 | duration={}ms", logPrefix(importId, "EXTRACT"), System.currentTimeMillis() - startTime);

        } catch (Exception e) {
            log.error("{} Extract失败 | error={}", logPrefix(importId, "EXTRACT"), e.getMessage(), e);
            throw new RuntimeException("数据提取失败: " + e.getMessage(), e);
        }
    }

    /**
     * 从文件中流式提取数据（统一使用EasyExcel处理所有格式：Excel和CSV，不加载整个文件到内存）
     */
    private void extractDataFromFile(File file, StorageBillImportRecord record,
                                     Map<String, SheetParseContext> sheetContextMap,
                                     Long importId,
                                     ImportErrorCollector errorCollector,
                                     Consumer<List<Map<String, Object>>> chunkProcessor,
                                     Set<String> missingHeaderSkipDbFields) throws Exception {

        Set<String> matchedConfigSheets = new HashSet<>();

        try (InputStream inputStream = new FileInputStream(file);
             ExcelReader excelReader = EasyExcelFactory.read(inputStream).build()) {
            // 使用EasyExcel获取所有Sheet列表（流式读取，不会加载整个文件，支持Excel和CSV）
            List<ReadSheet> readSheets = excelReader.excelExecutor().sheetList();

            log.info("{} 文件打开 | sheets={}", logPrefix(importId, "EXTRACT"), readSheets.size());

            // 遍历所有Sheet，使用EasyExcel流式读取
            for (ReadSheet readSheet : readSheets) {
                String sheetName = readSheet.getSheetName();
                int sheetIndex = readSheet.getSheetNo();

                SheetParseContext context = sheetContextResolver.findSheetContext(sheetName, sheetContextMap);
                if (context != null) {
                    matchedConfigSheets.add(context.getSheetName());
                    List<StorageBillImportUserConfigItemSaveRequest> sheetUserConfigItems =
                            configLoader != null ? configLoader.getUserConfigItems(sheetName, true) : Collections.emptyList();

                    // 创建监听器
                    StorageImportExcelListener listener = new StorageImportExcelListener(
                            record, sheetName, context, errorCollector,
                            chunkData -> {
                                List<Map<String, Object>> filteredData = rowFilter.filterRows(chunkData, sheetContextMap);
                                if (!filteredData.isEmpty()) {
                                    chunkProcessor.accept(filteredData);
                                }
                            },
                            sheetUserConfigItems,
                            missingHeaderSkipDbFields != null ? missingHeaderSkipDbFields : Collections.emptySet()
                    );

                    // 为每个Sheet创建新的输入流，使用EasyExcel流式读取
                    int resolvedHeaderRowIndex = context.getHeaderRowIndex() != null ? context.getHeaderRowIndex() : 0;
                    int headRowNumber = Math.max(1, resolvedHeaderRowIndex + 1);

                    try (InputStream sheetInputStream = new FileInputStream(file)) {
                        EasyExcelFactory.read(sheetInputStream, listener)
                                .sheet(sheetIndex)
                                .headRowNumber(headRowNumber)
                                .doRead();
                    }

                    log.info("{} Sheet完成 | sheet={}", logPrefix(importId, "EXTRACT"), sheetName);
                } else {
                    errorCollector.addNonBlockingError(String.format("%s（sheet名）未设置映射", sheetName));
                    log.warn("{} Sheet跳过 | sheet={}, reason=未设置映射", logPrefix(importId, "EXTRACT"), sheetName);
                }
            }
        }

        if (sheetContextMap != null && !sheetContextMap.isEmpty()) {
            for (String configSheetName : sheetContextMap.keySet()) {
                if (!matchedConfigSheets.contains(configSheetName)) {
                    errorCollector.addNonBlockingError(
                            String.format("账单中缺少%s(sheet名)", configSheetName));
                }
            }
        }
    }

}

