package org.bsq.tms.fee.modules.storage.service.impl;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.fee.common.enums.StorageBillImportEnums;
import org.bsq.tms.fee.modules.storage.domain.entity.StorageBillImportRecord;
import org.bsq.tms.fee.modules.accrual.service.StorageBillImportProcessService;
import org.bsq.tms.fee.modules.storage.service.StorageBillImportRecordService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class StorageBillImportProcessServiceImpl implements StorageBillImportProcessService {

    private final StorageBillImportRecordService recordService;

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public boolean updateStatusToProcessing(Long recordId) {
        LambdaUpdateWrapper<StorageBillImportRecord> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(StorageBillImportRecord::getId, recordId)
                .eq(StorageBillImportRecord::getProcessStatus, 
                        StorageBillImportEnums.ProcessStatus.PENDING.getCode())
                .set(StorageBillImportRecord::getProcessStatus, 
                        StorageBillImportEnums.ProcessStatus.PROCESSING.getCode());
        return recordService.update(updateWrapper);
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public void updateProcessStatus(Long recordId, StorageBillImportEnums.ProcessStatus status) {
        LambdaUpdateWrapper<StorageBillImportRecord> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(StorageBillImportRecord::getId, recordId)
                .set(StorageBillImportRecord::getProcessStatus, status.getCode());
        recordService.update(updateWrapper);
    }

    @Override
    public void updateRecordStatus(Long recordId, String processStatus, String exceptionSummary) {
        LambdaUpdateWrapper<StorageBillImportRecord> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(StorageBillImportRecord::getId, recordId)
                .set(StorageBillImportRecord::getProcessStatus, processStatus)
                .set(StorageBillImportRecord::getExceptionSummary, exceptionSummary);
        recordService.update(updateWrapper);
    }
}

