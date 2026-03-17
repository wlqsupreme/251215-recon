package org.bsq.tms.fee.modules.storage.processor;

import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.fee.common.enums.StorageBillImportEnums;
import org.bsq.tms.fee.modules.storage.domain.entity.StorageBillImportRecord;
import org.bsq.tms.fee.modules.storage.domain.entity.StorageBillRentWideStaging;
import org.bsq.tms.fee.modules.storage.domain.entity.StorageBillWideStaging;
import org.bsq.tms.fee.modules.storage.service.StorageBillRentWideStagingService;
import org.bsq.tms.fee.modules.storage.service.StorageBillWideStagingService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.function.Function;

@Slf4j
@Component
public class StorageBillImportLoadService {

    private static final String LOG_PREFIX = "[ETL]";

    @Autowired
    private StorageBillWideStagingService billWideStagingService;
    @Autowired
    private StorageBillRentWideStagingService rentWideStagingService;

    /**
     * 加载数据块到中间表（staging表）
     * 不使用事务，因为这是中间表，后续迁移到正式表时才会使用完整事务
     */
    public int loadChunk(List<?> transformedData, StorageBillImportRecord record) {
        return doLoad(transformedData, record);
    }

    private int doLoad(List<?> transformedData, StorageBillImportRecord record) {
        Long importId = record.getId();
        long startTime = System.currentTimeMillis();

        if (transformedData == null || transformedData.isEmpty()) {
            return 0;
        }

        try {
            StorageBillImportEnums.Type importType = StorageBillImportEnums.Type.fromCode(record.getImportType());
            int successCount;

            if (StorageBillImportEnums.Type.BILL == importType) {
                // 直接使用中间表实体，无需转换
                @SuppressWarnings("unchecked")
                List<StorageBillWideStaging> stagingList = (List<StorageBillWideStaging>) transformedData;
                successCount = batchInsert(importId, stagingList,
                        list -> billWideStagingService.saveBatchInNewTransaction(list));
            } else if (StorageBillImportEnums.Type.RENT == importType) {
                // 直接使用中间表实体，无需转换
                @SuppressWarnings("unchecked")
                List<StorageBillRentWideStaging> stagingList = (List<StorageBillRentWideStaging>) transformedData;
                successCount = batchInsert(importId, stagingList,
                        list -> rentWideStagingService.saveBatchInNewTransaction(list));
            } else {
                log.warn("{} 未知导入类型 | type={}", logPrefix(importId, "LOAD"), record.getImportType());
                return 0;
            }

            log.info("{} Load耗时 | duration={}ms",
                    logPrefix(importId, "LOAD"),
                    System.currentTimeMillis() - startTime);

            return successCount;

        } catch (Exception e) {
            log.error("{} Load失败 | error={}",
                    logPrefix(importId, "LOAD"), e.getMessage(), e);
            throw new RuntimeException("数据加载失败: " + e.getMessage(), e);
        }
    }

    /**
     * 批量插入数据到中间表
     * 每个批次在独立事务中执行并立即提交，确保数据已提交后再更新状态
     * 单个批次失败不影响其他批次，继续处理后续数据
     */
    private <T> int batchInsert(Long importId, List<T> dataList,
                                Function<List<T>, Boolean> insertFunc) {
        if (dataList == null || dataList.isEmpty()) return 0;

        int batchSize = 100;  // 减少批次大小，降低锁等待超时风险
        int successCount = 0;

        for (int i = 0; i < dataList.size(); i += batchSize) {
            int batchIndex = i / batchSize + 1;
            int end = Math.min(i + batchSize, dataList.size());
            List<T> batch = dataList.subList(i, end);

            try {
                // 每个批次在独立事务中执行并立即提交（通过 saveBatchInNewTransaction）
                // 这样在后续 updateStatus 时，数据已经提交，可以查询到
                if (insertFunc.apply(batch)) {
                    successCount += batch.size();
                    log.debug("{} 批次{} | rows={}", logPrefix(importId, "LOAD"), batchIndex, batch.size());
                }
            } catch (Exception e) {
                log.error("{} 批次{}失败 | rows={}, error={}",
                        logPrefix(importId, "LOAD"), batchIndex, batch.size(), e.getMessage(), e);
            }
        }

        log.info("{} 批量插入 | total={}, success={}, failed={}",
                logPrefix(importId, "LOAD"), dataList.size(), successCount, dataList.size() - successCount);

        return successCount;
    }


    public enum ProcessStatus {
        DRAFT,      // 草稿（ETL处理中，未完成）
        PENDING,    // 待处理（ETL完成，等待迁移）
        MIGRATED,   // 已迁移（迁移完成）
        FAILED,     // 失败（ETL失败或迁移失败）
        ABANDONED   // 废弃（被新导入覆盖的旧记录）
    }

    private String logPrefix(Long recordId, String phase) {
        return String.format("%s [recordId:%d] [%s]", LOG_PREFIX, recordId, phase);
    }
}

