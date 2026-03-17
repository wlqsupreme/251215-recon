package org.bsq.tms.fee.modules.pricecard.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import jakarta.validation.constraints.NotNull;
import java.io.Serializable;

/**
 * 价卡导出参数
 */
@Data
@Schema(description = "价卡导出参数")
public class PriceCardExportParam implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "价卡ID", example = "1", required = true)
    @NotNull(message = "价卡ID不能为空")
    private Long priceCardId;

    @Schema(description = "价卡类型：warehouse-仓库价卡，tob-TOB价卡", example = "warehouse")
    private String cardType;

    @Schema(description = "导出类型：详情导出", example = "detail")
    private String exportType = "detail";
}
