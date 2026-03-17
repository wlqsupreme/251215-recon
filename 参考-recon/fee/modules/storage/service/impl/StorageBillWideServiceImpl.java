package org.bsq.tms.fee.modules.storage.service.impl;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.fee.common.enums.ArchiveStatusEnum;
import org.bsq.tms.fee.modules.storage.domain.entity.StorageBillWide;
import org.bsq.tms.fee.modules.storage.mapper.StorageBillWideMapper;
import org.bsq.tms.fee.modules.storage.service.StorageBillWideService;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * @author linyinghao
 * @description 针对表【storage_bill_wide(统一账单宽表)】的数据库操作Service实现
 * @createDate 2025-10-10 17:41:44
 */
@Slf4j
@Service
public class StorageBillWideServiceImpl extends ServiceImpl<StorageBillWideMapper, StorageBillWide>
        implements StorageBillWideService {

    @Override
    public void markOldRecordsAsPendingArchive(List<Long> recordIds) {
        if (CollUtil.isEmpty(recordIds)) {
            return;
        }
        try {
            LambdaUpdateWrapper<StorageBillWide> updateWrapper = new LambdaUpdateWrapper<>();
            updateWrapper.in(StorageBillWide::getRecordId, recordIds)
                    .set(StorageBillWide::getArchiveStatus, ArchiveStatusEnum.PENDING_ARCHIVE.getCode());

            // 更新账单归档状态
            this.update(updateWrapper);
            log.info("已标记旧记录为待归档 | recordIdCount={}", recordIds.size());
        } catch (Exception e) {
            log.warn("标记旧记录为待归档失败 | error={}", e.getMessage(), e);
        }
    }

    /**
     * 根据recordId列表查询对应的账单ID列表
     * @param recordIds 记录ID列表
     * @return 账单ID列表
     */
    public List<Long> queryBillIdsByRecordIds(List<Long> recordIds) {
        if (CollUtil.isEmpty(recordIds)) {
            return List.of();
        }
        LambdaQueryWrapper<StorageBillWide> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.in(StorageBillWide::getRecordId, recordIds)
                .select(StorageBillWide::getId);
        List<StorageBillWide> bills = this.list(queryWrapper);
        if (CollUtil.isEmpty(bills)) {
            return List.of();
        }
        return bills.stream()
                .map(StorageBillWide::getId)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
    }

    @Override
    public void updateReconciledFlag(Long billId, Integer status) {
        if (billId == null || status == null) {
            return;
        }
        Date now = new Date();
        LambdaUpdateWrapper<StorageBillWide> wrapper = new LambdaUpdateWrapper<>();
        wrapper.eq(StorageBillWide::getId, billId)
                .set(StorageBillWide::getReconciledFlag, status)
                .set(StorageBillWide::getReconciledTime, now);
        this.update(wrapper);
    }
}




