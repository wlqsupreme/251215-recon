package org.bsq.tms.fee.modules.base.domain.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 订单价格分析查询结果VO
 *
 * @author tms
 * @since 2025-11-19
 */
@Data
@Schema(description = "订单价格分析查询结果")
public class OrderPriceAnalysisVO implements Serializable {

    private static final long serialVersionUID = 1L;


    @Schema(description = "订单号（平台参考号）")
    private String platformOrderNo;

    @Schema(description = "订单号（系统订单号）")
    private String orderCode;

    @Schema(description = "仓库单号")
    private String warehouseOrderCode;

    @Schema(description = "平台付款时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime platformPaidDate;

    @Schema(description = "审核时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime verifyDate;

    @Schema(description = "平台")
    private String platform;

    @Schema(description = "仓库地点")
    private String warehouseCode;

    @Schema(description = "物流渠道")
    private String shippingMethod;

    @Schema(description = "model")
    private String model;

    @Schema(description = "邮编")
    private String postalCode;

    @Schema(description = "邮编前3位")
    private String postalCodePrefix;

    @Schema(description = "总运费")
    private BigDecimal priceShipFee;

    @Schema(description = "币种")
    private String priceCurrencyCode;

    @Schema(description = "基础运费")
    private BigDecimal priceBasicFee;

    @Schema(description = "其他运费")
    private BigDecimal priceOtherFee;

    @Schema(description = "操作费")
    private BigDecimal priceOperatingFee;

    @Schema(description = "国家编码")
    private String countryCode;

    @Schema(description = "省/洲")
    private String state;

    @Schema(description = "运输方式名称")
    private String shippingMethodName;

    @Schema(description = "店铺简称")
    private String shopName;

}

