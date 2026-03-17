package org.bsq.tms.fee.modules.accrual.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.io.Serial;
import java.io.Serializable;
import org.bsq.tms.fee.common.enums.FeeMappingEnums;

/**
 * 分类树查询请求
 */
@Schema(description = "分类树查询请求")
public record FeeMappingCategoryTreeQueryRequest(
        @NotNull
        @Schema(description = "分类类型", requiredMode = Schema.RequiredMode.REQUIRED,
                allowableValues = {"BIZ", "FINANCE"})
        FeeMappingEnums.CategoryType categoryType,

        @Schema(description = "是否包含已禁用的分类", defaultValue = "false")
        Boolean includeDisabled,

        @Size(max = 64)
        @Schema(description = "分类名称关键字，支持模糊匹配", example = "仓储")
        String keyword
) implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;
}

