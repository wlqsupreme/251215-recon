package org.bsq.tms.fee.modules.reconciliation.domain.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;
import java.util.Map;

/**
 * 对账任务消息
 * 描述对账范围（通过ID列表指定），只处理符合的id即可
 * <p>
 * 注意：MQ已拆分为账单和计提两个队列，通过队列区分类型，不再需要sourceType字段
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReconTaskMessage implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 账单视角：账单ID列表
     */
    private List<Long> billIds;

    /**
     * 计提视角：快照ID列表
     */
    private List<Long> snapshotIds;

    /**
     * 发票号列表（可选）
     * 当提供发票号列表时，会根据发票号查询对应的账单ID列表
     */
    private List<String> invoiceNos;

    /**
     * 是否强制刷新对账
     * true: 强制刷新对账（不检查账单对账状态，直接进行对账）
     * false: 正常对账（检查账单对账状态，已对账则跳过）
     * 默认: false
     */
    private Boolean forceRefresh;

    /**
     * 追踪ID，用于链路追踪和去重
     */
    private String traceId;

    /**
     * 触发来源
     * true: 账单触发（账单对账完成后触发计提对账）
     * false: 计提触发（计提对账时反向匹配账单）
     */
    private Boolean billTriggered;

}

