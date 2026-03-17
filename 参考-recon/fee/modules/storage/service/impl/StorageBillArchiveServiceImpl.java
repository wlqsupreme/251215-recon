package org.bsq.tms.fee.modules.storage.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.fee.common.enums.ArchiveStatusEnum;
import org.bsq.tms.fee.modules.reconciliation.service.ReconTriggerAppService;
import org.bsq.tms.fee.modules.storage.domain.entity.StorageBillRentWide;
import org.bsq.tms.fee.modules.storage.domain.entity.StorageBillRentWideArchive;
import org.bsq.tms.fee.modules.storage.domain.entity.StorageBillWide;
import org.bsq.tms.fee.modules.storage.domain.entity.StorageBillWideArchive;
import org.bsq.tms.fee.modules.storage.exception.StorageArchiveException;
import org.bsq.tms.fee.modules.storage.service.StorageBillArchiveService;
import org.bsq.tms.fee.modules.storage.service.StorageBillWideArchiveService;
import org.bsq.tms.fee.modules.storage.service.StorageBillRentWideArchiveService;
import org.bsq.tms.fee.modules.storage.service.StorageBillRentWideService;
import org.bsq.tms.fee.modules.storage.service.StorageBillWideService;
import org.bsq.tms.fee.modules.reconciliation.processor.ReconResultWriter;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class StorageBillArchiveServiceImpl implements StorageBillArchiveService {

    private final StorageBillWideService billWideService;
    private final StorageBillWideArchiveService billWideArchiveService;
    private final StorageBillRentWideService rentWideService;
    private final StorageBillRentWideArchiveService rentWideArchiveService;
    private final ReconTriggerAppService reconTriggerAppService;

    private static final int BATCH_SIZE = 1000;
    private static final String ARCHIVE_REASON_DUPLICATE = "DUPLICATE_BATCH";

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public Integer archiveBillWideBatch(List<StorageBillWide> pendingRecords, String archiveBatchId, Date archiveTime) {
        try {
            List<StorageBillWideArchive> archiveRecords = pendingRecords.stream()
                    .map(r -> convertToBillWideArchive(r, archiveBatchId, archiveTime))
                    .toList();
            billWideArchiveService.saveBatch(archiveRecords, BATCH_SIZE);
            List<Long> ids = pendingRecords.stream().map(StorageBillWide::getId).toList();
            boolean removed = billWideService.removeByIds(ids);
            if (!removed) {
                throw new IllegalStateException("storage_bill_wide 删除失败，ids=" + ids.size());
            }
            // 调用对账归档，对账归档失败会导致整个事务回滚
            reconTriggerAppService.markBillForArchive(ids);
            return pendingRecords.size();
        } catch (Exception e) {
            log.error("账单归档批次处理异常", e);
            throw new StorageArchiveException("账单归档批次处理异常", e);
        }
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public Integer archiveRentWideBatch(List<StorageBillRentWide> pendingRecords, String archiveBatchId, Date archiveTime) {
        try {
            List<StorageBillRentWideArchive> archiveRecords = pendingRecords.stream()
                    .map(r -> convertToRentWideArchive(r, archiveBatchId, archiveTime))
                    .toList();
            rentWideArchiveService.saveBatch(archiveRecords, BATCH_SIZE);
            List<Long> ids = pendingRecords.stream().map(StorageBillRentWide::getId).toList();
            boolean removed = rentWideService.removeByIds(ids);
            if (!removed) {
                throw new IllegalStateException("storage_bill_rent_wide 删除失败，ids=" + ids.size());
            }
            return pendingRecords.size();
        } catch (Exception e) {
            log.error("仓租归档批次处理异常", e);
            throw new StorageArchiveException("仓租归档批次处理异常", e);
        }
    }

    private StorageBillWideArchive convertToBillWideArchive(StorageBillWide source,
                                                           String archiveBatchId, Date archiveTime) {
        StorageBillWideArchive archive = new StorageBillWideArchive();
        archive.setOriginalId(source.getId());
        archive.setArchiveBatchId(archiveBatchId);
        archive.setArchiveReason(ARCHIVE_REASON_DUPLICATE);
        archive.setArchiveTime(archiveTime);
        archive.setArchiveStatus(ArchiveStatusEnum.ARCHIVED.getCode());
        BeanUtils.copyProperties(source, archive, 
                "id", "originalId", "archiveBatchId", "archiveReason", 
                "archiveTime", "archiveStatus", "businessKey");
        archive.setBusinessKey(buildBusinessKey(source));
        return archive;
    }

    private StorageBillRentWideArchive convertToRentWideArchive(StorageBillRentWide source,
                                                                 String archiveBatchId, Date archiveTime) {
        StorageBillRentWideArchive archive = new StorageBillRentWideArchive();
        archive.setOriginalId(source.getId());
        archive.setArchiveBatchId(archiveBatchId);
        archive.setArchiveReason(ARCHIVE_REASON_DUPLICATE);
        archive.setArchiveTime(archiveTime);
        archive.setArchiveStatus(ArchiveStatusEnum.ARCHIVED.getCode());
        BeanUtils.copyProperties(source, archive,
                "id", "originalId", "archiveBatchId", "archiveReason",
                "archiveTime", "archiveStatus", "businessKey");
        archive.setBusinessKey(buildBusinessKey(source));
        return archive;
    }

    private String buildBusinessKey(StorageBillWide source) {
        return String.format("%s|%s|%s|%s|%s",
                source.getMonth() != null ? source.getMonth() : "",
                source.getVendorName() != null ? source.getVendorName() : "",
                source.getSheetName() != null ? source.getSheetName() : "",
                source.getRecordId() != null ? source.getRecordId() : "",
                source.getExcelRowNumber() != null ? source.getExcelRowNumber() : "");
    }

    private String buildBusinessKey(StorageBillRentWide source) {
        return String.format("%s|%s|%s|%s|%s",
                source.getMonth() != null ? source.getMonth() : "",
                source.getVendorName() != null ? source.getVendorName() : "",
                source.getSheetName() != null ? source.getSheetName() : "",
                source.getRecordId() != null ? source.getRecordId() : "",
                source.getExcelRowNumber() != null ? source.getExcelRowNumber() : "");
    }
}

