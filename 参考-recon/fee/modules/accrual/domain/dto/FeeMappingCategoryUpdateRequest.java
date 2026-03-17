package org.bsq.tms.fee.modules.accrual.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.io.Serial;
import java.io.Serializable;

/**
 * 分类更新请求
 */
@Schema(description = "分类更新请求")
public record FeeMappingCategoryUpdateRequest(
        @NotNull
        @Schema(description = "分类ID", requiredMode = Schema.RequiredMode.REQUIRED, example = "1001")
        Long categoryId,

        @NotBlank
        @Size(max = 64)
        @Schema(description = "分类名称", requiredMode = Schema.RequiredMode.REQUIRED, example = "跨境业务")
        String categoryName,

        @Size(max = 64)
        @Schema(description = "分类编码", example = "BIZ_L1")
        String categoryCode,

        @Schema(description = "排序值，越小越靠前", example = "10")
        Integer sortOrder,

        @Size(max = 128)
        @Schema(description = "备注信息", example = "一级分类")
        String remark,

        @Schema(description = "分类状态（0禁用 1启用）", requiredMode = Schema.RequiredMode.REQUIRED,
                allowableValues = {"0", "1"}, example = "1")
        Integer status
) implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;
}

