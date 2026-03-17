package org.bsq.tms.fee.modules.storage.processor;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson.JSONArray;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.common.constants.TaskStatusEnum;
import org.bsq.tms.common.service.ICommonTaskInfoService;
import org.bsq.tms.common.task.entity.CommonTaskInfo;
import org.bsq.tms.fee.common.enums.StorageBillImportEnums;
import org.bsq.tms.fee.modules.storage.domain.entity.StorageBillImportRecord;
import org.bsq.tms.fee.modules.accrual.service.StorageBillImportProcessService;
import org.bsq.tms.fee.modules.storage.service.StorageBillImportRecordService;
import org.bsq.tms.fee.modules.storage.processor.StorageBillImportLoadService.ProcessStatus;
import org.bsq.tms.fee.modules.reconciliation.service.ReconTriggerAppService;
import org.bsq.tms.fee.modules.storage.service.StorageBillRentWideService;
import org.bsq.tms.fee.modules.storage.service.StorageBillRentWideStagingService;
import org.bsq.tms.fee.modules.storage.service.StorageBillWideService;
import org.bsq.tms.fee.modules.storage.service.StorageBillWideStagingService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 导入状态更新服务：统一处理状态更新的事务逻辑
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class StorageBillImportStatusUpdateService {

    private final StorageBillWideStagingService billWideStagingService;
    private final StorageBillRentWideStagingService rentWideStagingService;
    private final StorageBillImportProcessService processService;
    private final ICommonTaskInfoService commonTaskInfoService;
    private final StorageBillWideService billWideService;
    private final StorageBillRentWideService rentWideService;
    private final StorageBillImportRecordService recordService;
    private final ReconTriggerAppService reconTriggerAppService;

    /**
     * 事务更新状态：中间表 + processService + commonTaskInfoService + 归档标记
     */
    @Transactional(rollbackFor = Exception.class, propagation = Propagation.REQUIRES_NEW)
    public void updateStatus(StorageBillImportRecord record, ProcessStatus stagingStatus,
                             StorageBillImportEnums.ProcessStatus processStatus, TaskStatusEnum taskStatus,
                             ErrorFileGenerator.ErrorFileInfo errorFileInfo, List<String> nonBlockingErrors) {
        Long recordId = record.getId();
        StorageBillImportEnums.Type importType = StorageBillImportEnums.Type.fromCode(record.getImportType());

        // 更新中间表状态
        if (importType == StorageBillImportEnums.Type.BILL) {
            billWideStagingService.updateDraftStatus(recordId, stagingStatus);
        } else if (importType == StorageBillImportEnums.Type.RENT) {
            rentWideStagingService.updateDraftStatus(recordId, stagingStatus);
        }

        // 更新processService状态
        String errorMessage = CollUtil.isEmpty(nonBlockingErrors) ? null : new JSONArray(nonBlockingErrors).toJSONString();
        processService.updateRecordStatus(recordId, processStatus.getCode(), errorMessage);

        // 更新commonTaskInfoService状态
        CommonTaskInfo commonTaskInfo = new CommonTaskInfo();
        commonTaskInfo.setId(record.getTaskId());
        commonTaskInfo.setStatus(taskStatus.code());
        if (errorFileInfo != null) {
            commonTaskInfo.setTargetPath(errorFileInfo.getFileKey());
            commonTaskInfo.setTargetFileName(errorFileInfo.getFileName());
        }
        if (errorMessage != null && taskStatus == TaskStatusEnum.FAILED) {
            commonTaskInfo.setReason(errorMessage);
        }
        commonTaskInfoService.updateByPrimaryKeySelective(commonTaskInfo);

        // 成功完成时标记相关记录为待归档
        if (taskStatus == TaskStatusEnum.COMPLETED
                && processStatus == StorageBillImportEnums.ProcessStatus.SUCCESS) {
            markRelatedRecordsAsPendingArchive(record);
            invalidatePreviousRecords(record);
        }
    }

    /**
     * 标记相关记录为待归档
     */
    public void markRelatedRecordsAsPendingArchive(StorageBillImportRecord record) {
        if (record == null || StrUtil.isBlank(record.getInvoiceNo()) || record.getId() == null) {
            return;
        }
        LambdaQueryWrapper<StorageBillImportRecord> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(StorageBillImportRecord::getInvoiceNo, record.getInvoiceNo())
                .eq(StorageBillImportRecord::getIsDeleted, 0);

        List<StorageBillImportRecord> relatedRecords = recordService.list(queryWrapper);
        if (CollUtil.isEmpty(relatedRecords)) {
            return;
        }
        Map<StorageBillImportEnums.Type, List<Long>> grouped = relatedRecords.stream()
                .filter(item -> item.getId() != null && StrUtil.isNotBlank(item.getImportType()))
                .collect(Collectors.groupingBy(
                        item -> StorageBillImportEnums.Type.fromCode(item.getImportType()),
                        Collectors.mapping(StorageBillImportRecord::getId, Collectors.toList())
                ));

        List<Long> billRecords = grouped.get(StorageBillImportEnums.Type.BILL);
        if (CollUtil.isNotEmpty(billRecords)) {
            // 1. 标记账单为待归档
            billWideService.markOldRecordsAsPendingArchive(billRecords);
            
            // 2. 查询对应的账单ID列表
            List<Long> billIds = billWideService.queryBillIdsByRecordIds(billRecords);
            
            // 3. 调用对账归档服务，归档对应的账单对账记录
            if (CollUtil.isNotEmpty(billIds)) {
                reconTriggerAppService.markBillForArchive(billIds);
                log.info("已调用对账归档服务 | recordIdCount={}, billIdCount={}", 
                        billRecords.size(), billIds.size());
            }
        }

        List<Long> rentRecords = grouped.get(StorageBillImportEnums.Type.RENT);
        if (CollUtil.isNotEmpty(rentRecords)) {
            rentWideService.markOldRecordsAsPendingArchive(rentRecords);
        }
    }

    /**
     * 成功后将同 invoiceNo 的旧记录标记为无效
     */
    private void invalidatePreviousRecords(StorageBillImportRecord record) {
        if (record == null || record.getId() == null || StrUtil.isBlank(record.getInvoiceNo())) {
            return;
        }
        String invoiceNo = record.getInvoiceNo().trim();
        if (invoiceNo.isEmpty()) {
            return;
        }

        LambdaUpdateWrapper<StorageBillImportRecord> updateWrapper = new LambdaUpdateWrapper<StorageBillImportRecord>()
                .eq(StorageBillImportRecord::getInvoiceNo, invoiceNo)
                .eq(StorageBillImportRecord::getIsDeleted, 0)
                .eq(StorageBillImportRecord::getStatus, StorageBillImportEnums.Status.VALID.getCode())
                .ne(StorageBillImportRecord::getId, record.getId())
                .set(StorageBillImportRecord::getStatus, StorageBillImportEnums.Status.INVALID.getCode());

        boolean updated = recordService.update(updateWrapper);
        if (updated) {
            log.info("导入成功，已将历史记录置为无效 | invoiceNo={}, currentRecordId={}", invoiceNo, record.getId());
        }
    }
}
