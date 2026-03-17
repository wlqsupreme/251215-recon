package org.bsq.tms.fee.job;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xxl.job.core.biz.model.ReturnT;
import com.xxl.job.core.handler.annotation.XxlJob;
import com.xxl.job.core.log.XxlJobLogger;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.fee.modules.storage.domain.entity.StorageBillRentWideStaging;
import org.bsq.tms.fee.modules.storage.domain.entity.StorageBillWideStaging;
import org.bsq.tms.fee.modules.storage.processor.StorageBillImportLoadService;
import org.bsq.tms.fee.modules.storage.service.StorageBillRentWideStagingService;
import org.bsq.tms.fee.modules.storage.service.StorageBillWideStagingService;
import org.jeecg.bestqi.UserContext;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 账单/仓租中间表清理任务
 * 定期清理已迁移成功（MIGRATED状态）的记录
 * 
 * <p>任务说明：
 * <ul>
 *   <li>任务名称：storageBillStagingCleanupJob</li>
 *   <li>执行时间：每天凌晨2点（在XXL-Job管理后台配置）</li>
 *   <li>清理范围：所有迁移成功（MIGRATED状态）的记录</li>
 * </ul>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class StorageBillStagingCleanupJob {

    private final StorageBillWideStagingService billWideStagingService;
    private final StorageBillRentWideStagingService rentWideStagingService;

    private static final int BATCH_SIZE = 5000; // 每批删除5000条记录
    private static final int MAX_LOOP_COUNT = 200; // 最大循环次数，防止长时间运行
    private static final long MAX_EXECUTION_TIME_MS = 30 * 60 * 1000L; // 最大执行时间30分钟

    @XxlJob("storageBillStagingCleanupJob")
    public ReturnT<String> execute(String param) {
        XxlJobLogger.log("开始执行账单/仓租中间表清理任务");
        long startTime = System.currentTimeMillis();

        UserContext.setCurrentUserId(UserContext.SYSTEM);

        try {
            // 清理账单中间表
            int billDeletedCount = cleanupBillWideStaging(startTime);
            
            // 清理仓租中间表
            int rentDeletedCount = cleanupRentWideStaging(startTime);

            long duration = System.currentTimeMillis() - startTime;
            XxlJobLogger.log("清理任务完成 | 账单: {}, 仓租: {}, 耗时: {}ms",
                    billDeletedCount, rentDeletedCount, duration);
            log.info("账单/仓租中间表清理任务完成 | 账单: {}, 仓租: {}, 耗时: {}ms",
                    billDeletedCount, rentDeletedCount, duration);

            return ReturnT.SUCCESS;
        } catch (Exception e) {
            log.error("清理任务执行失败", e);
            XxlJobLogger.log("清理任务执行失败: {}", e.getMessage());
            return ReturnT.FAIL;
        } finally {
            UserContext.clear();
        }
    }

    /**
     * 清理账单中间表
     */
    private int cleanupBillWideStaging(long startTime) {
        int totalDeleted = 0;
        int loopCount = 0;

        while (loopCount < MAX_LOOP_COUNT) {
            // 检查执行时间和循环次数限制
            if (checkLimits(startTime, totalDeleted)) {
                break;
            }

            loopCount++;

            // 查询需要删除的记录ID（MIGRATED状态）
            LambdaQueryWrapper<StorageBillWideStaging> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.select(StorageBillWideStaging::getId)
                    .eq(StorageBillWideStaging::getProcessStatus,
                            StorageBillImportLoadService.ProcessStatus.MIGRATED.name())
                    .last("LIMIT " + BATCH_SIZE);
            List<StorageBillWideStaging> recordsToDelete = billWideStagingService.list(queryWrapper);

            if (recordsToDelete == null || recordsToDelete.isEmpty()) {
                break; // 没有更多记录需要删除
            }

            // 提取ID列表
            List<Long> ids = recordsToDelete.stream()
                    .map(StorageBillWideStaging::getId)
                    .collect(Collectors.toList());

            // 批量删除
            boolean deleted = billWideStagingService.removeByIds(ids);
            if (deleted) {
                totalDeleted += ids.size();
                XxlJobLogger.log("账单中间表清理进度: 已删除 {} 条", totalDeleted);
            } else {
                log.warn("账单中间表批量删除失败 | ids.size={}", ids.size());
                XxlJobLogger.log("账单中间表批量删除失败，跳过当前批次");
            }
        }

        if (loopCount >= MAX_LOOP_COUNT) {
            log.warn("账单中间表清理达到最大循环次数限制 | 已删除: {}", totalDeleted);
            XxlJobLogger.log("账单中间表清理达到最大循环次数限制 | 已删除: {}", totalDeleted);
        }

        return totalDeleted;
    }

    /**
     * 清理仓租中间表
     */
    private int cleanupRentWideStaging(long startTime) {
        int totalDeleted = 0;
        int loopCount = 0;

        while (loopCount < MAX_LOOP_COUNT) {
            // 检查执行时间和循环次数限制
            if (checkLimits(startTime, totalDeleted)) {
                break;
            }

            loopCount++;

            // 查询需要删除的记录ID（MIGRATED状态）
            LambdaQueryWrapper<StorageBillRentWideStaging> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.select(StorageBillRentWideStaging::getId)
                    .eq(StorageBillRentWideStaging::getProcessStatus,
                            StorageBillImportLoadService.ProcessStatus.MIGRATED.name())
                    .last("LIMIT " + BATCH_SIZE);
            List<StorageBillRentWideStaging> recordsToDelete = rentWideStagingService.list(queryWrapper);

            if (recordsToDelete == null || recordsToDelete.isEmpty()) {
                break; // 没有更多记录需要删除
            }

            // 提取ID列表
            List<Long> ids = recordsToDelete.stream()
                    .map(StorageBillRentWideStaging::getId)
                    .collect(Collectors.toList());

            // 批量删除
            boolean deleted = rentWideStagingService.removeByIds(ids);
            if (deleted) {
                totalDeleted += ids.size();
                XxlJobLogger.log("仓租中间表清理进度: 已删除 {} 条", totalDeleted);
            } else {
                log.warn("仓租中间表批量删除失败 | ids.size={}", ids.size());
                XxlJobLogger.log("仓租中间表批量删除失败，跳过当前批次");
            }
        }

        if (loopCount >= MAX_LOOP_COUNT) {
            log.warn("仓租中间表清理达到最大循环次数限制 | 已删除: {}", totalDeleted);
            XxlJobLogger.log("仓租中间表清理达到最大循环次数限制 | 已删除: {}", totalDeleted);
        }

        return totalDeleted;
    }

    /**
     * 检查执行限制（时间和循环次数）
     */
    private boolean checkLimits(long startTime, int totalProcessed) {
        long currentTime = System.currentTimeMillis();
        long elapsedTime = currentTime - startTime;

        // 检查执行时间限制
        if (elapsedTime >= MAX_EXECUTION_TIME_MS) {
            log.warn("清理任务达到最大执行时间限制 | 已处理: {}, 耗时: {}ms", totalProcessed, elapsedTime);
            XxlJobLogger.log("清理任务达到最大执行时间限制 | 已处理: {}, 耗时: {}ms", totalProcessed, elapsedTime);
            return true;
        }

        return false;
    }
}

