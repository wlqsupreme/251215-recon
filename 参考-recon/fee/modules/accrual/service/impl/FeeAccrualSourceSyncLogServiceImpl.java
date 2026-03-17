package org.bsq.tms.fee.modules.accrual.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.fee.modules.accrual.domain.entity.FeeAccrualSourceSyncLog;
import org.bsq.tms.fee.modules.accrual.mapper.FeeAccrualSourceSyncLogMapper;
import org.bsq.tms.fee.modules.accrual.service.IFeeAccrualSourceSyncLogService;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 费用计提上游同步日志 Service实现类
 *
 * @author tms
 * @since 2025-11-25
 */
@Slf4j
@Service
public class FeeAccrualSourceSyncLogServiceImpl 
        extends ServiceImpl<FeeAccrualSourceSyncLogMapper, FeeAccrualSourceSyncLog>
        implements IFeeAccrualSourceSyncLogService {

    @Override
    public FeeAccrualSourceSyncLog getBySourceTypeAndBizDate(String sourceType, LocalDate bizDate) {
        LambdaQueryWrapper<FeeAccrualSourceSyncLog> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(FeeAccrualSourceSyncLog::getSourceType, sourceType)
               .eq(FeeAccrualSourceSyncLog::getBizDate, bizDate)
               .orderByDesc(FeeAccrualSourceSyncLog::getCreatedTime)
               .last("LIMIT 1");
        return this.getOne(wrapper);
    }

    @Override
    public List<FeeAccrualSourceSyncLog> listByStatus(String status) {
        LambdaQueryWrapper<FeeAccrualSourceSyncLog> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(FeeAccrualSourceSyncLog::getStatus, status)
               .orderByDesc(FeeAccrualSourceSyncLog::getCreatedTime);
        return this.list(wrapper);
    }

    @Override
    public boolean updateStatus(Long id, String status) {
        LambdaUpdateWrapper<FeeAccrualSourceSyncLog> wrapper = new LambdaUpdateWrapper<>();
        wrapper.eq(FeeAccrualSourceSyncLog::getId, id)
               .set(FeeAccrualSourceSyncLog::getStatus, status)
               .set(FeeAccrualSourceSyncLog::getUpdatedTime, LocalDateTime.now());
        return this.update(wrapper);
    }

    @Override
    public boolean markAsReady(Long id, Integer actualCount) {
        LambdaUpdateWrapper<FeeAccrualSourceSyncLog> wrapper = new LambdaUpdateWrapper<>();
        wrapper.eq(FeeAccrualSourceSyncLog::getId, id)
               .set(FeeAccrualSourceSyncLog::getStatus, "READY")
               .set(FeeAccrualSourceSyncLog::getActualCount, actualCount)
               .set(FeeAccrualSourceSyncLog::getReadyTime, LocalDateTime.now())
               .set(FeeAccrualSourceSyncLog::getUpdatedTime, LocalDateTime.now());
        return this.update(wrapper);
    }
}

