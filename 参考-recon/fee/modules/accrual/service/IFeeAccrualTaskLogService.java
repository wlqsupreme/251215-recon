package org.bsq.tms.fee.modules.accrual.service;

import com.baomidou.mybatisplus.extension.service.IService;
import org.bsq.tms.fee.modules.accrual.domain.entity.FeeAccrualTaskLog;
import org.bsq.tms.fee.modules.accrual.enums.SourceTypeEnum;
import org.bsq.tms.fee.modules.accrual.enums.TriggerModeEnum;

import java.time.LocalDate;

/**
 * 费用计提任务日志表 Service接口
 */
public interface IFeeAccrualTaskLogService extends IService<FeeAccrualTaskLog> {

    /**
     * 检查是否存在运行中的任务
     *
     * @param sourceType    数据来源类型
     * @param billingDate   计费日期
     * @param warehouseCode 仓库编码
     * @return 是否存在
     */
    boolean hasRunningTask(SourceTypeEnum sourceType, TriggerModeEnum triggerMode, LocalDate billingDate, String warehouseCode);

    /**
     * 根据任务ID查询
     *
     * @param taskId 任务ID
     * @return 任务日志
     */
    FeeAccrualTaskLog getByTaskId(String taskId);
}
