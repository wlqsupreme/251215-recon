package org.bsq.tms.fee.modules.pricecard.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.util.List;

/**
 * 多商品项价格计算请求
 * 支持传入多个item商品信息和产品尺寸明细
 *
 * @author system
 * @since 2025-12-14
 */
@Data
@Schema(description = "多商品项价格计算请求")
public class PriceCalculateWithItemsRequest {

    /**
     * 价卡ID
     */
    @Valid
    @NotNull(message = "价卡ID不能为空")
    @Schema(description = "价卡ID")
    private Long priceCardId;

    /**
     * 商品项明细列表
     */
    @Valid
    @NotEmpty(message = "商品项明细不能为空")
    @Schema(description = "商品项明细列表")
    private List<ItemProductInfo> itemProductInfoList;

    /**
     * 产品总尺寸信息
     */
    @Valid
    @NotNull(message = "产品总尺寸信息不能为空")
    @Schema(description = "产品总尺寸信息（包含总重量、总体积、总数量）")
    private TotalSizeInfo totalSizeInfo;

    /**
     * 入库信息
     */
    @Valid
    @Schema(description = "入库信息")
    private PriceCalculateRequest.InboundInfo inboundInfo;

    /**
     * 仓租信息
     */
    @Valid
    @Schema(description = "仓租信息")
    private PriceCalculateRequest.ComplianceInfo complianceInfo;

    /**
     * 出库信息
     */
    @Valid
    @Schema(description = "出库信息")
    private PriceCalculateRequest.OutboundInfo outboundInfo;

    /**
     * 商品项明细信息
     * 包含item标识、长宽高、体积、单个重量、数量
     */
    @Data
    @Schema(description = "商品项明细信息")
    public static class ItemProductInfo {

        @Schema(description = "商品项标识（如SKU编码）")
        private String item;

        @Schema(description = "型号")
        private String model;

        @Schema(description = "长度")
        private BigDecimal length;

        @Schema(description = "宽度")
        private BigDecimal width;

        @Schema(description = "高度")
        private BigDecimal height;

        @Schema(description = "尺寸单位")
        private String sizeUnit;

        @Schema(description = "体积")
        private BigDecimal volume;

        @Schema(description = "单个重量")
        private BigDecimal weightSku;

        @Schema(description = "重量单位")
        private String weightUnit;

        @Schema(description = "数量")
        private Integer quantity;

        private Integer boxCountSku;

        private BigDecimal boxWeight;
    }

    /**
     * 产品总尺寸信息
     * 包含总重量、总体积、总数量
     */
    @Data
    @Schema(description = "产品总尺寸信息")
    public static class TotalSizeInfo {

        @Schema(description = "总重量")
        private BigDecimal totalWeight;

        @Schema(description = "重量单位")
        private String weightUnit;

        @Schema(description = "总体积")
        private BigDecimal totalVolume;

        @Schema(description = "体积单位")
        private String volumeUnit;

        @Schema(description = "总数量")
        private Integer totalQuantity;
    }
}

