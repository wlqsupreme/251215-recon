package org.bsq.tms.fee.modules.base.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;

/**
 * 计费单位查询参数
 *
 * @author tms
 * @since 2025-11-10
 */
@Data
@Schema(description = "计费单位查询参数")
public class BaseUnitQueryParam implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "页码", example = "1")
    private Integer pageNo = 1;

    @Schema(description = "每页大小", example = "30")
    private Integer pageSize = 30;

    @Schema(description = "排序字段", example = "unitId")
    private String column = "unitId";

    @Schema(description = "排序方式：asc-升序，desc-降序", example = "desc", allowableValues = {"asc", "desc"})
    private String order = "desc";

    @Schema(description = "单位名称（精确匹配）", example = "箱")
    private String unitName;

    @Schema(description = "状态：-1-全部(查询时不传状态条件)，0-不可用，1-启用中", allowableValues = {"-1", "0", "1"}, example = "1")
    private Integer status = 1;
}

