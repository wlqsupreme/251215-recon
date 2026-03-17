package org.bsq.tms.fee.modules.reconciliation.domain.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

/**
 * 对账标记请求参数
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReconciledFlagRequest {

    /**
     * 账单ID列表（storage_bill_wide.id）
     */
    private List<Long> billIds;

    /**
     * 发票号列表
     */
    private List<String> invoiceNos;

    /**
     * 计提快照ID列表（fee_accrual_snapshot.id）
     */
    private List<Long> snapshotIds;

    /**
     * 是否发送MQ，默认true
     */
    private Boolean sendMq;

    /**
     * 是否需要关联更新
     * true: 需要关联更新（更新当前对账数据，并触发关联更新）
     * false: 不需要关联更新（只更新当前对账数据，不触发关联更新）
     * 默认: true
     */
    private Boolean needRelatedUpdate;

    /**
     * 对账单号映射（用于账单触发时，携带匹配信息）
     * Key: snapshotId, Value: 该snapshot对应的对账单号信息列表
     */
    private Map<Long, List<ReconBillNoInfo>> snapshotToReconBillNosMap;
}

