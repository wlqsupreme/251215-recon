package org.bsq.tms.fee.modules.accrual.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import java.io.Serial;
import java.io.Serializable;

/**
 * 分类详情
 */
@Schema(description = "分类详情信息")
public record FeeMappingCategoryDetailVO(
        @Schema(description = "分类ID", example = "1001")
        Long categoryId,

        @Schema(description = "父级分类ID", example = "0")
        Long parentId,

        @Schema(description = "分类层级", example = "1")
        Integer categoryLevel,

        @Schema(description = "分类编码", example = "BIZ_L1")
        String categoryCode,

        @Schema(description = "分类名称", example = "跨境业务")
        String categoryName,

        @Schema(description = "分类路径", example = "BIZ/BIZ_L1")
        String categoryPath,

        @Schema(description = "分类类型", example = "BIZ")
        String categoryType,

        @Schema(description = "排序值", example = "10")
        Integer sortOrder,

        @Schema(description = "启用状态（0禁用 1启用）", example = "1")
        Integer status,

        @Schema(description = "备注", example = "一级分类")
        String remark
) implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;
}

