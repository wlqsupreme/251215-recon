package org.bsq.tms.fee.modules.warehouseOrder.vo;

import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 仓库订单详情信息实体类
 * 对应查询仓库订单详情信息的SQL结果
 */
@Data
@Accessors(chain = true)
@EqualsAndHashCode(callSuper = false)
public class WarehouseOrderDetailInfoVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 关键业务单号
     */
    private String businessCode;

    /**
     * 业务类型
     */
    private String businessType;

    /**
     * 单据类型
     */
    private String orderType;

    /**
     * VC单据类型：PO/DF
     */
    private String vcType;

    /**
     * 是否易仓履约：是/否
     */
    private String isDeliveryByEc;

    /**
     * 国家二字代码
     */
    private String countryCode;

    /**
     * 仓库代码
     */
    private String warehouseCode;

    /**
     * 销售渠道
     */
    private String channelCode;

    /**
     * ISA号
     */
    private String isa;

    /**
     * 是否整车
     */
    private String isFullTruck;

    /**
     * 计费时间
     */
    private Date billingDate;

    /**
     * 店铺编码
     */
    private String shopCode;

    /**
     * 币种
     */
    private String currencyCode;

    /**
     * 海外仓单号
     */
    private String overseasOrderCode;

    /**
     * 平台订单号
     */
    private String platformOrderCode;

    /**
     * 跟踪号
     */
    private String trackingNumber;

    /**
     * 柜数
     */
    private Integer cabinetQuantity;

    /**
     * 柜型
     */
    private String cabinetType;

    /**
     * 物流承运商
     */
    private String carrierCode;

    /**
     * 运输方式
     */
    private String shippingMethod;

    /**
     * 运输渠道
     */
    private String shippingChannel;

    /**
     * 客户付款时间
     */
    private Date paidTime;

    /**
     * 海外仓出库时间
     */
    private Date outboundTime;

    /**
     * 海外仓SKU
     */
    private String overseasSku;

    /**
     * 产品编号（item）
     */
    private String item;

    /**
     * 数量
     */
    private Integer quantity;

    /**
     * 产品标
     */
    private Integer productLabel;

    /**
     * 外箱标
     */
    private Integer boxLabel;

    /**
     * 托盘标
     */
    private Integer palletLabel;

    /**
     * 托盘数
     */
    private Integer palletQuantity;

    /**
     * 托盘数量
     */
    private Integer extraPalletQuantity;

    /**
     * 箱数
     */
    private Integer boxQuantity;

    /**
     * 内盒毛重
     */
    private BigDecimal innerBoxGrossWeight;

    /**
     * 内盒高
     */
    private BigDecimal innerBoxHeight;

    /**
     * 内盒长
     */
    private BigDecimal innerBoxLong;

    /**
     * 内盒宽
     */
    private BigDecimal innerBoxWide;

    /**
     * 体积
     */
    private BigDecimal volumeCm3;


    /**
     * fcCode
     */
    private String fcCode;


    /**
     * model
     */
    private String model;
}