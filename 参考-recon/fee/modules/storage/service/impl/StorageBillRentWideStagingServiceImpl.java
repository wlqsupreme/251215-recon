package org.bsq.tms.fee.modules.storage.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.fee.common.enums.ArchiveStatusEnum;
import org.bsq.tms.fee.modules.storage.domain.entity.StorageBillRentWide;
import org.bsq.tms.fee.modules.storage.domain.entity.StorageBillRentWideStaging;
import org.bsq.tms.fee.modules.storage.mapper.StorageBillRentWideStagingMapper;
import org.bsq.tms.fee.modules.storage.processor.StorageBillImportLoadService;
import org.bsq.tms.fee.modules.storage.service.StorageBillRentWideService;
import org.bsq.tms.fee.modules.storage.service.StorageBillRentWideStagingService;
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
 * @description 针对表【storage_bill_rent_staging(仓储租金中间表)】的数据库操作Service实现
 * @createDate 2025-11-26 20:34:04
 */
@Slf4j
@Service
public class StorageBillRentWideStagingServiceImpl extends ServiceImpl<StorageBillRentWideStagingMapper, StorageBillRentWideStaging>
        implements StorageBillRentWideStagingService {

    private final StorageBillRentWideService rentWideService;

    public StorageBillRentWideStagingServiceImpl(StorageBillRentWideService rentWideService) {
        this.rentWideService = rentWideService;
    }

    @Override
    public void updatePendingStatusByRecordId(Long recordId, String status) {
        LambdaUpdateWrapper<StorageBillRentWideStaging> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(StorageBillRentWideStaging::getRecordId, recordId)
                .eq(StorageBillRentWideStaging::getProcessStatus, StorageBillImportLoadService.ProcessStatus.PENDING.name())
                .set(StorageBillRentWideStaging::getProcessStatus, status);
        this.update(updateWrapper);
    }

    @Override
    @Transactional(rollbackFor = Exception.class, propagation = Propagation.REQUIRES_NEW)
    public int migrateBatch(List<StorageBillRentWideStaging> stagingList) {
        if (CollUtil.isEmpty(stagingList)) {
            return 0;
        }

        // 批量转换并保存
        List<StorageBillRentWide> finalList = new ArrayList<>();
        List<Long> stagingIds = new ArrayList<>();
        for (StorageBillRentWideStaging staging : stagingList) {
            StorageBillRentWide entity = new StorageBillRentWide();
            BeanUtil.copyProperties(staging, entity);
            entity.setId(null);
            entity.setArchiveStatus(ArchiveStatusEnum.NORMAL.getCode());
            finalList.add(entity);
            stagingIds.add(staging.getId());
        }
        rentWideService.saveBatch(finalList);

        // 更新当前批次的状态为已迁移
        LambdaUpdateWrapper<StorageBillRentWideStaging> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.in(StorageBillRentWideStaging::getId, stagingIds)
                .set(StorageBillRentWideStaging::getProcessStatus, StorageBillImportLoadService.ProcessStatus.MIGRATED.name());
        this.update(updateWrapper);

        return finalList.size();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void markOldRecordsAsAbandoned(Long recordId) {
        long startTime = System.currentTimeMillis();
        int batchSize = 5000; // 每批更新5000条记录
        int totalUpdated = 0;
        
        // 分批更新，避免一次性锁定大量记录
        while (true) {
            // 先查询出当前批次需要更新的记录ID（使用LIMIT限制）
            LambdaQueryWrapper<StorageBillRentWideStaging> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.select(StorageBillRentWideStaging::getId)
                    .eq(StorageBillRentWideStaging::getRecordId, recordId)
                    .in(StorageBillRentWideStaging::getProcessStatus,
                            Arrays.asList(
                                    StorageBillImportLoadService.ProcessStatus.PENDING.name(),
                                    StorageBillImportLoadService.ProcessStatus.DRAFT.name()
                            ))
                    .last("LIMIT " + batchSize);
            List<StorageBillRentWideStaging> recordsToUpdate = this.list(queryWrapper);
            
            if (CollUtil.isEmpty(recordsToUpdate)) {
                break; // 没有更多记录需要更新
            }
            
            // 提取ID列表
            List<Long> ids = recordsToUpdate.stream()
                    .map(StorageBillRentWideStaging::getId)
                    .collect(Collectors.toList());
            
            // 批量更新当前批次的记录
            LambdaUpdateWrapper<StorageBillRentWideStaging> updateWrapper = new LambdaUpdateWrapper<>();
            updateWrapper.in(StorageBillRentWideStaging::getId, ids)
                    .set(StorageBillRentWideStaging::getProcessStatus,
                            StorageBillImportLoadService.ProcessStatus.ABANDONED.name());
            int updated = this.update(updateWrapper) ? ids.size() : 0;
            totalUpdated += updated;
            
            if (updated < batchSize) {
                // 如果更新的记录数少于批次大小，说明已经是最后一批
                break;
            }
        }
        
        if (totalUpdated > 0) {
            log.info("标记旧记录为ABANDONED完成 | recordId={}, totalUpdated={}, duration={}ms",
                    recordId, totalUpdated, System.currentTimeMillis() - startTime);
        }
    }

    @Override
    public void updateDraftStatus(Long recordId, StorageBillImportLoadService.ProcessStatus targetStatus) {
        LambdaUpdateWrapper<StorageBillRentWideStaging> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(StorageBillRentWideStaging::getRecordId, recordId)
                .eq(StorageBillRentWideStaging::getProcessStatus, StorageBillImportLoadService.ProcessStatus.DRAFT.name())
                .set(StorageBillRentWideStaging::getProcessStatus, targetStatus.name());
        this.update(updateWrapper);
    }

    @Override
    public List<Long> findPendingRecordIds(int limit) {
        int pageSize = Math.max(limit, 1);
        LambdaQueryWrapper<StorageBillRentWideStaging> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.select(StorageBillRentWideStaging::getRecordId)
                .eq(StorageBillRentWideStaging::getProcessStatus, StorageBillImportLoadService.ProcessStatus.PENDING.name())
                .isNotNull(StorageBillRentWideStaging::getRecordId)
                .groupBy(StorageBillRentWideStaging::getRecordId);
        List<Object> rawList = this.listObjs(queryWrapper);
        if (CollUtil.isEmpty(rawList)) {
            return new ArrayList<>();
        }
        return rawList.stream()
                .map(item -> {
                    if (item instanceof Long) {
                        return (Long) item;
                    }
                    if (item instanceof StorageBillRentWideStaging) {
                        return ((StorageBillRentWideStaging) item).getRecordId();
                    }
                    return null;
                })
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
    }

    /**
     * 在独立事务中批量插入数据，确保立即提交
     * 用于导入流程，确保每批数据立即提交，后续状态更新时可以查询到
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public boolean saveBatchInNewTransaction(List<StorageBillRentWideStaging> list) {
        return this.saveBatch(list);
    }
}

