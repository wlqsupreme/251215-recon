package org.bsq.tms.fee.modules.reconciliation.processor;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.fee.modules.reconciliation.domain.entity.ReconAccrualView;
import org.bsq.tms.fee.modules.reconciliation.domain.entity.ReconBillView;
import org.bsq.tms.fee.modules.reconciliation.mapper.ReconAccrualViewMapper;
import org.bsq.tms.fee.modules.reconciliation.mapper.ReconBillViewMapper;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 对账结果写入器（协调器）
 */
@Slf4j
@Component
public class ReconResultWriter {


    private final ReconBillViewMapper reconBillViewMapper;
    private final ReconAccrualViewMapper reconAccrualViewMapper;

    public ReconResultWriter(ReconBillViewMapper reconBillViewMapper,
                             ReconAccrualViewMapper reconAccrualViewMapper) {
        this.reconBillViewMapper = reconBillViewMapper;
        this.reconAccrualViewMapper = reconAccrualViewMapper;
    }

    /**
     * 根据账单ID列表标记 ReconBillView 为待归档
     * 注意：此方法不包含事务注解，由调用方管理事务
     */
    public int markBillViewRecordsForArchiveByBillIds(List<Long> billIds) {
        if (CollUtil.isEmpty(billIds)) {
            return 0;
        }
        LambdaUpdateWrapper<ReconBillView> wrapper = new LambdaUpdateWrapper<>();
        wrapper.in(ReconBillView::getStorageBillWideId, billIds)
                .eq(ReconBillView::getArchiveStatus, 0)
                .eq(ReconBillView::getIsDeleted, 0)
                .set(ReconBillView::getArchiveStatus, 1);
        int count = reconBillViewMapper.update(null, wrapper);
        log.info("标记ReconBillView归档: billIds={}, 更新记录数={}", billIds.size(), count);
        if (count == 0) {
            log.warn("标记ReconBillView归档: 未找到匹配的记录，billIds={}", billIds);
        }
        return count;
    }

    /**
     * 根据 snapshotId 列表标记 ReconAccrualView 为待归档
     * 注意：此方法不包含事务注解，由调用方管理事务
     */
    public int markAccrualViewRecordsForArchiveBySnapshotIds(List<Long> snapshotIds) {
        if (CollUtil.isEmpty(snapshotIds)) {
            return 0;
        }
        LambdaUpdateWrapper<ReconAccrualView> wrapper = new LambdaUpdateWrapper<>();
        wrapper.in(ReconAccrualView::getSnapshotId, snapshotIds)
                .eq(ReconAccrualView::getArchiveStatus, 0)
                .eq(ReconAccrualView::getIsDeleted, 0)
                .set(ReconAccrualView::getArchiveStatus, 1);
        int count = reconAccrualViewMapper.update(null, wrapper);
        log.info("标记ReconAccrualView归档: snapshotIds={}, 更新记录数={}", snapshotIds.size(), count);
        if (count == 0) {
            log.warn("标记ReconAccrualView归档: 未找到匹配的记录，snapshotIds={}", snapshotIds);
        }
        return count;
    }

    /**
     * 根据账单ID列表标记 ReconAccrualView 为待归档
     * 用于账单归档时，同时归档计提明细中关联的账单记录
     * 注意：此方法不包含事务注解，由调用方管理事务
     */
    public int markAccrualViewRecordsForArchiveByBillIds(List<Long> billIds) {
        if (CollUtil.isEmpty(billIds)) {
            return 0;
        }
        LambdaUpdateWrapper<ReconAccrualView> wrapper = new LambdaUpdateWrapper<>();
        wrapper.in(ReconAccrualView::getStorageBillWideId, billIds)
                .eq(ReconAccrualView::getArchiveStatus, 0)
                .eq(ReconAccrualView::getIsDeleted, 0)
                .set(ReconAccrualView::getArchiveStatus, 1);
        int count = reconAccrualViewMapper.update(null, wrapper);
        log.info("标记ReconAccrualView归档: billIds={}, 更新记录数={}", billIds.size(), count);
        if (count == 0) {
            log.warn("标记ReconAccrualView归档: 未找到匹配的记录，billIds={}", billIds);
        }
        return count;
    }

    /**
     * 根据 snapshotId 列表标记 ReconBillView 为待归档
     * 用于计提归档时，同时归档账单对账中关联的计提记录
     * 注意：此方法不包含事务注解，由调用方管理事务
     */
    public int markBillViewRecordsForArchiveBySnapshotIds(List<Long> snapshotIds) {
        if (CollUtil.isEmpty(snapshotIds)) {
            return 0;
        }
        LambdaUpdateWrapper<ReconBillView> wrapper = new LambdaUpdateWrapper<>();
        wrapper.in(ReconBillView::getSnapshotId, snapshotIds)
                .eq(ReconBillView::getArchiveStatus, 0)
                .eq(ReconBillView::getIsDeleted, 0)
                .set(ReconBillView::getArchiveStatus, 1);
        int count = reconBillViewMapper.update(null, wrapper);
        log.info("标记ReconBillView归档: snapshotIds={}, 更新记录数={}", snapshotIds.size(), count);
        if (count == 0) {
            log.warn("标记ReconBillView归档: 未找到匹配的记录，snapshotIds={}", snapshotIds);
        }
        return count;
    }

}


