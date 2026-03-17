package org.bsq.tms.fee.modules.base.domain.dto;

import java.io.Serializable;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 运输方式查询参数
 *
 * @author tms
 * @since 2025-11-10
 */
@Data
@Schema(description = "运输方式查询参数")
public class BaseTransportModeQueryParam implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "页码", example = "1")
    private Integer pageNo = 1;

    @Schema(description = "每页大小", example = "30")
    private Integer pageSize = 30;

    @Schema(description = "排序字段", example = "transportId")
    private String column = "transportId";

    @Schema(description = "排序方式：asc-升序，desc-降序", example = "desc", allowableValues = {"asc", "desc"})
    private String order = "desc";

    @Schema(description = "运输方式名称（精确匹配）", example = "空运")
    private String transportName;

    @Schema(description = "归属大类", example = "国际")
    private String transportCategory;

    @Schema(description = "状态：0-不可用,1-启用中", allowableValues = {"0", "1"}, example = "1")
    private Integer status;

    @Schema(description = "是否打托：1-打托,0-非打托")
    private Integer isPallet;
}

