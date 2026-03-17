package org.bsq.tms.fee.modules.pricecard.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.util.List;

/**
 * 价格计算请求
 *
 * @author system
 * @since 2025-10-13
 */
@Data
@Schema(description = "价格计算请求")
public class PriceCalculateRequest {

    /**
     * 价卡ID
     */
    @Schema(description = "价卡ID")
    private Long priceCardId;

    /**
     * 仓库code
     */
    @Schema(description = "仓库code")
    private String warehouseCode;

    /**
     * 商品信息
     */
    @Valid
    @NotNull(message = "商品信息不能为空")
    @Schema(description = "商品信息")
    private ProductInfo productInfo;

    /**
     * 入库信息
     */
    @Valid
    @Schema(description = "入库信息")
    private InboundInfo inboundInfo;

    /**
     * 合规信息
     */
    @Valid
    @Schema(description = "仓租信息")
    private ComplianceInfo complianceInfo;

    /**
     * 出库信息
     */
    @Valid
    @Schema(description = "出库信息")
    private OutboundInfo outboundInfo;

    /**
     * 商品信息
     */
    @Data
    @Schema(description = "商品信息")
    public static class ProductInfo {
        
        @Schema(description = "型号")
        private String model;

        @Schema(description = "重量")
        private BigDecimal weight;

        @Schema(description = "重量单位")
        private String weightUnit;

        @Schema(description = "长度")
        private BigDecimal length;

        @Schema(description = "宽度")
        private BigDecimal width;

        @Schema(description = "高度")
        private BigDecimal height;

        @Schema(description = "尺寸单位")
        private String sizeUnit;
    }

    /**
     * 入库信息
     */
    @Data
    @Schema(description = "入库信息")
    public static class InboundInfo {
        
        @Schema(description = "入库属性：标准、退货")
        private String inboundChannels;

        @Schema(description = "国际运输方式：整柜、散货")
        private String internationalTransportMethods;

        @Schema(description = "运输方式：快递、卡派")
        private List<String> shippingMethods;

        @Schema(description = "入库方式：托盘、按箱")
        private String inboundMethods;

        @Schema(description = "柜型：20 GP等")
        private String containerType;

        @Schema(description = "SKU种类")
        private Integer skuKinds;

        @Schema(description = "托盘数量")
        private Integer palletCount;

        @Schema(description = "箱数")
        private Integer boxCount;

        @Schema(description = "件数")
        private Integer pcsCount;

        @Schema(description = "柜数")
        private Integer containerCount;
    }

    /**
     * 仓租信息
     */
    @Data
    @Schema(description = "仓租信息")
    public static class ComplianceInfo {
        
        @Schema(description = "入库通过：标准、退货")
        private String inboundPassTypes;

        @Schema(description = "库存类型：良品、不良品")
        private String inventoryTypes;

        @Schema(description = "计算类型：单日库存费、累计库存费")
        private String calculationTypes;

        @Schema(description = "库龄(天/月/周)")
        private Integer inventoryAge;

        @Schema(description = "库龄类型：天、月、周")
        private Integer inventoryAgeType;

        @Schema(description = "计量单位(1:件、2:托)")
        private Integer countType;

        @Schema(description = "件数/托数")
        private Integer count;

    }

    /**
     * 出库信息
     */
    @Data
    @Schema(description = "出库信息")
    public static class OutboundInfo {
        
        @Schema(description = "订单属性：to C、to B")
        private String orderTypes;

        @Schema(description = "运输方式：快递、卡派")
        private String shippingMethods;

        @Schema(description = "是否自提：自提、非自提")
        private Boolean selfPickupFlag;

        @Schema(description = "加急：否、是")
        private Boolean urgentFlag;

        @Schema(description = "箱数")
        private Integer boxCount;

        @Schema(description = "箱数")
        private Integer pcsCount;

        @Schema(description = "托盘类型")
        private String palletType;

        @Schema(description = "托盘数")
        private Integer palletCount;

        @Schema(description = "SKU种类数")
        private Integer skuKinds;

        @Schema(description = "箱唛数")
        private BigDecimal boxMarkCount;

        @Schema(description = "托唛数")
        private Integer palletMarkCount;

        @Schema(description = "SKU标签数")
        private Integer skuTagCount;

        @Schema(description = "更换标签数")
        private Integer changeTagCount;

        @Schema(description = "ASIN标签数")
        private Integer asinTagCount;

        @Schema(description = "透明标签数")
        private Integer trnTagCount;

        @Schema(description = "自提暂存天数")
        private BigDecimal selfPickupDays;
    }
}

