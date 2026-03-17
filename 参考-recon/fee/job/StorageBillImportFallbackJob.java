package org.bsq.tms.fee.job;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xxl.job.core.biz.model.ReturnT;
import com.xxl.job.core.handler.annotation.XxlJob;
import com.xxl.job.core.log.XxlJobLogger;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.fee.common.enums.StorageBillImportEnums;
import org.bsq.tms.fee.modules.storage.domain.entity.StorageBillImportRecord;
import org.bsq.tms.fee.modules.storage.service.StorageBillImportRecordService;
import org.bsq.tms.fee.modules.storage.processor.StorageImportProcessor;
import org.jeecg.bestqi.UserContext;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 账单/仓租导入兜底任务
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class StorageBillImportFallbackJob {

    private final StorageBillImportRecordService recordService;
    private final StorageImportProcessor importProcessor;

    private static final int BATCH_SIZE = 50;
    private static final int MAX_BATCHES = 50; // 最大批次处理数，防止死锁
    @XxlJob("storageBillImportFallbackJob")
    public ReturnT<String> execute(String param) {
        XxlJobLogger.log("开始执行账单/仓租导入兜底任务");
        long startTime = System.currentTimeMillis();
        UserContext.setCurrentUserId(UserContext.SYSTEM);
        try {
            int totalProcessed = 0;
            int successCount = 0;
            int failedCount = 0;
            int skippedCount = 0;
            int batchCount = 0;

            while (true) {
                // 检查是否达到最大批次数，防止死锁
                if (batchCount >= MAX_BATCHES) {
                    XxlJobLogger.log("已达到最大批次处理数 {}，停止处理以防止死锁", MAX_BATCHES);
                    log.warn("导入兜底任务达到最大批次处理数 {}，可能存在数据状态未更新的情况，停止处理以防止死锁", MAX_BATCHES);
                    break;
                }

                List<StorageBillImportRecord> pendingRecords = queryPendingRecords(BATCH_SIZE);

                if (pendingRecords == null || pendingRecords.isEmpty()) {
                    break;
                }

                batchCount++;
                for (StorageBillImportRecord record : pendingRecords) {
                    try {
                        ProcessResult result = processRecord(record);
                        totalProcessed++;
                        if (result == ProcessResult.SUCCESS) {
                            successCount++;
                        } else if (result == ProcessResult.FAILED) {
                            failedCount++;
                        } else {
                            skippedCount++;
                        }
                    } catch (Exception e) {
                        log.error("兜底处理导入记录异常 | recordId={}", record.getId(), e);
                        failedCount++;
                        totalProcessed++;
                    }
                }
            }

            long duration = System.currentTimeMillis() - startTime;
            XxlJobLogger.log("导入兜底任务完成 | 批次: {}, 总计: {}, 成功: {}, 失败: {}, 跳过: {}, 耗时: {}ms",
                    batchCount, totalProcessed, successCount, failedCount, skippedCount, duration);

            return ReturnT.SUCCESS;
        } catch (Exception e) {
            log.error("导入兜底任务执行失败", e);
            XxlJobLogger.log("导入兜底任务执行失败: {}", e.getMessage());
            return ReturnT.FAIL;
        } finally {
            UserContext.clear();
        }
    }

    private List<StorageBillImportRecord> queryPendingRecords(int limit) {
        LambdaQueryWrapper<StorageBillImportRecord> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(StorageBillImportRecord::getProcessStatus,
                        StorageBillImportEnums.ProcessStatus.PENDING.getCode())
                .eq(StorageBillImportRecord::getStatus, StorageBillImportEnums.Status.VALID.getCode())
                .eq(StorageBillImportRecord::getIsDeleted, 0)
                .orderByAsc(StorageBillImportRecord::getCreatedTime)
                .last("LIMIT " + limit);
        return recordService.list(queryWrapper);
    }

    private ProcessResult processRecord(StorageBillImportRecord record) {
        Long recordId = record.getId();

        StorageBillImportRecord currentRecord = recordService.getById(recordId);
        if (currentRecord == null) {
            return ProcessResult.SKIPPED;
        }

        try {
            importProcessor.process(currentRecord);
        } catch (Exception e) {
            log.error("导入记录兜底处理失败 | recordId={}", recordId, e);
            return ProcessResult.FAILED;
        }

        StorageBillImportRecord latestRecord = recordService.getById(recordId);
        if (latestRecord == null) {
            return ProcessResult.SKIPPED;
        }
        StorageBillImportEnums.ProcessStatus status =
                StorageBillImportEnums.ProcessStatus.fromCode(latestRecord.getProcessStatus());
        if (status == StorageBillImportEnums.ProcessStatus.SUCCESS) {
            return ProcessResult.SUCCESS;
        }
        if (status == StorageBillImportEnums.ProcessStatus.FAILED) {
            return ProcessResult.FAILED;
        }
        return ProcessResult.SKIPPED;
    }

    private enum ProcessResult {
        SUCCESS,
        FAILED,
        SKIPPED
    }
}

