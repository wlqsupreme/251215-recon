package org.bsq.tms.fee.modules.pricecard.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class ModelInfoDTO {

    @Schema(description = "产品型号")
    private String model;
    @Schema(description = "重量")
    private BigDecimal weight;
    @Schema(description = "长")
    private BigDecimal length;
    @Schema(description = "宽")
    private BigDecimal width;
    @Schema(description = "高")
    private BigDecimal height;

    @Schema(description = "重量(lbs)")
    private BigDecimal weightLbs;
    @Schema(description = "长(inch)")
    private BigDecimal lengthInch;
    @Schema(description = "宽(inch)")
    private BigDecimal widthInch;
    @Schema(description = "高(inch)")
    private BigDecimal heightInch;

}
