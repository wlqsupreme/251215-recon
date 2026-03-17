package org.bsq.tms.fee.modules.accrual.domain.vo;

import lombok.Data;

/**
 * @Author：qh --- @Date：2025/11/20 9:59
 */
@Data
public class FeeAccrualDetailVO {

    private Long detailId;

    /**
     * 关联快照ID
     */
    private Long accrualId;

    /**
     * 任务ID
     */
    private String taskId;

}
