package org.bsq.tms.fee.modules.reconciliation.processor;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.fee.modules.accrual.domain.entity.FeeAccrualSnapshot;
import org.bsq.tms.fee.modules.accrual.mapper.FeeAccrualSnapshotMapper;
import org.bsq.tms.fee.modules.reconciliation.domain.dto.ReconTaskMessage;
import org.bsq.tms.fee.modules.storage.domain.entity.StorageBillWide;
import org.bsq.tms.fee.modules.storage.mapper.StorageBillWideMapper;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 对账数据读取器
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ReconDataReader {

    private final StorageBillWideMapper storageBillWideMapper;
    private final FeeAccrualSnapshotMapper feeAccrualSnapshotMapper;

    /**
     * 根据ID列表读取账单数据（分页查询，避免IN查询过大）
     */
    public List<StorageBillWide> fetchBillsByScope(ReconTaskMessage message) {
        if (CollUtil.isEmpty(message.getBillIds())) {
            log.info("账单ID列表为空，返回空列表");
            return Collections.emptyList();
        }
        
        List<Long> billIds = message.getBillIds();
        Boolean forceRefresh = message.getForceRefresh() != null ? message.getForceRefresh() : false;
        
        // 分页查询，每页200条，避免IN查询过大
        int pageSize = 200;
        List<StorageBillWide> allResults = new ArrayList<>();
        int totalPages = (billIds.size() + pageSize - 1) / pageSize;
        
        log.info("根据账单ID列表分页查询开始 | billIds={}, totalCount={}, pageSize={}, totalPages={}, forceRefresh={}", 
                billIds.size(), billIds.size(), pageSize, totalPages, forceRefresh);
        
        for (int i = 0; i < totalPages; i++) {
            int fromIndex = i * pageSize;
            int toIndex = Math.min(fromIndex + pageSize, billIds.size());
            List<Long> pageBillIds = billIds.subList(fromIndex, toIndex);
            
            LambdaQueryWrapper<StorageBillWide> wrapper = new LambdaQueryWrapper<>();
            // 非强制刷新时，过滤已对账的账单
            if (!forceRefresh) {
                wrapper.eq(StorageBillWide::getReconciledFlag, 0);
            }
            wrapper.eq(StorageBillWide::getArchiveStatus, 0);
            wrapper.in(StorageBillWide::getId, pageBillIds);
            
            List<StorageBillWide> pageResult = storageBillWideMapper.selectList(wrapper);
            if (CollUtil.isNotEmpty(pageResult)) {
                allResults.addAll(pageResult);
            }
            
            log.debug("分页查询完成 | page={}/{}, pageBillIds={}, pageResultCount={}", 
                    i + 1, totalPages, pageBillIds.size(), pageResult != null ? pageResult.size() : 0);
        }
        
        log.info("根据账单ID列表查询结果 | billIds={}, count={}, forceRefresh={}", billIds.size(), allResults.size(), forceRefresh);
        return allResults;
    }

    /**
     * 根据ID列表读取计提快照数据
     */
    public List<FeeAccrualSnapshot> fetchAccrualsByScope(ReconTaskMessage message) {
        if (CollUtil.isEmpty(message.getSnapshotIds())) {
            log.info("快照ID列表为空，返回空列表");
            return Collections.emptyList();
        }
        
        LambdaQueryWrapper<FeeAccrualSnapshot> snapshotWrapper = new LambdaQueryWrapper<>();
        snapshotWrapper.eq(FeeAccrualSnapshot::getReconciledFlag, 0);
        snapshotWrapper.eq(FeeAccrualSnapshot::getArchiveStatus, 0);
        snapshotWrapper.in(FeeAccrualSnapshot::getId, message.getSnapshotIds());

        List<FeeAccrualSnapshot> result = feeAccrualSnapshotMapper.selectList(snapshotWrapper);
        log.info("根据快照ID列表查询结果 | snapshotIds={}, count={}", message.getSnapshotIds().size(), result.size());
        return result;
    }
}

