package org.bsq.tms.fee.modules.storage.processor;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.bestqi.oss.AliOssHandler;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.common.constants.TaskStatusEnum;
import org.bsq.tms.common.service.ICommonTaskInfoService;
import org.bsq.tms.common.task.entity.CommonTaskInfo;
import org.bsq.tms.fee.common.enums.StorageBillImportEnums;
import org.bsq.tms.fee.modules.accrual.domain.dto.StorageBillImportUserConfigItemSaveRequest;
import org.bsq.tms.fee.modules.storage.domain.entity.StorageBillImportRecord;
import org.bsq.tms.fee.modules.storage.domain.entity.StorageBillImportUserConfig;
import org.bsq.tms.fee.modules.storage.mapper.StorageBillImportUserConfigMapper;
import org.bsq.tms.fee.modules.accrual.service.StorageBillImportProcessService;
import org.bsq.tms.fee.modules.storage.processor.StorageBillImportLoadService.ProcessStatus;
import org.bsq.tms.fee.modules.storage.processor.StorageImportSystemConfigProvider.SystemConfigSnapshot;
import org.bsq.tms.fee.modules.storage.service.StorageBillRentWideStagingService;
import org.bsq.tms.fee.modules.storage.service.StorageBillWideStagingService;
import org.jeecg.common.util.SpringContextUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Component
public class StorageImportProcessor {

    private static final String LOG_PREFIX = "[ETL]";
    private static final String CONCURRENCY_SET_KEY = "storage:import:processing:set";

    @Autowired
    private StorageBillImportProcessService processService;
    @Autowired
    private ConfigLoader configLoader;
    @Autowired
    private FieldMapper fieldMapper;
    @Autowired
    private DataValidator dataValidator;
    @Autowired
    private SheetContextResolver sheetContextResolver;
    @Autowired
    private EntityFactory entityFactory;
    @Autowired
    private UserConfigPivotHandler userConfigPivotHandler;
    @Autowired
    private SplitFieldHandler splitFieldHandler;
    @Autowired
    private ErrorFileGenerator errorFileGenerator;
    @Autowired
    private FileExtractorService fileExtractorService;
    @Autowired
    private ICommonTaskInfoService commonTaskInfoService;
    @Autowired
    private StorageBillImportUserConfigMapper storageBillImportUserConfigMapper;
    @Autowired
    private StorageBillWideStagingService billWideStagingService;
    @Autowired
    private StorageBillRentWideStagingService rentWideStagingService;
    @Autowired
    private StorageBillImportLoadService loadService;
    @Autowired
    private StorageBillMigrationDispatcher migrationDispatcher;
    @Autowired
    private StorageBillImportStatusUpdateService statusUpdateService;
    @Autowired
    private StorageImportSystemConfigProvider systemConfigProvider;
    @Autowired
    private StorageImportConcurrencyManager concurrencyManager;
    @Value("${storage.import.test.enabled:false}")
    private boolean testFileEnabled;
    @Value("${storage.import.test.file-path:F:\\TMS测试数据\\YQN--202511028nocf1_1x6k1o7.xlsx}")
    private String configuredTestFilePath;

    private String logPrefix(Long recordId, String phase) {
        return String.format("%s [recordId:%d] [%s]", LOG_PREFIX, recordId, phase);
    }

