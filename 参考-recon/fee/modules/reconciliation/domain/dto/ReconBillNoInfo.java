package org.bsq.tms.fee.modules.reconciliation.domain.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 对账单号信息
 * 用于账单触发时，在计提MQ消息中携带匹配信息
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReconBillNoInfo implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 对账单号
     */
    private String reconBillNo;

    /**
     * 账单侧字段类型
     * 账单维度：overseas_warehouse_order_id, platform_order_id, reference_order_id, outbound_order_id
     */
    private String billField;

    /**
     * 计提侧字段类型
     * 计提维度：overseas_order_no, platform_order_no, business_code
     * 用于在计提MQ消费时，直接使用该字段匹配计提明细
     */
    private String accrualField;
}

