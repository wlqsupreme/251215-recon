package org.bsq.tms.fee.modules.pricecard.domain.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.List;

@Data
@Schema(description = "TOB价卡Item列表查询参数")
public class TobPriceCardItemQueryParam implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "页码", example = "1")
    private Integer pageNo = 1;

    @Schema(description = "每页大小", example = "30")
    private Integer pageSize = 30;

    @Schema(description = "排序字段", example = "id")
    private String column = "id";

    @Schema(description = "排序方式：asc-升序，desc-降序", example = "desc", allowableValues = {"asc", "desc"})
    private String order = "desc";

    @Schema(description = "价卡ID（精确搜索）", example = "1")
    private String priceCardId;

    @Schema(description = "FC code 列表", example = "[FC001]")
    private List<String> fcCodeList;

    @Schema(description = "生效日期-开始", example = "2025-01-01")
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd")
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private LocalDate startEffectiveDate;

    @Schema(description = "生效日期-结束", example = "2025-12-01")
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd")
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private LocalDate endEffectiveDate;

}
