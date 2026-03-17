package org.bsq.tms.fee.modules.reconciliation.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.bsq.tms.fee.modules.reconciliation.domain.enums.ReconPerspective;

/**
 * 差异标记保存（部分更新）
 */
@Schema(description = "差异标记保存入参")
public record ReconDiffFlagSaveRequest(
        @NotNull
        @Schema(description = "视角：BILL/ACCRUAL", requiredMode = Schema.RequiredMode.REQUIRED, example = "BILL")
        ReconPerspective perspective,

        @NotNull
        @Schema(description = "行ID", requiredMode = Schema.RequiredMode.REQUIRED, example = "123")
        Long id,

        @Size(max = 200)
        @Schema(description = "差异标签（逗号分隔）；允许null或空字符串清空；长度<=200",
                requiredMode = Schema.RequiredMode.NOT_REQUIRED, example = "AMOUNT_DIFF,对账异常")
        String diffFlag
) {
}


