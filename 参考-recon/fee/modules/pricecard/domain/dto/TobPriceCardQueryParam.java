package org.bsq.tms.fee.modules.pricecard.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * TOB价卡查询参数
 */
@Data
@Schema(description = "TOB价卡查询参数")
public class TobPriceCardQueryParam implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "页码", example = "1")
    private Integer pageNo = 1;

    @Schema(description = "每页大小", example = "30")
    private Integer pageSize = 30;

    @Schema(description = "排序字段", example = "id")
    private String column = "id";

    @Schema(description = "排序方式：asc-升序，desc-降序", example = "desc", allowableValues = {"asc", "desc"})
    private String order = "desc";

    @Schema(description = "价卡名称（模糊搜索）", example = "尾程模板")
    private String priceCardName;

    @Schema(description = "价卡ID（精确搜索）", example = "1")
    private String priceCardId;

    @Schema(description = "服务商名称（模糊搜索）", example = "倍思奇服务商")
    private String vendorName;

    @Schema(description = "FC code 列表", example = "[FC001]")
    private List<String> fcCodeList;

    @Schema(description = "国家编码列表", example = "[US]")
    private List<String> countryCodeList;

    @Schema(description = "币种列表", example = "[USD]")
    private List<String> currencyList;


    @Schema(description = "状态：-1-已废弃，0-不可用，1-启用中", allowableValues = {"-1", "0", "1"}, example = "0")
    private Integer status;
}

