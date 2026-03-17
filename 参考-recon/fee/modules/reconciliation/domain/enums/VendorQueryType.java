package org.bsq.tms.fee.modules.reconciliation.domain.enums;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 服务商查询类型（来源 + 模糊/精确）
 */
@Schema(description = "服务商查询类型（来源+匹配方式）")
public enum VendorQueryType {
    @Schema(description = "倍思奇-模糊")
    BSQ_FUZZY,
    @Schema(description = "倍思奇-精确")
    BSQ_EXACT,
    @Schema(description = "易仓-模糊")
    ECM_FUZZY,
    @Schema(description = "易仓-精确")
    ECM_EXACT
}

