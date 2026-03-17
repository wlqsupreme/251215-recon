package org.bsq.tms.fee.modules.warehouseOrder.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;
import org.springframework.format.annotation.DateTimeFormat;

import java.io.Serializable;
import java.util.Date;

/**
 * 仓库单据主表
 */
@Data
@TableName("warehouse_order")
@Accessors(chain = true)
@EqualsAndHashCode(callSuper = false)
public class WarehouseOrder implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键ID
     */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 关键业务单号
     */
    @TableField("business_code")
    private String businessCode;

    /**
     * 业务类型
     */
    @TableField("business_type")
    private String businessType;

    /**
     * 单据类型
     */
    @TableField("order_type")
    private String orderType;

    /**
     * VC单据类型：PO/DF
     */
    @TableField("vc_type")
    private String vcType;

    /**
     * 国家二字代码
     */
    @TableField("country_code")
    private String countryCode;

    /**
     * 仓库代码
     */
    @TableField("warehouse_code")
    private String warehouseCode;

    /**
     * 仓库代码
     */
    @TableField("destination_warehouse_code")
    private String destinationWarehouseCode;

    /**
     * 销售渠道
     */
    @TableField("channel_code")
    private String channelCode;

    /**
     * ISA号
     */
    @TableField("isa")
    private String isa;

    /**
     * 是否整车
     */
    @TableField("is_full_truck")
    private String isFullTruck;

    /**
     * 是否易仓履约：是/否
     */
    @TableField("is_delivery_by_ec")
    private String isDeliveryByEc;

    /**
     * 计费时间
     */
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd")
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    @TableField("billing_date")
    private Date billingDate;

    /**
     * 店铺编码
     */
    @TableField("shop_code")
    private String shopCode;

    /**
     * 币种
     */
    @TableField("currency_code")
    private String currencyCode;

    /**
     * 海外仓单号
     */
    @TableField("overseas_order_code")
    private String overseasOrderCode;

    /**
     * 平台订单号
     */
    @TableField("platform_order_code")
    private String platformOrderCode;

    /**
     * 跟踪号
     */
    @TableField("tracking_number")
    private String trackingNumber;

    /**
     * 柜数
     */
    @TableField("cabinet_quantity")
    private Integer cabinetQuantity;

    /**
     * 柜型
     */
    @TableField("cabinet_type")
    private String cabinetType;

    /**
     * 物流承运商
     */
    @TableField("carrier_code")
    private String carrierCode;

    /**
     * 运输方式
     */
    @TableField("shipping_method")
    private String shippingMethod;

    /**
     * 运输渠道
     */
    @TableField("shipping_channel")
    private String shippingChannel;

    /**
     * 客户付款时间
     */
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @TableField("paid_time")
    private Date paidTime;

    /**
     * 海外仓出库时间
     */
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @TableField("outbound_time")
    private Date outboundTime;

    /**
     * 创建时间
     */
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @TableField("created_time")
    private Date createdTime;

    /**
     * 更新时间
     */
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @TableField("updated_time")
    private Date updatedTime;

    /**
     * ARN号
     */
    @TableField("arn")
    private String arn;

    /**
     * 物流服务商
     */
    @TableField("logistics_supplier")
    private String logisticsSupplier;

    /**
     * 预计提货时间
     */
    @TableField("estimated_arrivel_time")
    private String estimatedArrivelTime;

    /**
     * FC code
     */
    @TableField("fc_code")
    private String fcCode;
}