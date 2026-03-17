package org.bsq.tms.fee.job;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xxl.job.core.biz.model.ReturnT;
import com.xxl.job.core.handler.annotation.XxlJob;
import com.xxl.job.core.log.XxlJobLogger;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.fee.common.enums.ArchiveStatusEnum;
import org.bsq.tms.fee.modules.storage.domain.entity.StorageBillRentWide;
import org.bsq.tms.fee.modules.storage.domain.entity.StorageBillWide;
import org.bsq.tms.fee.modules.storage.exception.StorageArchiveException;
import org.bsq.tms.fee.modules.storage.service.StorageBillArchiveService;
import org.bsq.tms.fee.modules.storage.service.StorageBillRentWideService;
import org.bsq.tms.fee.modules.storage.service.StorageBillWideService;
import org.jeecg.bestqi.UserContext;
import org.springframework.stereotype.Component;

import java.util.Date;
import java.util.List;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class StorageBillArchiveJob {

    private final StorageBillWideService billWideService;
    private final StorageBillRentWideService rentWideService;
    private final StorageBillArchiveService archiveService;

    private static final int BATCH_SIZE = 1000;
    private static final int MAX_LOOP_COUNT = 200;
    private static final long MAX_EXECUTION_TIME_MS = 30 * 60 * 1000L;

    @XxlJob("storageBillArchiveJob")
    public ReturnT<String> execute(String param) {
        XxlJobLogger.log("开始执行账单/仓租归档任务");
        long startTime = System.currentTimeMillis();

        UserContext.setCurrentUserId(UserContext.SYSTEM);

        try {
            int billArchivedCount = archiveBillWide();
            int rentArchivedCount = archiveRentWide();
            long duration = System.currentTimeMillis() - startTime;
            XxlJobLogger.log("归档任务完成 | 账单: {}, 仓租: {}, 耗时: {}ms", 
                    billArchivedCount, rentArchivedCount, duration);
            return ReturnT.SUCCESS;
        } catch (Exception e) {
            log.error("归档任务执行失败", e);
            XxlJobLogger.log("归档任务执行失败: {}", e.getMessage());
            return ReturnT.FAIL;
        } finally {
            UserContext.clear();
        }
    }

    private int archiveBillWide() {
        long startTime = System.currentTimeMillis();
        int totalArchived = 0;
        int loopCount = 0;
        String archiveBatchId = UUID.randomUUID().toString().replace("-", "");
        Date archiveTime = new Date();

        while (loopCount < MAX_LOOP_COUNT) {
            if (checkLimits(startTime, totalArchived)) {
                break;
            }

            loopCount++;
            LambdaQueryWrapper<StorageBillWide> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(StorageBillWide::getArchiveStatus, ArchiveStatusEnum.PENDING_ARCHIVE.getCode())
                    .last("LIMIT " + BATCH_SIZE);
            List<StorageBillWide> pendingRecords = billWideService.list(queryWrapper);

            if (pendingRecords == null || pendingRecords.isEmpty()) {
                break;
            }

            try {
                Integer batchArchived = archiveService.archiveBillWideBatch(pendingRecords, archiveBatchId, archiveTime);
                if (batchArchived == null) {
                    log.warn("账单归档批次返回空结果，终止任务");
                    break;
                }

                totalArchived += batchArchived;
                XxlJobLogger.log("账单归档进度: 已归档 {} 条", totalArchived);
            } catch (StorageArchiveException e) {
                log.warn("账单归档批次失败，跳过当前批次 | error={}", e.getMessage(), e);
                XxlJobLogger.log("账单归档批次失败，已跳过: {}", e.getMessage());
                continue;
            }
        }

        if (loopCount >= MAX_LOOP_COUNT) {
            log.warn("账单归档达到最大循环次数限制 | 已归档: {}", totalArchived);
        }

        return totalArchived;
    }

    private int archiveRentWide() {
        long startTime = System.currentTimeMillis();
        int totalArchived = 0;
        int loopCount = 0;
        String archiveBatchId = UUID.randomUUID().toString().replace("-", "");
        Date archiveTime = new Date();

        while (loopCount < MAX_LOOP_COUNT) {
            if (checkLimits(startTime, totalArchived)) {
                break;
            }

            loopCount++;
            LambdaQueryWrapper<StorageBillRentWide> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(StorageBillRentWide::getArchiveStatus, ArchiveStatusEnum.PENDING_ARCHIVE.getCode())
                    .last("LIMIT " + BATCH_SIZE);
            List<StorageBillRentWide> pendingRecords = rentWideService.list(queryWrapper);

            if (pendingRecords == null || pendingRecords.isEmpty()) {
                break;
            }

            try {
                Integer batchArchived = archiveService.archiveRentWideBatch(pendingRecords, archiveBatchId, archiveTime);
                if (batchArchived == null) {
                    log.warn("仓租归档批次返回空结果，终止任务");
                    break;
                }

                totalArchived += batchArchived;
                XxlJobLogger.log("仓租归档进度: 已归档 {} 条", totalArchived);
            } catch (StorageArchiveException e) {
                log.warn("仓租归档批次失败，跳过当前批次 | error={}", e.getMessage(), e);
                XxlJobLogger.log("仓租归档批次失败，已跳过: {}", e.getMessage());
                continue;
            }
        }

        if (loopCount >= MAX_LOOP_COUNT) {
            log.warn("仓租归档达到最大循环次数限制 | 已归档: {}", totalArchived);
        }

        return totalArchived;
    }

    private boolean checkLimits(long startTime, int totalArchived) {
        if (System.currentTimeMillis() - startTime > MAX_EXECUTION_TIME_MS) {
            log.warn("归档执行时间超过限制 | 已归档: {}", totalArchived);
            return true;
        }
        return false;
    }

}