    /**
     * ETL主流程编排器
     * 核心流程：配置加载 → Extract → Transform → Load
     * 注意：不使用大事务，只在状态更新时使用事务
     */
    public void process(StorageBillImportRecord record) {
        if (record == null) {
            log.error("{} 导入记录为空，无法处理", LOG_PREFIX);
            return;
        }

        // 检查 status 是否为有效状态
        if (!StorageBillImportEnums.Status.VALID.getCode().equals(record.getStatus())) {
            log.warn("{} 导入记录状态无效，跳过处理 | recordId={}, status={}", 
                    LOG_PREFIX, record.getId(), record.getStatus());
            return;
        }

        Long recordId = record.getId();
        long startTime = System.currentTimeMillis();
        String fileKey = getFileKey(record);
        SystemConfigSnapshot systemConfigSnapshot = systemConfigProvider.loadSnapshot();
        log.info("{} ========== 开始ETL任务 ========== | vendorCode={}, importType={}, fileKey={}",
                logPrefix(recordId, "START"),
                record.getVendorCode(),
                record.getImportType(),
                fileKey);
        String configuredVendorName = resolveVendorNameFromConfig(record);
        if (StrUtil.isNotBlank(configuredVendorName)) {
            record.setVendorName(configuredVendorName);
        }
        List<SimpleDateFormat> dateFormats = systemConfigSnapshot.getDateFormats();
        if (systemConfigSnapshot.getDimensionsSplitConfig() != null) {
            splitFieldHandler.refreshDimensionsSplitConfig(systemConfigSnapshot.getDimensionsSplitConfig());
        }
        Set<String> missingHeaderSkipDbFields = systemConfigSnapshot.getMissingHeaderSkipDbFields();

        boolean concurrencySlotAcquired = false;
        String concurrencyMember = null;
        try {
            // 构建并发成员标识：importType:recordId
            String member = String.format("%s:%d", 
                    StrUtil.blankToDefault(record.getImportType(), "UNKNOWN"), 
                    recordId);
            concurrencyMember = concurrencyManager.tryAcquireConcurrencySlot(CONCURRENCY_SET_KEY, member);
            if (concurrencyMember == null) {
                return;
            }
            concurrencySlotAcquired = true;

            // 【步骤0】下载文件到临时文件
            File tempFile = null;
            // 【步骤2】错误收集器初始化（每次处理创建新实例，避免并发问题）
            // 声明在外层，确保在 catch 块中也能访问
            ImportErrorCollector errorCollector = null;
            try {
                // 【步骤0.1】获取锁，确保不并发处理
                if (!processService.updateStatusToProcessing(recordId)) {
                    return;
                }

                // 初始化错误收集器（提前初始化，以便在配置加载阶段就能记录错误）
                errorCollector = new ImportErrorCollector();

                tempFile = downloadFileToTemp(fileKey, recordId);
                log.info("{} 文件已下载到临时文件 | fileKey={}, tempFile={}",
                        logPrefix(recordId, "DOWNLOAD"), fileKey, tempFile.getAbsolutePath());

                // 【步骤1】配置加载
                Map<String, SheetParseContext> sheetContextMap = configLoader.loadConfigsSmartly(
                        record.getImportType().toUpperCase(),
                        record.getVendorCode());

                if (sheetContextMap == null || sheetContextMap.isEmpty()) {
                    // 记录到阻塞性异常中，特殊的错误
                    errorCollector.addBlockingError("配置错误", 0, "Sheet配置为空");
                    log.warn("{} Sheet配置为空，已记录为阻塞错误", logPrefix(recordId, "CONFIG"));
                } else {
                    log.info("{} 智能配置加载完成 | sheetCount={}",
                            logPrefix(recordId, "CONFIG"),
                            sheetContextMap.size());

                    // 【步骤3】废弃旧记录（PENDING + DRAFT → ABANDONED）
                    markOldRecordsAsAbandoned(record);

                    // 【步骤4】构建优化配置Map
                    Map<String, Map<String, Object>> optimizedConfigMap = configLoader.buildOptimizedConfigMap(sheetContextMap);

                    // 【步骤5】流式处理：Extract-Chunk → Transform-Chunk → Load-Chunk
                    processWithStreaming(record, sheetContextMap, tempFile, optimizedConfigMap, dateFormats, missingHeaderSkipDbFields, systemConfigSnapshot, errorCollector);

                    log.info("{} 流式处理完成", logPrefix(recordId, "STREAMING"));
                }

            // 【步骤6】检查错误，更新状态，标记旧记录，发送MQ
                if (errorCollector.hasBlockingErrors()) {
                    log.warn("{} 存在阻塞错误，开始生成错误文件 | errorCount={}",
                            logPrefix(recordId, "ERROR"), errorCollector.getAllBlockingErrors().size());

                    Map<String, List<ImportErrorCollector.RowError>> blockingErrors =
                            errorCollector.getAllBlockingErrors();
                    ErrorFileGenerator.ErrorFileInfo errorFileInfo =
                            errorFileGenerator.generateAndUploadMergedErrorFile(
                                    tempFile, blockingErrors, record.getTaskId());

                    // 事务更新：DRAFT→FAILED + processService + commonTaskInfoService
                    statusUpdateService.updateStatus(record, ProcessStatus.FAILED, StorageBillImportEnums.ProcessStatus.FAILED,
                            TaskStatusEnum.FAILED, errorFileInfo, errorCollector.getNonBlockingErrors());

                    // 不再抛出异常，继续执行后续逻辑（虽然状态已更新为FAILED）
                    log.info("{} 阻塞错误已处理，所有数据已检查完成", logPrefix(recordId, "ERROR"));
                } else {
                    // 【步骤7】无阻塞错误：事务更新状态（DRAFT→PENDING + processService + commonTaskInfoService），发送MQ
                    statusUpdateService.updateStatus(record, ProcessStatus.PENDING, StorageBillImportEnums.ProcessStatus.SUCCESS,
                            TaskStatusEnum.COMPLETED, null, errorCollector.getNonBlockingErrors());
                    sendMigrationMessage(record, TaskStatusEnum.COMPLETED.name());
                }

                log.info("{} ========== ETL完成 ========== | errorCount={}, duration={}ms",
                        logPrefix(recordId, "SUCCESS"),
                        errorCollector.getNonBlockingErrors().size(),
                        System.currentTimeMillis() - startTime);

            } catch (Exception e) {
                log.error("{} ETL失败 | duration={}ms, error={}",
                        logPrefix(recordId, "FAILURE"),
                        System.currentTimeMillis() - startTime,
                        e.getMessage(), e);

                // 异常情况下，事务更新状态（DRAFT→FAILED + processService + commonTaskInfoService）
                List<String> errors = new ArrayList<>();
                if (errorCollector != null) {
                    errors.addAll(errorCollector.getNonBlockingErrors());
                }
                errors.add("处理异常: " + (e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName()));
                statusUpdateService.updateStatus(record, ProcessStatus.FAILED, StorageBillImportEnums.ProcessStatus.FAILED,
                        TaskStatusEnum.FAILED, null, errors);

                throw new RuntimeException("导入处理失败", e);
            } finally {
                // 清理临时文件
                if (tempFile != null && tempFile.exists() && !testFileEnabled) {
                    try {
                        Files.deleteIfExists(Paths.get(tempFile.getAbsolutePath()));
                        log.debug("{} 临时文件已删除 | tempFile={}", logPrefix(recordId, "CLEANUP"), tempFile.getAbsolutePath());
                    } catch (Exception e) {
                        log.warn("{} 删除临时文件失败 | tempFile={}, error={}",
                                logPrefix(recordId, "CLEANUP"), tempFile.getAbsolutePath(), e.getMessage());
                    }
                }
            }
        } finally {
            if (concurrencySlotAcquired) {
                concurrencyManager.releaseConcurrencySlot(CONCURRENCY_SET_KEY, concurrencyMember);
            }
        }
    }

