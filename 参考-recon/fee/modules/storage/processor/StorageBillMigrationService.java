package org.bsq.tms.fee.modules.storage.processor;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.fee.common.enums.StorageBillImportEnums;
import org.bsq.tms.fee.modules.storage.domain.entity.StorageBillRentWideStaging;
import org.bsq.tms.fee.modules.storage.domain.entity.StorageBillWideStaging;
import org.bsq.tms.fee.modules.storage.processor.StorageBillImportLoadService.ProcessStatus;
import org.bsq.tms.fee.modules.storage.service.StorageBillRentWideStagingService;
import org.bsq.tms.fee.modules.storage.service.StorageBillWideStagingService;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;

/**
 * 统一的宽表迁移执行器（供MQ和JOB共用）
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class StorageBillMigrationService {

    private final StorageBillWideStagingService billWideStagingService;
    private final StorageBillRentWideStagingService rentWideStagingService;
    private final StorageBillMigrationTxService migrationTxService;

    private static final int PAGE_SIZE = 500;

    public void execute(Long recordId, StorageBillImportEnums.Type importType, boolean success) {
        if (recordId == null || importType == null) {
            log.warn("迁移执行参数非法 | recordId={}, importType={}", recordId, importType);
            return;
        }
        if (importType == StorageBillImportEnums.Type.RENT) {
            processRent(recordId, success);
        } else {
            processBill(recordId, success);
        }
    }

    public void processBill(Long recordId, boolean success) {
        if (!success) {
            billWideStagingService.updatePendingStatusByRecordId(recordId, ProcessStatus.FAILED.name());
            log.info("账单迁移标记失败（废弃） | recordId={}", recordId);
            return;
        }

        long totalMigrated = 0;
        while (true) {
            LambdaQueryWrapper<StorageBillWideStaging> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(StorageBillWideStaging::getRecordId, recordId)
                    .eq(StorageBillWideStaging::getProcessStatus, ProcessStatus.PENDING.name())
                    .orderByAsc(StorageBillWideStaging::getId);

            IPage<StorageBillWideStaging> pageResult =
                    billWideStagingService.page(new Page<>(1, PAGE_SIZE), queryWrapper);
            List<StorageBillWideStaging> stagingList = pageResult.getRecords();
            if (CollUtil.isEmpty(stagingList)) {
                break;
            }
            int batchSize = migrationTxService.migrateBillBatch(stagingList);
            totalMigrated += batchSize;
            log.info("账单迁移进度 | recordId={}, batchSize={}, totalMigrated={}",
                    recordId, batchSize, totalMigrated);
            if (stagingList.size() < PAGE_SIZE) {
                break;
            }
        }

        if (totalMigrated == 0) {
            log.info("账单迁移无待处理数据 | recordId={}", recordId);
        } else {
            log.info("账单迁移完成 | recordId={}, totalRows={}", recordId, totalMigrated);
        }
    }

    public void processRent(Long recordId, boolean success) {
        if (!success) {
            rentWideStagingService.updatePendingStatusByRecordId(recordId, ProcessStatus.FAILED.name());
            log.info("仓租迁移标记失败（废弃） | recordId={}", recordId);
            return;
        }

        long totalMigrated = 0;
        while (true) {
            LambdaQueryWrapper<StorageBillRentWideStaging> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(StorageBillRentWideStaging::getRecordId, recordId)
                    .eq(StorageBillRentWideStaging::getProcessStatus, ProcessStatus.PENDING.name())
                    .orderByAsc(StorageBillRentWideStaging::getId);

            IPage<StorageBillRentWideStaging> pageResult =
                    rentWideStagingService.page(new Page<>(1, PAGE_SIZE), queryWrapper);
            List<StorageBillRentWideStaging> stagingList = pageResult.getRecords();
            if (CollUtil.isEmpty(stagingList)) {
                break;
            }
            int batchSize = migrationTxService.migrateRentBatch(stagingList);
            totalMigrated += batchSize;
            log.info("仓租迁移进度 | recordId={}, batchSize={}, totalMigrated={}",
                    recordId, batchSize, totalMigrated);
            if (stagingList.size() < PAGE_SIZE) {
                break;
            }
        }

        if (totalMigrated == 0) {
            log.info("仓租迁移无待处理数据 | recordId={}", recordId);
        } else {
            log.info("仓租迁移完成 | recordId={}, totalRows={}", recordId, totalMigrated);
        }
        }
}

