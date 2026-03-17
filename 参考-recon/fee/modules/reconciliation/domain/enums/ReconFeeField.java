package org.bsq.tms.fee.modules.reconciliation.domain.enums;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 费用字段（对象6）
 */
@Schema(description = "费用字段：feeType/feeName/feeItem")
public enum ReconFeeField {
    @Schema(description = "费用类型（fee_type）")
    feeType,
    @Schema(description = "费用名称（fee_name）")
    feeName,
    @Schema(description = "费用项（fee_item）")
    feeItem
}