    /**
     * 从OSS下载文件到临时文件
     */
    private File downloadFileToTemp(String fileKey, Long importId) {
        if (testFileEnabled && StrUtil.isNotBlank(configuredTestFilePath)) {
            File testFile = new File(configuredTestFilePath);
            if (!testFile.exists()) {
                throw new RuntimeException("测试文件不存在: " + configuredTestFilePath);
            }
            log.info("{} 使用测试文件 | filePath={}", logPrefix(importId, "DOWNLOAD"), configuredTestFilePath);
            return testFile;
        }
        try {
            AliOssHandler aliOssHandler = SpringContextUtils.getBean(AliOssHandler.class);
            InputStream inputStream = aliOssHandler.downloadInputStream(fileKey);

            // 创建临时文件
            String tempDir = System.getProperty("java.io.tmpdir");
            String tempFileName = "storage_bill_import_" + importId + "_" + System.currentTimeMillis() + ".tmp";
            File tempFile = new File(tempDir, tempFileName);

            // 将输入流写入临时文件
            try (FileOutputStream fos = new FileOutputStream(tempFile)) {
                byte[] buffer = new byte[8192];
                int bytesRead;
                while ((bytesRead = inputStream.read(buffer)) != -1) {
                    fos.write(buffer, 0, bytesRead);
                }
            } finally {
                inputStream.close();
            }

            return tempFile;
        } catch (Exception e) {
            log.error("{} 下载文件失败 | fileKey={}, error={}",
                    logPrefix(importId, "DOWNLOAD"), fileKey, e.getMessage(), e);
            throw new RuntimeException("下载文件失败: " + e.getMessage(), e);
        }
    }


