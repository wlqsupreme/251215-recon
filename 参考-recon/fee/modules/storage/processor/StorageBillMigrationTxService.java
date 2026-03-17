package org.bsq.tms.fee.modules.storage.processor;

import cn.hutool.core.collection.CollUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.fee.modules.reconciliation.domain.dto.ReconTaskMessage;
import org.bsq.tms.fee.modules.reconciliation.service.ReconTriggerAppService;
import org.bsq.tms.fee.modules.storage.domain.entity.StorageBillRentWideStaging;
import org.bsq.tms.fee.modules.storage.domain.entity.StorageBillWideStaging;
import org.bsq.tms.fee.modules.storage.service.StorageBillRentWideStagingService;
import org.bsq.tms.fee.modules.storage.service.StorageBillWideStagingService;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 迁移批次事务包装器：确保每批迁移在独立事务中执行。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class StorageBillMigrationTxService {

    private final StorageBillWideStagingService billWideStagingService;
    private final StorageBillRentWideStagingService rentWideStagingService;
    private final ReconTriggerAppService reconTriggerAppService;

    public int migrateBillBatch(List<StorageBillWideStaging> stagingList) {
        // 执行迁移（在独立事务中执行，返回新创建的账单ID列表）
        List<Long> billIds = billWideStagingService.migrateBatch(stagingList);
        
        // 在事务提交后发送MQ（migrateBatch的事务已提交，这里直接发送）
        if (CollUtil.isNotEmpty(billIds)) {
            try {
                ReconTaskMessage message = ReconTaskMessage.builder()
                        .billIds(billIds)
                        .build();
                reconTriggerAppService.triggerBillReconciliation(message);
            } catch (Exception e) {
                log.error("发送MQ失败 | billIds={}, error={}", billIds, e.getMessage(), e);
                // MQ发送失败不影响主流程，只记录日志
            }
        }
        
        return billIds.size();
    }

    public int migrateRentBatch(List<StorageBillRentWideStaging> stagingList) {
        return rentWideStagingService.migrateBatch(stagingList);
    }
}

