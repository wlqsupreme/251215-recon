package org.bsq.tms.fee.modules.pricecard.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.bsq.tms.fee.modules.pricecard.domain.entity.PriceCard;

import java.math.BigDecimal;
import java.util.List;

/**
 * 价格计算响应
 *
 * @author system
 * @since 2025-10-13
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "价格计算响应")
public class PriceCalculateResponse {

    /**
     * 计算结果
     */
    @Schema(description = "计算结果")
    private CalculationResult calculationResult;

    /**
     * 费项分类计算结果列表（动态结构）
     */
    @Schema(description = "费项分类计算结果列表")
    private List<FeeCategoryResult> feeCategoryResults;

    /**
     * 总费用
     */
    @Schema(description = "总费用")
    private TotalFee totalFee;

    private PriceCard priceCard;

    /**
     * 计算结果
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "计算结果")
    public static class CalculationResult {
        
        @Schema(description = "工厂")
        private String factory;

        @Schema(description = "汇率")
        private BigDecimal exchangeRate;
    }

    /**
     * 总费用
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "总费用")
    public static class TotalFee {
        
        @Schema(description = "总金额(本币)")
        private BigDecimal localTotalAmount;

        @Schema(description = "总金额(外币)")
        private BigDecimal foreignTotalAmount;

        @Schema(description = "原始币种")
        private String currency;
    }
}

