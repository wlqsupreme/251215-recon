package org.bsq.tms.fee.modules.pricecard.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;

/**
 * 仓库价卡查询参数
 */
@Data
@Schema(description = "仓库价卡查询参数")
public class WarehousePriceCardQueryParam implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "页码", example = "1")
    private Integer pageNo = 1;

    @Schema(description = "每页大小", example = "30")
    private Integer pageSize = 30;

    @Schema(description = "排序字段", example = "id")
    private String column = "id";

    @Schema(description = "排序方式：asc-升序，desc-降序", example = "desc", allowableValues = {"asc", "desc"})
    private String order = "desc";

    @Schema(description = "价卡名称（模糊搜索）", example = "库内操作")
    private String priceCardName;

    @Schema(description = "价卡ID（精确搜索）", example = "1")
    private String priceCardId;

    @Schema(description = "关联仓库（可输入仓库编码或仓库名称，模糊搜索）", example = "中转仓")
    private String warehouseKeyword;

    @Schema(description = "状态：0-启用中，1-不可用", allowableValues = {"0", "1"}, example = "0")
    private Integer status;
}

