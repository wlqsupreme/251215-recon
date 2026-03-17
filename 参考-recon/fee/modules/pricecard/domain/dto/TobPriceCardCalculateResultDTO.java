package org.bsq.tms.fee.modules.pricecard.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class TobPriceCardCalculateResultDTO {
    /**
     * 服务商名称
     */
    @Schema(description = "服务商名称", example = "XXXXX")
    private String providerName;

    /**
     * 价卡名称
     */
    @Schema(description = "价卡ID", example = "1")
    private Long priceCardId;

    /**
     * 价卡名称
     */
    @Schema(description = "价卡名称", example = "TE平台自提-品晟UPS-E-EN")
    private String priceCardName;

    /**
     * 配送费（本币）
     */
    @Schema(description = "配送费（原币）", example = "23")
    private BigDecimal localDeliveryFee;

    /**
     * 本币币种
     */
    @Schema(description = "币种", example = "EUR")
    private String localCurrency;

    /**
     * 配送费（外币）
     */
    @Schema(description = "配送费（美元）", example = "23")
    private BigDecimal foreignDeliveryFee;

    /**
     * 外币币种
     */
    @Schema(description = "币种", example = "USD")
    private String foreignCurrency;

    /**
     * 汇率
     */
    @Schema(description = "汇率", example = "USD")
    private String rate;
}
