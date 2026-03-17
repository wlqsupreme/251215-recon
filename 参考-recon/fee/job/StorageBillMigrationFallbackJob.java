package org.bsq.tms.fee.job;

import com.xxl.job.core.biz.model.ReturnT;
import com.xxl.job.core.handler.annotation.XxlJob;
import com.xxl.job.core.log.XxlJobLogger;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.fee.common.enums.StorageBillImportEnums;
import org.bsq.tms.fee.modules.storage.processor.StorageBillMigrationService;
import org.bsq.tms.fee.modules.storage.service.StorageBillRentWideStagingService;
import org.bsq.tms.fee.modules.storage.service.StorageBillWideStagingService;
import org.jeecg.bestqi.UserContext;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 宽表迁移兜底任务：扫描中间表并执行迁移（仅处理全量同步的归档状态数据）
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class StorageBillMigrationFallbackJob {

    private final StorageBillWideStagingService billWideStagingService;
    private final StorageBillRentWideStagingService rentWideStagingService;
    private final StorageBillMigrationService migrationService;

    @Value("${storage.import.migration.retry-batch-size:100}")
    private int retryBatchSize;

    @XxlJob("storageBillMigrationFallbackJob")
    public ReturnT<String> execute(String param) {
        XxlJobLogger.log("开始执行宽表迁移兜底任务");

        UserContext.setCurrentUserId(UserContext.SYSTEM);
        try {
            int migrated = 0;

            // 处理账单迁移
            List<Long> billIds = billWideStagingService.findPendingRecordIds(retryBatchSize);
            if (billIds != null && !billIds.isEmpty()) {
                for (Long recordId : billIds) {
                    try {
                        migrationService.execute(recordId, StorageBillImportEnums.Type.BILL, true);
                        migrated++;
                    } catch (Exception e) {
                        log.error("账单迁移失败 | recordId={}", recordId, e);
                    }
                }
            }

            // 处理仓租迁移
            List<Long> rentIds = rentWideStagingService.findPendingRecordIds(retryBatchSize);
            if (rentIds != null && !rentIds.isEmpty()) {
                for (Long recordId : rentIds) {
                    try {
                        migrationService.execute(recordId, StorageBillImportEnums.Type.RENT, true);
                        migrated++;
                    } catch (Exception e) {
                        log.error("仓租迁移失败 | recordId={}", recordId, e);
                    }
                }
            }

            XxlJobLogger.log("宽表迁移兜底任务完成 | migrated={}", migrated);
            return ReturnT.SUCCESS;
        } catch (Exception e) {
            log.error("宽表迁移兜底任务执行失败", e);
            XxlJobLogger.log("宽表迁移兜底任务执行失败: {}", e.getMessage());
            return ReturnT.FAIL;
        } finally {
            UserContext.clear();
        }
    }
}

