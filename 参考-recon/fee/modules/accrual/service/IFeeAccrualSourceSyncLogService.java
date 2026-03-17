package org.bsq.tms.fee.modules.accrual.service;

import com.baomidou.mybatisplus.extension.service.IService;
import org.bsq.tms.fee.modules.accrual.domain.entity.FeeAccrualSourceSyncLog;

import java.time.LocalDate;
import java.util.List;

/**
 * 费用计提上游同步日志 Service接口
 *
 * @author tms
 * @since 2025-11-25
 */
public interface IFeeAccrualSourceSyncLogService extends IService<FeeAccrualSourceSyncLog> {

    /**
     * 根据来源类型和业务日期查询同步日志
     *
     * @param sourceType 来源类型
     * @param bizDate 业务日期
     * @return 同步日志
     */
    FeeAccrualSourceSyncLog getBySourceTypeAndBizDate(String sourceType, LocalDate bizDate);

    /**
     * 根据状态查询同步日志列表
     *
     * @param status 状态
     * @return 同步日志列表
     */
    List<FeeAccrualSourceSyncLog> listByStatus(String status);

    /**
     * 更新同步日志状态
     *
     * @param id 日志ID
     * @param status 新状态
     * @return 是否成功
     */
    boolean updateStatus(Long id, String status);

    /**
     * 标记为READY状态
     *
     * @param id 日志ID
     * @param actualCount 实际条数
     * @return 是否成功
     */
    boolean markAsReady(Long id, Integer actualCount);
}

