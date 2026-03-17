package org.bsq.tms.fee.modules.pricecard.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

/**
 * 多商品项价格计算响应
 * 包含每个item的费用明细和总费用
 *
 * @author system
 * @since 2025-12-14
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "多商品项价格计算响应")
public class PriceCalculateWithItemsResponse {

    /**
     * 计算结果基本信息
     */
    @Schema(description = "计算结果基本信息")
    private PriceCalculateResponse.CalculationResult calculationResult;

    /**
     * 每个商品项的费用明细列表
     */
    @Schema(description = "每个商品项的费用明细列表")
    private List<ItemFeeResult> itemFeeResults;

    /**
     * 总体费用项（使用总尺寸信息计算得出）
     */
    @Schema(description = "总体费用项（使用总尺寸信息计算得出）")
    private List<FeeCategoryResult> totalFeeCategoryResults;

    /**
     * 总费用汇总
     */
    @Schema(description = "总费用汇总")
    private PriceCalculateResponse.TotalFee totalFee;

    /**
     * 单个商品项的费用结果
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "单个商品项的费用结果")
    public static class ItemFeeResult {

        /**
         * 商品项标识
         */
        @Schema(description = "商品项标识")
        private String item;

        /**
         * 该商品项的费项分类计算结果列表
         */
        @Schema(description = "该商品项的费项分类计算结果列表")
        private List<FeeCategoryResult> feeCategoryResults;

        /**
         * 该商品项的小计（本币）
         */
        @Schema(description = "该商品项的小计（本币）")
        private BigDecimal subtotalLocal;

        /**
         * 该商品项的小计（外币）
         */
        @Schema(description = "该商品项的小计（外币）")
        private BigDecimal subtotalForeign;

        /**
         * 本币币种
         */
        @Schema(description = "本币币种")
        private String currencyLocal;

        /**
         * 外币币种
         */
        @Schema(description = "外币币种")
        private String currencyForeign;
    }
}

