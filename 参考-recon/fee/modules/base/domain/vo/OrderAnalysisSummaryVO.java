package org.bsq.tms.fee.modules.base.domain.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 订单总表查询响应
 */
@Data
@Schema(description = "订单总表查询响应")
public class OrderAnalysisSummaryVO {

    @Schema(description = "订单分析ID")
    private Long sourceOrderAnalysisId;

    @Schema(description = "平台订单号")
    private String platformOrderNo;

    @Schema(description = "订单编号")
    private String orderCode;

    @Schema(description = "仓库订单编号")
    private String warehouseOrderCode;

    @Schema(description = "平台支付日期")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime platformPaidDate;

    @Schema(description = "核验日期")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime verifyDate;

    @Schema(description = "平台")
    private String platform;

    @Schema(description = "仓库编码")
    private String warehouseCode;

    @Schema(description = "物流方式")
    private String shippingMethod;

    @Schema(description = "型号")
    private String model;

    @Schema(description = "邮编")
    private String postalCode;

    @Schema(description = "邮编前缀")
    private String postalCodePrefix;

    @Schema(description = "运费")
    private BigDecimal priceShipFee;

    @Schema(description = "货币代码")
    private String priceCurrencyCode;

    @Schema(description = "基本费用")
    private BigDecimal priceBasicFee;

    @Schema(description = "其他费用")
    private BigDecimal priceOtherFee;

    @Schema(description = "操作费")
    private BigDecimal priceOperatingFee;

    @Schema(description = "明细ID")
    private Long detailId;

    @Schema(description = "海外仓SKU")
    private String overseasWarehouseSku;

    @Schema(description = "物品")
    private String item;

    @Schema(description = "数量")
    private Integer qty;

    @Schema(description = "内箱毛重")
    private BigDecimal innerBoxGrossWeight;

    @Schema(description = "内箱高度")
    private BigDecimal innerBoxHeight;

    @Schema(description = "内箱宽度")
    private BigDecimal innerBoxWide;

    @Schema(description = "内箱长度")
    private BigDecimal innerBoxLong;

    @Schema(description = "创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime createTime;

    @Schema(description = "更新时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime updateTime;
}

