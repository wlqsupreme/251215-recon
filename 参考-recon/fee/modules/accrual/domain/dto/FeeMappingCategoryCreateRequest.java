package org.bsq.tms.fee.modules.accrual.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.io.Serial;
import java.io.Serializable;
import org.bsq.tms.fee.common.enums.FeeMappingEnums;

/**
 * 分类新增请求
 */
@Schema(description = "分类新增请求")
public record FeeMappingCategoryCreateRequest(
        @Schema(description = "父级分类ID，顶级分类可为空", example = "0")
        Long parentId,

        @NotNull
        @Schema(description = "分类类型", requiredMode = Schema.RequiredMode.REQUIRED,
                allowableValues = {"BIZ", "FINANCE"})
        FeeMappingEnums.CategoryType categoryType,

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
        String remark
) implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;
}