    /**
     * Transform阶段：将Excel原始数据转换为业务实体
     * 转换流程：Pivot列转行 → 字段映射 → 数据校验 → 创建实体
     */
    private List<?> transformData(List<Map<String, Object>> rawData, StorageBillImportRecord record,
                                  Map<String, SheetParseContext> sheetContextMap,
                                  Map<String, Map<String, Object>> optimizedConfigMap,
                                  List<java.text.SimpleDateFormat> dateFormats,
                                  SystemConfigSnapshot systemConfigSnapshot,
                                  ImportErrorCollector errorCollector) {
        Long importId = record.getId();
        long startTime = System.currentTimeMillis();

        if (rawData == null || rawData.isEmpty()) {
            return Collections.emptyList();
        }

        // 预先加载所有Sheet的配置，避免在循环中重复读取
        Map<String, List<StorageBillImportUserConfigItemSaveRequest>> sheetConfigMap = new HashMap<>();
        Map<String, List<StorageBillImportUserConfigItemSaveRequest>> sheetSplitConfigMap = new HashMap<>();

        Set<String> allSheetNames = new HashSet<>();
        for (Map<String, Object> row : rawData) {
            String sheetName = (String) row.get(DataRowConstants.SHEET_NAME_KEY);
            if (StrUtil.isNotBlank(sheetName) && allSheetNames.add(sheetName)) {
                List<StorageBillImportUserConfigItemSaveRequest> userConfigItems =
                        configLoader.getUserConfigItems(sheetName, true);
                if (CollUtil.isNotEmpty(userConfigItems)) {
                    sheetConfigMap.put(sheetName, userConfigItems);
                    List<StorageBillImportUserConfigItemSaveRequest> splitItems = userConfigItems.stream()
                            .filter(item -> item.getMappingMode() == StorageBillImportEnums.MappingMode.SPLIT)
                            .collect(Collectors.toList());
                    if (CollUtil.isNotEmpty(splitItems)) {
                        sheetSplitConfigMap.put(sheetName, splitItems);
                    }
                }
            }
        }

        List<Object> transformedData = new ArrayList<>();
        int successCount = 0, failedCount = 0;
        int globalRowNumber = 0;

        for (int rowIndex = 0; rowIndex < rawData.size(); rowIndex++) {
            Map<String, Object> rawRow = rawData.get(rowIndex);
            try {
                // 【Transform-1】获取Sheet名称和对应的配置上下文
                String sheetName = (String) rawRow.get(DataRowConstants.SHEET_NAME_KEY);
                SheetParseContext context = sheetContextResolver.findSheetContext(sheetName, sheetContextMap);

                if (context == null) {
                    failedCount++;
                    recordTransformError(rawRow, rowIndex, String.format("%s（sheet名）未设置映射", sheetName), importId, errorCollector);
                    if (failedCount <= 3) {
                        log.warn("{} Sheet未找到映射，跳过处理 | sheetName={}, rowIndex={}",
                                logPrefix(importId, "TRANSFORM"), sheetName, rowIndex);
                    }
                    continue; // 记录错误后继续处理下一行，不终止
                }

                // 【Transform-2】列转行处理（Pivot）
                List<StorageBillImportUserConfigItemSaveRequest> userConfigItems = sheetConfigMap.get(sheetName);
                List<Map<String, Object>> pivotedRows = CollUtil.isNotEmpty(userConfigItems)
                        ? userConfigPivotHandler.pivotUserConfig(rawRow, userConfigItems)
                        : Collections.singletonList(rawRow);

                List<StorageBillImportUserConfigItemSaveRequest> splitConfigItems = sheetSplitConfigMap.get(sheetName);

                // 【Transform-3】遍历列转行后的每一行数据（同一原始行按单元处理）
                for (Map<String, Object> pivotedRow : pivotedRows) {
                    globalRowNumber++;

                    try {
                        // 【Transform-3.1】字段映射
                        Map<String, Object> mappedData = fieldMapper.mapFieldsWithOptimizedConfig(
                                pivotedRow, optimizedConfigMap.get(context.getSheetName()));

                        // 【Transform-3.2】处理字段拆分（SPLIT模式）
                        if (CollUtil.isNotEmpty(splitConfigItems)) {
                            for (StorageBillImportUserConfigItemSaveRequest item : splitConfigItems) {
                                String excelColumn = CollUtil.isNotEmpty(item.getVendorHeaderList())
                                        ? item.getVendorHeaderList().get(0) : null;
                                if (StrUtil.isNotBlank(excelColumn) && pivotedRow.containsKey(excelColumn)) {
                                    splitFieldHandler.processSplit(pivotedRow.get(excelColumn), item, mappedData);
                                }
                            }
                        }

                        String pivotedSheetName = (String) pivotedRow.get(DataRowConstants.SHEET_NAME_KEY);
                        if (pivotedSheetName != null) {
                            mappedData.put(DataRowConstants.SHEET_NAME_KEY, pivotedSheetName);
                        }

                        // 【Transform-3.3】数据校验
                        ValidationResult validationResult = dataValidator.validate(mappedData, userConfigItems, dateFormats);

                        if (validationResult.isPassed()) {
                            // 【Transform-3.3.1】检查 unitPrice 和 amount 字段，如果都为空或都为0则跳过
                            if (dataValidator.shouldSkipRecordForEmptyPriceAndAmount(mappedData)) {
                                continue;
                            }
                            
                            // 【Transform-3.4】创建实体
                            Object entity = entityFactory.createEntity(mappedData, record, globalRowNumber, systemConfigSnapshot);
                            if (entity != null) {
                                transformedData.add(entity);
                                successCount++;
                            } else {
                                failedCount++;
                                recordTransformError(rawRow, rowIndex, "实体创建失败", importId, errorCollector);
                                // 记录错误后继续处理下一行，不终止
                            }
                        } else {
                            failedCount++;
                            String errorMsg = String.join("; ", validationResult.getErrorMessages());
                            recordTransformError(rawRow, rowIndex, errorMsg, importId, errorCollector);
                            // 记录错误后继续处理下一行，不终止
                        }

                    } catch (RuntimeException e) {
                        failedCount++;
                        recordTransformError(rawRow, rowIndex, buildConversionErrorMessage(e), importId, errorCollector);
                        // 记录错误后继续处理下一行，不终止
                    } catch (Exception e) {
                        failedCount++;
                        recordTransformError(rawRow, rowIndex, buildConversionErrorMessage(e), importId, errorCollector);
                        // 记录错误后继续处理下一行，不终止
                    }
                }

            } catch (RuntimeException e) {
                failedCount++;
                recordTransformError(rawRow, rowIndex, buildConversionErrorMessage(e), importId, errorCollector);
                if (failedCount <= 3) {
                    log.error("{} Pivot异常 | row={}, error={}",
                            logPrefix(importId, "TRANSFORM"), rowIndex, e.getMessage(), e);
                }
                // 记录错误后继续处理下一行，不终止
            } catch (Exception e) {
                failedCount++;
                recordTransformError(rawRow, rowIndex, buildConversionErrorMessage(e), importId, errorCollector);
                if (failedCount <= 3) {
                    log.error("{} Pivot异常 | row={}, error={}",
                            logPrefix(importId, "TRANSFORM"), rowIndex, e.getMessage(), e);
                }
                // 记录错误后继续处理下一行，不终止
            }

            if ((rowIndex + 1) % 1000 == 0) {
                log.info("{} 进度 | {}/{}", logPrefix(importId, "TRANSFORM"), rowIndex + 1, rawData.size());
            }
        }

        log.info("{} Transform耗时 | duration={}ms, success={}, failed={}",
                logPrefix(importId, "TRANSFORM"),
                System.currentTimeMillis() - startTime,
                successCount,
                failedCount);

        return transformedData;
    }

