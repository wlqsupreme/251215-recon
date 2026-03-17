package org.bsq.tms.fee.modules.reconciliation.processor;

import cn.hutool.core.collection.CollUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.fee.modules.reconciliation.domain.dto.ReconTaskMessage;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 对账执行器协调器
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ReconExecutorProcessor {

    private final BillReconExecutor billReconExecutor;
    private final AccrualReconExecutor accrualReconExecutor;

    /**
     * 处理账单对账任务消息
     */
    public void processBill(ReconTaskMessage message) {
        List<Long> billIds = message.getBillIds();
        int count = CollUtil.isEmpty(billIds) ? 0 : billIds.size();
        log.info("账单对账开始 | billIds={}, count={}", billIds, count);

        try {
            if (CollUtil.isEmpty(billIds)) {
                log.warn("账单对账跳过 | reason=billIds为空");
                return;
            }
            
            billReconExecutor.execute(message);
            log.info("账单对账完成 | billIds={}, count={}", billIds, count);
        } catch (Exception ex) {
            log.error("账单对账异常 | billIds={}, count={}", billIds, count, ex);
            throw ex;
        }
    }

    /**
     * 处理计提对账任务消息
     */
    public void processAccrual(ReconTaskMessage message) {
        List<Long> snapshotIds = message.getSnapshotIds();
        int count = CollUtil.isEmpty(snapshotIds) ? 0 : snapshotIds.size();
        log.info("计提对账开始 | snapshotIds={}, count={}", snapshotIds, count);

        try {
            if (CollUtil.isEmpty(snapshotIds)) {
                log.warn("计提对账跳过 | reason=snapshotIds为空");
                return;
            }
            
            accrualReconExecutor.execute(message);
            log.info("计提对账完成 | snapshotIds={}, count={}", snapshotIds, count);
        } catch (Exception ex) {
            log.error("计提对账异常 | snapshotIds={}, count={}", snapshotIds, count, ex);
            throw ex;
        }
    }
}
