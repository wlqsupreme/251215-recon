package org.bsq.tms.fee.modules.pricecard.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

/**
 * 2B价卡试算响应
 *
 * @author system
 * @since 2025-10-14
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "2B价卡试算响应")
public class TobPriceCalculateResponse {


    /**
     * 计算结果列表
     */
    @Schema(description = "计算结果列表")
    private List<CalculationResultItem> resultList;

    /**
     * 计算结果项
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "计算结果项")
    public static class CalculationResultItem {

        /**
         * 服务商名称
         */
        @Schema(description = "服务商名称", example = "XXXXX")
        private String providerName;

        /**
         * 服务商代码
         */
        @Schema(description = "服务商代码", example = "0002")
        private String providerCode;

        /**
         * 价卡ID
         */
        @Schema(description = "价卡ID", example = "0002")
        private Long priceCardId;

        /**
         * 价卡名称
         */
        @Schema(description = "价卡名称", example = "TE平台自提-品晟UPS-E-EN")
        private String priceCardName;

        /**
         * 配送费（本币）
         */
        @Schema(description = "单价", example = "23")
        private BigDecimal price;

        /**
         * 配送费（本币）
         */
        @Schema(description = "配送费（原币）", example = "23")
        private BigDecimal localDeliveryFee;

        /**
         * 本币币种
         */
        @Schema(description = "原币币种", example = "EUR")
        private String localCurrency;

        /**
         * 配送费（外币）
         */
        @Schema(description = "配送费（美元）", example = "23")
        private BigDecimal foreignDeliveryFee;

        /**
         * 外币币种
         */
        @Schema(description = "美元币种", example = "USD")
        private String foreignCurrency;

        /**
         * 汇率
         */
        @Schema(description = "汇率", example = "0.72")
        private BigDecimal rate;
    }
}

