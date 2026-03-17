package org.bsq.tms.fee.modules.reconciliation.domain.enums;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 日期字段（对象2）
 */
@Schema(description = "日期字段：billingDate/orderTime/estimatedPickupTime/shippingTime")
public enum ReconDateField {
    @Schema(description = "计费日期（billing_date）")
    billingDate,
    @Schema(description = "下单时间（order_time）")
    orderTime,
    @Schema(description = "预计提货时间（estimated_pickup_time）")
    estimatedPickupTime,
    @Schema(description = "发货时间（shipping_time）")
    shippingTime
}


