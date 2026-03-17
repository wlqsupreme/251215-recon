package org.bsq.tms.fee.modules.base.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 订单价格分析主表
 *
 * @author tms
 * @since 2025-11-19
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("order_price_analysis")
@Schema(description = "订单价格分析主表")
public class OrderPriceAnalysis implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键ID
     */
    @TableId(type = IdType.AUTO)
    @Schema(description = "主键ID")
    private Long id;

    /**
     * 原表主键
     */
    @Schema(description = "原表主键")
    private Long referenceId;

    /**
     * 订单号（平台参考号）
     */
    @Schema(description = "订单号（平台参考号）")
    private String platformOrderNo;

    /**
     * 订单号（系统订单号）
     */
    @Schema(description = "订单号（系统订单号）")
    private String orderCode;

    /**
     * 仓库单号
     */
    @Schema(description = "仓库单号")
    private String warehouseOrderCode;

    /**
     * 平台付款时间
     */
    @Schema(description = "平台付款时间")
    private LocalDateTime platformPaidDate;

    /**
     * 审核时间
     */
    @Schema(description = "审核时间")
    private LocalDateTime verifyDate;

    /**
     * 平台
     */
    @Schema(description = "平台")
    private String platform;

    /**
     * 仓库地点
     */
    @Schema(description = "仓库地点")
    private String warehouseCode;

    /**
     * 物流渠道
     */
    @Schema(description = "物流渠道")
    private String shippingMethod;

    /**
     * model
     */
    @Schema(description = "model")
    private String model;

    /**
     * 邮编
     */
    @Schema(description = "邮编")
    private String postalCode;

    /**
     * 邮编前3位
     */
    @Schema(description = "邮编前3位")
    private String postalCodePrefix;

    /**
     * 总运费
     */
    @Schema(description = "总运费")
    private BigDecimal priceShipFee;

    /**
     * 币种
     */
    @Schema(description = "币种")
    private String priceCurrencyCode;

    /**
     * 基础运费
     */
    @Schema(description = "基础运费")
    private BigDecimal priceBasicFee;

    /**
     * 其他运费
     */
    @Schema(description = "其他运费")
    private BigDecimal priceOtherFee;

    /**
     * 操作费
     */
    @Schema(description = "操作费")
    private BigDecimal priceOperatingFee;

    /**
     * 国家编码
     */
    @Schema(description = "国家编码")
    private String countryCode;

    /**
     * 省/洲
     */
    @Schema(description = "省/洲")
    private String state;

    /**
     * 运输方式名称
     */
    @Schema(description = "运输方式名称")
    private String shippingMethodName;

    /**
     * 店铺简称
     */
    @Schema(description = "店铺简称")
    private String shopName;

    /**
     * 原表创建时间
     */
    @Schema(description = "原表创建时间")
    private LocalDateTime sourceCreatedTime;

    /**
     * 原表更新时间
     */
    @Schema(description = "原表更新时间")
    private LocalDateTime sourceUpdatedTime;

    /**
     * 创建人
     */
    @Schema(description = "创建人")
    private String createdBy;

    /**
     * 更新人
     */
    @Schema(description = "更新人")
    private String updatedBy;

    /**
     * 创建时间
     */
    @Schema(description = "创建时间")
    private LocalDateTime createdTime;

    /**
     * 更新时间
     */
    @Schema(description = "更新时间")
    private LocalDateTime updatedTime;
}

