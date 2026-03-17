package org.bsq.tms.fee.modules.reconciliation.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.bsq.tms.fee.modules.reconciliation.domain.enums.ReconPerspective;

/**
 * 备注保存（部分更新）
 */
@Schema(description = "备注保存入参")
public record ReconNoteSaveRequest(
        @NotNull
        @Schema(description = "视角：bill/accrual", requiredMode = Schema.RequiredMode.REQUIRED, example = "bill")
        ReconPerspective perspective,

        @NotNull
        @Schema(description = "行ID", requiredMode = Schema.RequiredMode.REQUIRED, example = "123")
        Long id,

        @NotNull
        @Size(max = 500)
        @Schema(description = "备注；允许空字符串覆盖（清空），长度<=500", requiredMode = Schema.RequiredMode.REQUIRED, example = "待供应商确认")
        String note
) {
}


