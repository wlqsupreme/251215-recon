package org.bsq.tms.fee.modules.storage.processor;

import com.alibaba.excel.EasyExcelFactory;
import com.alibaba.excel.ExcelReader;
import com.alibaba.excel.context.AnalysisContext;
import com.alibaba.excel.event.AnalysisEventListener;
import com.alibaba.excel.read.metadata.ReadSheet;
import com.alibaba.excel.write.metadata.WriteSheet;
import com.bestqi.oss.AliOssHandler;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.*;

/**
 * 错误文件生成器：生成包含错误信息的Excel文件并上传到任务
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ErrorFileGenerator {


    @Autowired
    private AliOssHandler aliOssHandler;


    public ErrorFileInfo generateAndUploadMergedErrorFile(
            File originalFile,
            Map<String, List<ImportErrorCollector.RowError>> sheetErrors,
            Long originalTaskId) {
        if (sheetErrors == null || sheetErrors.isEmpty()) {
            log.warn("阻塞错误数据为空，跳过错误文件生成");
            return null;
        }
        if (originalFile == null || !originalFile.exists()) {
            throw new IllegalArgumentException("原始文件不存在: " + (originalFile != null ? originalFile.getAbsolutePath() : "null"));
        }

        File errorFile = null;
        try {
            // 构建错误信息映射（按Sheet名称和行号）
            // 错误行号是从1开始的（Excel行号），EasyExcel读取时表头是第0行，数据从第1行开始
            Map<String, Map<Integer, String>> errorMapBySheet = new HashMap<>();
            for (Map.Entry<String, List<ImportErrorCollector.RowError>> entry : sheetErrors.entrySet()) {
                List<ImportErrorCollector.RowError> errors = entry.getValue();
                if (errors == null || errors.isEmpty()) {
                    continue;
                }
                String sheetName = entry.getKey();
                Map<Integer, LinkedHashSet<String>> errorSetMap = new HashMap<>();
                for (ImportErrorCollector.RowError error : errors) {
                    // 错误行号是从1开始的（Excel行号），EasyExcel读取时：
                    // - 表头是第0行（allData.get(0)）
                    // - 数据从第1行开始（allData.get(1)对应Excel第2行）
                    int dataRowIndex = error.getRowNumber() - 1;  // Excel行号转索引（第1行对应索引0，但第0行是表头）
                    if (dataRowIndex > 0) {  // 跳过表头行（索引0）
                        errorSetMap
                                .computeIfAbsent(dataRowIndex, k -> new LinkedHashSet<>())
                                .add(error.getErrorMessage());
                    }
                }
                Map<Integer, String> errorMap = new HashMap<>();
                for (Map.Entry<Integer, LinkedHashSet<String>> rowEntry : errorSetMap.entrySet()) {
                    errorMap.put(rowEntry.getKey(), String.join("; ", rowEntry.getValue()));
                }
                errorMapBySheet.put(sheetName, errorMap);
            }

            if (errorMapBySheet.isEmpty()) {
                log.warn("未找到可写入错误的Sheet，跳过错误文件生成");
                return null;
            }

            // 创建临时文件
            String tempDir = System.getProperty("java.io.tmpdir");
            String errorFileName = String.format("错误文件_%s_%d.xlsx",
                    errorMapBySheet.size() == 1 ? errorMapBySheet.keySet().iterator().next() : "ALL",
                    System.currentTimeMillis());
            errorFile = new File(tempDir, errorFileName);

            // 使用EasyExcel统一处理：读取所有Sheet信息并写入错误文件
            try (FileOutputStream fos = new FileOutputStream(errorFile)) {
                com.alibaba.excel.ExcelWriter excelWriter = EasyExcelFactory.write(fos).build();

                try {
                    // 使用EasyExcel获取所有Sheet列表
                    try (InputStream inputStream = new FileInputStream(originalFile);
                         ExcelReader excelReader = EasyExcelFactory.read(inputStream).build()) {

                        List<ReadSheet> readSheets = excelReader.excelExecutor().sheetList();

                        // 遍历所有Sheet
                        for (ReadSheet readSheet : readSheets) {
                            String sheetName = readSheet.getSheetName();
                            int sheetIndex = readSheet.getSheetNo();

                            // 读取原始Sheet数据
                            SheetDataCollector collector = new SheetDataCollector();
                            try (InputStream sheetInputStream = new FileInputStream(originalFile)) {
                                EasyExcelFactory.read(sheetInputStream, collector)
                                        .sheet(sheetIndex)
                                        .headRowNumber(0)  // 从第0行开始读取（包含表头）
                                        .doRead();
                            }

                            List<Map<Integer, String>> allData = collector.getAllData();
                            if (allData.isEmpty()) {
                                continue;
                            }

                            // 获取表头（第一行）
                            Map<Integer, String> headerRow = new HashMap<>(allData.get(0));
                            List<Map<Integer, String>> dataRows = allData.size() > 1
                                    ? allData.subList(1, allData.size())
                                    : new ArrayList<>();

                            // 检查是否有错误需要添加
                            Map<Integer, String> errorMap = errorMapBySheet.get(sheetName);
                            boolean hasErrors = errorMap != null && !errorMap.isEmpty();

                            // 确定错误列索引（最后一列之后）
                            int errorColumnIndex = headerRow.isEmpty() ? 0
                                    : headerRow.keySet().stream().mapToInt(Integer::intValue).max().orElse(0) + 1;

                            // 添加错误列表头
                            if (hasErrors) {
                                headerRow.put(errorColumnIndex, "错误信息");
                            }

                            // 创建WriteSheet并写入表头
                            WriteSheet writeSheet = EasyExcelFactory.writerSheet(sheetIndex, sheetName).build();
                            excelWriter.write(Collections.singletonList(headerRow), writeSheet);

                            // 写入数据行（添加错误信息）
                            if (!dataRows.isEmpty()) {
                                List<Map<Integer, String>> dataWithErrors = new ArrayList<>();
                                for (int rowIndex = 0; rowIndex < dataRows.size(); rowIndex++) {
                                    Map<Integer, String> row = new HashMap<>(dataRows.get(rowIndex));
                                    // 添加错误信息（如果有）
                                    // rowIndex是dataRows的索引（从0开始），对应allData中的索引是rowIndex + 1（因为第0行是表头）
                                    int dataIndex = rowIndex + 1;  // 在allData中的实际索引
                                    if (hasErrors && errorMap.containsKey(dataIndex)) {
                                        row.put(errorColumnIndex, errorMap.get(dataIndex));
                                    } else if (hasErrors) {
                                        // 即使没有错误，也添加空值以保持列对齐
                                        row.put(errorColumnIndex, "");
                                    }
                                    dataWithErrors.add(row);
                                }
                                excelWriter.write(dataWithErrors, writeSheet);
                            }

                            if (hasErrors) {
                                log.info("错误列追加完成 | sheet={}, errorCount={}", sheetName, errorMap.size());
                            }
                        }
                    }
                } finally {
                    excelWriter.finish();
                }
            }

            int totalErrors = errorMapBySheet.values().stream()
                    .mapToInt(Map::size)
                    .sum();

            log.info("错误文件生成成功 | sheets={}, totalErrors={}, file={}",
                    errorMapBySheet.keySet(), totalErrors, errorFile.getAbsolutePath());

            String ossPath = "storage_bill_import_error/" + originalTaskId + "/" + errorFileName;
            String fileKey = aliOssHandler.upload(errorFile.getAbsolutePath(), "tms-fee/import", ossPath);
            log.info("错误文件已上传到OSS | fileKey={}", fileKey);

            return new ErrorFileInfo(null, fileKey, errorFileName);
        } catch (Exception e) {
            log.error("生成错误文件失败 | error={}", e.getMessage(), e);
            throw new RuntimeException("生成错误文件失败: " + e.getMessage(), e);
        } finally {
            if (errorFile != null && errorFile.exists()) {
                try {
                    Files.deleteIfExists(Paths.get(errorFile.getAbsolutePath()));
                    log.debug("错误文件临时文件已删除 | file={}", errorFile.getAbsolutePath());
                } catch (Exception e) {
                    log.warn("删除错误文件临时文件失败 | file={}, error={}",
                            errorFile.getAbsolutePath(), e.getMessage());
                }
            }
        }
    }

    /**
     * Sheet数据收集器：用于读取原始Excel的所有数据
     */
    private static class SheetDataCollector extends AnalysisEventListener<Map<Integer, String>> {
        private final List<Map<Integer, String>> allData = new ArrayList<>();
        private String sheetName;

        @Override
        public void invokeHeadMap(Map<Integer, String> headMap, AnalysisContext context) {
            // 获取Sheet名称
            if (context.readSheetHolder() != null) {
                sheetName = context.readSheetHolder().getSheetName();
            }
            // 表头也作为一行数据
            allData.add(new HashMap<>(headMap));
        }

        @Override
        public void invoke(Map<Integer, String> data, AnalysisContext context) {
            allData.add(new HashMap<>(data));
        }

        @Override
        public void doAfterAllAnalysed(AnalysisContext context) {
            // 读取完成
        }

        public List<Map<Integer, String>> getAllData() {
            return allData;
        }

        public String getSheetName() {
            return sheetName;
        }
    }

    public static class ErrorFileInfo {
        private final Long taskId;
        private final String fileKey;
        private final String fileName;

        public ErrorFileInfo(Long taskId, String fileKey, String fileName) {
            this.taskId = taskId;
            this.fileKey = fileKey;
            this.fileName = fileName;
        }

        public Long getTaskId() {
            return taskId;
        }

        public String getFileKey() {
            return fileKey;
        }

        public String getFileName() {
            return fileName;
        }
    }
}