    private void recordTransformError(Map<String, Object> rawRow, int rowIndex, String errorMsg, Long importId, ImportErrorCollector errorCollector) {
        String sheetName = (String) rawRow.get(DataRowConstants.SHEET_NAME_KEY);
        Integer rowNumber = (Integer) rawRow.get(DataRowConstants.ROW_NUMBER_KEY);
        if (rowNumber == null) {
            rowNumber = rowIndex + 1;
        }
        errorCollector.addBlockingError(sheetName != null ? sheetName : "未知Sheet", rowNumber, errorMsg);
    }


    private String resolveVendorNameFromConfig(StorageBillImportRecord record) {
        if (record == null || StrUtil.isBlank(record.getVendorCode())) {
            return null;
        }
        LambdaQueryWrapper<StorageBillImportUserConfig> wrapper = new LambdaQueryWrapper<>();
        wrapper.select(StorageBillImportUserConfig::getVendorName)
                .eq(StorageBillImportUserConfig::getVendorCode, record.getVendorCode())
                .eq(StorageBillImportUserConfig::getIsDeleted, 0)
                .last("limit 1");
        if (StrUtil.isNotBlank(record.getImportType())) {
            wrapper.eq(StorageBillImportUserConfig::getConfigType, record.getImportType());
        }
        StorageBillImportUserConfig config = storageBillImportUserConfigMapper.selectOne(wrapper);
        return config != null ? config.getVendorName() : null;
    }

