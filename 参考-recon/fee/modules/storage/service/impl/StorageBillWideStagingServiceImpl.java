package org.bsq.tms.fee.modules.storage.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.fee.common.enums.ArchiveStatusEnum;
import org.bsq.tms.fee.modules.reconciliation.domain.dto.ReconTaskMessage;
import org.bsq.tms.fee.modules.reconciliation.service.ReconTriggerAppService;
import org.bsq.tms.fee.modules.storage.domain.entity.StorageBillWide;
import org.bsq.tms.fee.modules.storage.domain.entity.StorageBillWideStaging;
import org.bsq.tms.fee.modules.storage.mapper.StorageBillWideStagingMapper;
import org.bsq.tms.fee.modules.storage.processor.StorageBillImportLoadService;
import org.bsq.tms.fee.modules.storage.service.StorageBillWideService;
import org.bsq.tms.fee.modules.storage.service.StorageBillWideStagingService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * @author linyinghao
 * @description 针对表【storage_bill_wide_staging(统一账单中间表)】的数据库操作Service实现
 * @createDate 2025-11-26 20:34:04
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class StorageBillWideStagingServiceImpl extends ServiceImpl<StorageBillWideStagingMapper, StorageBillWideStaging>
        implements StorageBillWideStagingService {

    private final StorageBillWideService billWideService;
    private final ReconTriggerAppService reconTriggerAppService;

    /**
     * 在独立事务中批量插入数据，确保立即提交
     * 用于导入流程，确保每批数据立即提交，后续状态更新时可以查询到
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public boolean saveBatchInNewTransaction(List<StorageBillWideStaging> list) {
        return this.saveBatch(list);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updatePendingStatusByRecordId(Long recordId, String status) {
        LambdaUpdateWrapper<StorageBillWideStaging> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(StorageBillWideStaging::getRecordId, recordId)
                .eq(StorageBillWideStaging::getProcessStatus, StorageBillImportLoadService.ProcessStatus.PENDING.name())
                .set(StorageBillWideStaging::getProcessStatus, status);
        this.update(updateWrapper);
    }

    @Override
    @Transactional(rollbackFor = Exception.class, propagation = Propagation.REQUIRES_NEW)
    public List<Long> migrateBatch(List<StorageBillWideStaging> stagingList) {
        if (CollUtil.isEmpty(stagingList)) {
            return new ArrayList<>();
        }

        try {
            // 批量转换并保存
            List<StorageBillWide> finalList = new ArrayList<>();
            List<Long> stagingIds = new ArrayList<>();
            for (StorageBillWideStaging staging : stagingList) {
                StorageBillWide entity = new StorageBillWide();
                BeanUtil.copyProperties(staging, entity);
                entity.setId(null);
                entity.setArchiveStatus(ArchiveStatusEnum.NORMAL.getCode());
                finalList.add(entity);
                stagingIds.add(staging.getId());
            }
            billWideService.saveBatch(finalList);

            // 更新当前批次的状态为已迁移
            List<List<Long>> partitions = partitionIds(stagingIds, 100);
            for (List<Long> partition : partitions) {
                LambdaUpdateWrapper<StorageBillWideStaging> updateWrapper = new LambdaUpdateWrapper<>();
                updateWrapper.in(StorageBillWideStaging::getId, partition)
                        .set(StorageBillWideStaging::getProcessStatus, StorageBillImportLoadService.ProcessStatus.MIGRATED.name());
                this.update(updateWrapper);
            }

            // 返回新创建的账单ID列表
            return finalList.stream()
                    .map(StorageBillWide::getId)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toList());
        } catch (Exception e) {
            log.error("批量迁移失败 | stagingListSize={}, error={}", stagingList.size(), e.getMessage(), e);
            throw new RuntimeException("批量迁移失败: " + e.getMessage(), e);
        }
    }
    

    @Override
    public void markOldRecordsAsAbandoned(Long recordId) {
        long startTime = System.currentTimeMillis();
        int batchSize = 1000; // 每批更新1000条记录，缩短事务时间
        int totalUpdated = 0;
        int batchCount = 0;
        final int maxBatchLoops = 5000; // 同一recordId最多处理500万条记录，防止死循环
        
        // 分批更新，避免一次性更新大量记录导致大事务
        // 每批的查询和更新在同一个事务中，避免事务可见性问题
        while (true) {
            int updated = markOldRecordsAsAbandonedBatch(recordId, batchSize);
            totalUpdated += updated;
            if (updated > 0) {
                batchCount++;
            }
            
            if (updated == 0) {
                // 没有更多记录需要更新
                break;
            }

            if (batchCount >= maxBatchLoops) {
                log.warn("标记旧记录为ABANDONED达到最大批次数，可能仍有剩余 | recordId={}, totalUpdated={}", recordId, totalUpdated);
                break;
            }
            
            // if (updated < batchSize) {
            //     // 如果更新的记录数少于批次大小，说明已经是最后一批
            //     break;
            // }
        }
        
        if (totalUpdated > 0) {
            log.info("标记旧记录为ABANDONED完成 | recordId={}, totalUpdated={}, duration={}ms",
                    recordId, totalUpdated, System.currentTimeMillis() - startTime);
        }
    }
    
    /**
     * 在独立事务中批量标记旧记录为ABANDONED（查询+更新在同一事务中）
     * 使用REQUIRES_NEW确保在独立事务中执行
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public int markOldRecordsAsAbandonedBatch(Long recordId, int batchSize) {
        // 先查询出当前批次需要更新的记录ID（在同一事务中查询，确保可见性）
        LambdaQueryWrapper<StorageBillWideStaging> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.select(StorageBillWideStaging::getId)
                .eq(StorageBillWideStaging::getRecordId, recordId)
                .in(StorageBillWideStaging::getProcessStatus,
                        Arrays.asList(
                                StorageBillImportLoadService.ProcessStatus.PENDING.name(),
                                StorageBillImportLoadService.ProcessStatus.DRAFT.name()
                        ))
                .last("LIMIT " + batchSize);
        List<StorageBillWideStaging> recordsToUpdate = this.list(queryWrapper);
        
        if (CollUtil.isEmpty(recordsToUpdate)) {
            return 0;
        }
        
        // 提取ID列表
        List<Long> ids = recordsToUpdate.stream()
                .map(StorageBillWideStaging::getId)
                .collect(Collectors.toList());
        
        // 在同一事务中更新
        LambdaUpdateWrapper<StorageBillWideStaging> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.in(StorageBillWideStaging::getId, ids)
                .set(StorageBillWideStaging::getProcessStatus,
                        StorageBillImportLoadService.ProcessStatus.ABANDONED.name());
        boolean success = this.update(updateWrapper);
        return success ? ids.size() : 0;
    }

    /**
     * 在独立事务中批量更新记录状态为ABANDONED
     * 使用REQUIRES_NEW确保每批更新在独立事务中执行，缩短事务时间
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public int updateBatchInNewTransaction(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            return 0;
        }
        LambdaUpdateWrapper<StorageBillWideStaging> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.in(StorageBillWideStaging::getId, ids)
                .set(StorageBillWideStaging::getProcessStatus,
                        StorageBillImportLoadService.ProcessStatus.ABANDONED.name());
        boolean success = this.update(updateWrapper);
        return success ? ids.size() : 0;
    }

    @Override
    public void updateDraftStatus(Long recordId, StorageBillImportLoadService.ProcessStatus targetStatus) {
        int batchSize = 1000; // 每批更新1000条记录，避免大事务
        int totalUpdated = 0;
        int batchCount = 0;
        final int maxBatchLoops = 5000; // 同一recordId最多处理500万条记录，防止死循环
        
        // 分批更新，避免一次性更新大量记录导致大事务
        // 每批的查询和更新在同一个事务中，避免事务可见性问题
        while (true) {
            int updated = updateDraftStatusBatch(recordId, targetStatus, batchSize);
            totalUpdated += updated;
            if (updated > 0) {
                batchCount++;
            }
            
            if (updated == 0) {
                // 没有更多记录需要更新
                break;
            }

            if (batchCount >= maxBatchLoops) {
                log.warn("更新DRAFT状态达到最大批次数，可能仍有剩余 | recordId={}, targetStatus={}, totalUpdated={}",
                        recordId, targetStatus.name(), totalUpdated);
                break;
            }
            
            // if (updated < batchSize) {
            //     // 如果更新的记录数少于批次大小，说明已经是最后一批
            //     break;
            // }
        }
        
        if (totalUpdated > 0) {
            log.debug("更新DRAFT状态完成 | recordId={}, targetStatus={}, totalUpdated={}", 
                    recordId, targetStatus.name(), totalUpdated);
        }
    }
    
    /**
     * 在独立事务中批量更新DRAFT状态记录（查询+更新在同一事务中）
     * 使用REQUIRES_NEW确保在独立事务中执行，因为数据插入已经提交
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public int updateDraftStatusBatch(Long recordId, StorageBillImportLoadService.ProcessStatus targetStatus, int batchSize) {
        // 先查询出当前批次需要更新的记录ID（在同一事务中查询，确保可见性）
        LambdaQueryWrapper<StorageBillWideStaging> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.select(StorageBillWideStaging::getId)
                .eq(StorageBillWideStaging::getRecordId, recordId)
                .eq(StorageBillWideStaging::getProcessStatus, StorageBillImportLoadService.ProcessStatus.DRAFT.name())
                .last("LIMIT " + batchSize);
        List<StorageBillWideStaging> recordsToUpdate = this.list(queryWrapper);
        
        if (CollUtil.isEmpty(recordsToUpdate)) {
            return 0;
        }
        
        // 提取ID列表
        List<Long> ids = recordsToUpdate.stream()
                .map(StorageBillWideStaging::getId)
                .collect(Collectors.toList());
        
        // 在同一事务中更新（使用ID列表更新，避免状态变化导致的问题）
        LambdaUpdateWrapper<StorageBillWideStaging> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.in(StorageBillWideStaging::getId, ids)
                .eq(StorageBillWideStaging::getProcessStatus, StorageBillImportLoadService.ProcessStatus.DRAFT.name())
                .set(StorageBillWideStaging::getProcessStatus, targetStatus.name());
        boolean success = this.update(updateWrapper);
        return success ? ids.size() : 0;
    }

    /**
     * 在独立事务中批量更新DRAFT状态记录
     * 使用REQUIRES_NEW确保每批更新在独立事务中执行，缩短事务时间
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public int updateDraftStatusBatchInNewTransaction(List<Long> ids, StorageBillImportLoadService.ProcessStatus targetStatus) {
        if (CollUtil.isEmpty(ids)) {
            return 0;
        }
        LambdaUpdateWrapper<StorageBillWideStaging> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.in(StorageBillWideStaging::getId, ids)
                .eq(StorageBillWideStaging::getProcessStatus, StorageBillImportLoadService.ProcessStatus.DRAFT.name())
                .set(StorageBillWideStaging::getProcessStatus, targetStatus.name());
        boolean success = this.update(updateWrapper);
        return success ? ids.size() : 0;
    }

    @Override
    public List<Long> findPendingRecordIds(int limit) {
        int pageSize = Math.max(limit, 1);
        LambdaQueryWrapper<StorageBillWideStaging> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.select(StorageBillWideStaging::getRecordId)
                .eq(StorageBillWideStaging::getProcessStatus, StorageBillImportLoadService.ProcessStatus.PENDING.name())
                .isNotNull(StorageBillWideStaging::getRecordId)
                .groupBy(StorageBillWideStaging::getRecordId);
        List<Object> rawList = this.listObjs(queryWrapper);
        if (CollUtil.isEmpty(rawList)) {
            return new ArrayList<>();
        }
        return rawList.stream()
                .map(item -> {
                    if (item instanceof Long) {
                        return (Long) item;
                    }
                    if (item instanceof StorageBillWideStaging) {
                        return ((StorageBillWideStaging) item).getRecordId();
                    }
                    return null;
                })
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
    }

    private List<List<Long>> partitionIds(List<Long> ids, int size) {
        List<List<Long>> partitions = new ArrayList<>();
        for (int i = 0; i < ids.size(); i += size) {
            partitions.add(ids.subList(i, Math.min(i + size, ids.size())));
        }
        return partitions;
    }
}

