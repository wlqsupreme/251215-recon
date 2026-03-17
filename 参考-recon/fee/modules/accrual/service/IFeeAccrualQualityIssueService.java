package org.bsq.tms.fee.modules.accrual.service;

import com.baomidou.mybatisplus.extension.service.IService;
import org.bsq.tms.fee.modules.accrual.domain.entity.FeeAccrualQualityIssue;

import java.util.List;

/**
 * 费用计提质量异常 Service接口
 *
 * @author tms
 * @since 2025-11-25
 */
public interface IFeeAccrualQualityIssueService extends IService<FeeAccrualQualityIssue> {

    /**
     * 根据明细ID查询异常列表
     *
     * @param detailId 明细ID
     * @return 异常列表
     */
    List<FeeAccrualQualityIssue> listByDetailId(Long detailId);

    /**
     * 根据任务ID查询异常列表
     *
     * @param taskId 任务ID
     * @return 异常列表
     */
    List<FeeAccrualQualityIssue> listByTaskId(String taskId);

    /**
     * 根据异常类型查询未解决异常
     *
     * @param issueType 异常类型
     * @return 异常列表
     */
    List<FeeAccrualQualityIssue> listUnresolvedByType(String issueType);

    /**
     * 标记异常为已解决
     *
     * @param id 异常ID
     * @param resolvedBy 解决人
     * @return 是否成功
     */
    boolean markAsResolved(Long id, String resolvedBy);
}

