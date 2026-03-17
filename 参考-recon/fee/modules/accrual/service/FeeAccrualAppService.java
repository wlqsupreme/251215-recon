package org.bsq.tms.fee.modules.accrual.service;

import org.bsq.tms.fee.modules.accrual.domain.dto.*;
import org.bsq.tms.fee.modules.accrual.domain.vo.AccrualPageVO;
import org.bsq.tms.fee.modules.accrual.domain.vo.AccrualSnapshotDetailVO;


/**
 * 费用计提应用服务
 */
public interface FeeAccrualAppService {

    /**
     * 创建计提任务
     *
     * @param request 创建参数
     * @return 任务ID
     */
    String createTask(AccrualTaskCreateRequest request);

    /**
     * 更新任务状态
     *
     * @param request 状态回调
     */
    void updateTaskStatus(AccrualTaskStatusCallbackRequest request);

    /**
     * 快照分页查询（已改为明细维度分页）
     *
     * @param request 查询参数
     * @return 分页结果（明细行维度）
     */
    AccrualPageVO pageSnapshots(AccrualSnapshotQueryRequest request);

    /**
     * 快照详情查询
     *
     * @param accrualId 快照ID
     * @return 详情
     */
    AccrualSnapshotDetailVO querySnapshotDetail(Long accrualId);

    /**
     * 重新计提
     *
     * @param request 请求
     */
    void reaccrual(AccrualReAccrualRequest request);

    /**
     * 导出任务
     *
     * @param request 请求
     * @return 任务ID
     */
    Long submitExportTask(AccrualExportRequest request);

    /**
     * 查询最后一次更新时间
     * 
     * @return
     */
    String queryLastUpdateTime();

    /**
     * 费用待计提/IMS原始数据导出任务
     *
     * @param request 请求
     * @return 任务ID
     */
    Long submitWaitingAccrualExportTask(FeeWaitingAccrualExportQueryRequest request);

}


