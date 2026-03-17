package org.bsq.tms.fee.modules.reconciliation.domain.enums;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 单号字段（查询条件4）
 */
@Schema(description = "单号字段：platformOrderNo/keyBusinessCode/trackingNo/referenceOrderNo/overseasOrderNo/isaNo/arnNo")
public enum ReconOrderNoField {
    @Schema(description = "平台（订）单号（platform_order_no）")
    platformOrderNo,
    @Schema(description = "（关键）系统业务单号（key_business_code）")
    keyBusinessCode,
    @Schema(description = "跟踪号（tracking_no）")
    trackingNo,
    @Schema(description = "参考单号（reference_order_no）")
    referenceOrderNo,
    @Schema(description = "海外仓单号（overseas_order_no）")
    overseasOrderNo,
    @Schema(description = "ISA号（isa_no）")
    isaNo,
    @Schema(description = "ARN号（arn_no）")
    arnNo
}

