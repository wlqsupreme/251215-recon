package org.bsq.tms.fee.modules.reconciliation.domain.enums;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 对账视角
 */
@Schema(description = "对账视角：bill|accrual")
public enum ReconPerspective {
    /**
     * 账单视角（确保 query param / JSON 可直接绑定，无需 converter）
     */
    @Schema(description = "账单视角")
    BILL,

    /**
     * 计提视角（确保 query param / JSON 可直接绑定，无需 converter）
     */
    @Schema(description = "计提视角")
    ACCRUAL
}

