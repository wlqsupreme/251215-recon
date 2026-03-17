package org.bsq.tms.fee.modules.accrual.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.fee.modules.accrual.domain.entity.FeeAccrualTaskLog;
import org.bsq.tms.fee.modules.accrual.enums.SourceTypeEnum;
import org.bsq.tms.fee.modules.accrual.enums.TaskStatusEnum;
import org.bsq.tms.fee.modules.accrual.enums.TriggerModeEnum;
import org.bsq.tms.fee.modules.accrual.mapper.FeeAccrualTaskLogMapper;
import org.bsq.tms.fee.modules.accrual.service.IFeeAccrualTaskLogService;
import org.springframework.stereotype.Service;

import java.time.LocalDate;

/**
 * 费用计提任务日志表 Service实现
 */
@Slf4j
@Service
public class FeeAccrualTaskLogServiceImpl extends ServiceImpl<FeeAccrualTaskLogMapper, FeeAccrualTaskLog>
        implements IFeeAccrualTaskLogService {

    @Override
    public boolean hasRunningTask(SourceTypeEnum sourceType, TriggerModeEnum triggerMode, LocalDate billingDate, String warehouseCode) {
        LambdaQueryWrapper<FeeAccrualTaskLog> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(FeeAccrualTaskLog::getJobType, sourceType.getCode())
                .eq(FeeAccrualTaskLog::getTriggerMode, triggerMode.getCode())
                .eq(FeeAccrualTaskLog::getStatus, TaskStatusEnum.RUNNING.getCode())
                .like(FeeAccrualTaskLog::getScopeJson, billingDate.toString());

        if (warehouseCode != null && !warehouseCode.isEmpty()) {
            wrapper.like(FeeAccrualTaskLog::getScopeJson, warehouseCode);
        }

        long count = this.count(wrapper);
        return count > 0;
    }

    @Override
    public FeeAccrualTaskLog getByTaskId(String taskId) {
        LambdaQueryWrapper<FeeAccrualTaskLog> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(FeeAccrualTaskLog::getTaskId, taskId);
        return this.getOne(wrapper);
    }
}
