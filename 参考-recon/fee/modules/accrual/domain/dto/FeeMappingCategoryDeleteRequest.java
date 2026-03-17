package org.bsq.tms.fee.modules.accrual.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;

/**
 * 分类删除请求
 */
@Schema(description = "分类删除请求")
public record FeeMappingCategoryDeleteRequest(
        @NotNull
        @Schema(description = "分类ID", requiredMode = Schema.RequiredMode.REQUIRED, example = "1001")
        Long categoryId
) implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;
}