    private String getFileKey(StorageBillImportRecord record) {
        // 优先从 extJson 中获取
        if (record.getExtJson() != null) {
            try {
                JSONObject extJson = JSON.parseObject(
                        record.getExtJson().toString());
                String fileKey = extJson.getString("fileKey");
                if (StrUtil.isNotBlank(fileKey)) {
                    return fileKey;
                }
            } catch (Exception e) {
                log.warn("解析 extJson 失败 | recordId={}, error={}", record.getId(), e.getMessage());
            }
        }

        // 从 CommonTaskInfo 获取
        if (record.getTaskId() != null) {
            try {
                CommonTaskInfo task =
                        commonTaskInfoService.selectById(record.getTaskId());
                if (task != null && StrUtil.isNotBlank(task.getOriginPath())) {
                    return task.getOriginPath();
                }
            } catch (Exception e) {
                log.warn("从 CommonTaskInfo 获取 fileKey 失败 | taskId={}, error={}",
                        record.getTaskId(), e.getMessage());
            }
        }

        throw new IllegalArgumentException("无法获取文件Key: recordId=" + record.getId());
    }

    /**
     * 流式处理：Extract-Chunk → Transform-Chunk → Load-Chunk
     * 
     * 业务需求：
     * 1. 一次导入要发现所有错误，不要遇到第一个错误就停止
     * 2. 即使有阻塞错误，也要继续处理所有数据（收集所有错误）
     * 3. 如果有阻塞错误，不能落库（不写入staging表），但继续处理以收集所有错误
     * 4. 如果有阻塞错误，不能触发后续处理（不更新状态为成功，不发送MQ）
     * 5. 所有错误都要写入错误Excel
     * 
     * 实现策略：
     * - 保留流式处理：继续处理所有数据，收集所有错误
     * - 如果发生阻塞错误，就不再写入数据库（staging表），但继续处理以收集所有错误
     * - 处理完后，根据错误情况决定是否更新状态为成功和发送MQ
     */
    private void processWithStreaming(StorageBillImportRecord record,
                                      Map<String, SheetParseContext> sheetContextMap,
                                      File tempFile,
                                      Map<String, Map<String, Object>> optimizedConfigMap,
                                      List<java.text.SimpleDateFormat> dateFormats,
                                      Set<String> missingHeaderSkipDbFields,
                                      SystemConfigSnapshot systemConfigSnapshot,
                                      ImportErrorCollector errorCollector) {
        try {
            // 流式处理：继续处理所有数据，收集所有错误
            fileExtractorService.extractDataStreaming(record, sheetContextMap, tempFile, errorCollector,
                    chunkData -> {
                        try {
                            // 在处理当前chunk之前，检查是否已经有阻塞错误
                            boolean hasBlockingErrorsBefore = errorCollector.hasBlockingErrors();
                            
                            List<?> transformedData = transformData(chunkData, record, sheetContextMap, optimizedConfigMap, dateFormats, systemConfigSnapshot, errorCollector);
                            
                            // 处理完当前chunk后，检查是否有阻塞错误（包括之前和当前chunk产生的）
                            boolean hasBlockingErrorsAfter = errorCollector.hasBlockingErrors();
                            
                            // 只有在没有阻塞错误时才写入数据库（staging表）
                            if (!hasBlockingErrorsAfter && transformedData != null && !transformedData.isEmpty()) {
                                loadService.loadChunk(transformedData, record);
                            } else if (hasBlockingErrorsAfter && !hasBlockingErrorsBefore) {
                                // 当前chunk产生了新的阻塞错误，记录日志
                                log.warn("{} 检测到阻塞错误，停止数据写入，但继续处理以收集所有错误 | chunkSize={}",
                                        logPrefix(record.getId(), "CHUNK"), chunkData.size());
                            } else if (hasBlockingErrorsAfter) {
                                // 之前已经有阻塞错误，继续处理但不写入
                                log.debug("{} 已有阻塞错误，跳过数据写入，继续处理以收集所有错误 | chunkSize={}",
                                        logPrefix(record.getId(), "CHUNK"), chunkData.size());
                            }
                        } catch (RuntimeException e) {
                            log.error("{} Chunk处理失败 | chunkSize={}, error={}",
                                    logPrefix(record.getId(), "CHUNK"), chunkData.size(), e.getMessage(), e);
                            for (Map<String, Object> row : chunkData) {
                                errorCollector.addBlockingError(
                                        (String) row.getOrDefault(DataRowConstants.SHEET_NAME_KEY, "未知Sheet"),
                                        (Integer) row.getOrDefault(DataRowConstants.ROW_NUMBER_KEY, 0),
                                        "Chunk处理失败: " + e.getMessage());
                            }
                            // 记录错误后继续处理，不终止
                        } catch (Exception e) {
                            log.error("{} Chunk处理失败 | chunkSize={}, error={}",
                                    logPrefix(record.getId(), "CHUNK"), chunkData.size(), e.getMessage(), e);
                            for (Map<String, Object> row : chunkData) {
                                errorCollector.addBlockingError(
                                        (String) row.getOrDefault(DataRowConstants.SHEET_NAME_KEY, "未知Sheet"),
                                        (Integer) row.getOrDefault(DataRowConstants.ROW_NUMBER_KEY, 0),
                                        "Chunk处理失败: " + e.getMessage());
                            }
                            // 记录错误后继续处理，不终止
                        }
                    }, missingHeaderSkipDbFields);
            
        } catch (RuntimeException e) {
            throw e;
        }
    }

    /**
     * 废弃旧记录（PENDING + DRAFT → ABANDONED）
     */
    private void markOldRecordsAsAbandoned(StorageBillImportRecord record) {
        Long recordId = record.getId();
        StorageBillImportEnums.Type importType = StorageBillImportEnums.Type.fromCode(record.getImportType());
        if (importType == StorageBillImportEnums.Type.BILL) {
            billWideStagingService.markOldRecordsAsAbandoned(recordId);
        } else if (importType == StorageBillImportEnums.Type.RENT) {
            rentWideStagingService.markOldRecordsAsAbandoned(recordId);
        }
    }


    /**
     * 发送迁移MQ消息
     */
    private void sendMigrationMessage(StorageBillImportRecord record, String result) {
        if (migrationDispatcher == null) {
            log.warn("{} 迁移消息发送器未初始化，跳过发送", logPrefix(record.getId(), "MQ"));
            return;
        }
        try {
            migrationDispatcher.dispatch(record, result);
        } catch (Exception e) {
            log.error("{} 发送迁移消息失败 | recordId={}, error={}", logPrefix(record.getId(), "MQ"), record.getId(), e.getMessage(), e);
        }
    }

    private String buildConversionErrorMessage(Throwable e) {
        String detail = e.getMessage();
        if (StrUtil.isBlank(detail)) {
            detail = e.getClass().getSimpleName();
        }
        return "数据转换异常: " + detail;
    }
}
