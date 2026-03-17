package org.bsq.tms.fee.modules.warehouseOrder.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

/**
 * 推送业务单据请求DTO
 */
@Data
public class BusinessOrderParam {

    /**
     * 单据类型
     */
    private String orderType;

    /**
     * VC单据类型：PO/DF
     */
    private String vcType;

    /**
     * 业务类型
     */
    @NotBlank(message = "业务类型不能为空")
    private String businessType;

    /**
     * 国家二字代码
     */
    private String countryCode;

    /**
     * 仓库代码
     */
    private String warehouseCode;

    /**
     * 仓库代码
     */
    private String destinationWarehouseCode;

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
     * 是否易仓履约：是/否
     */
    private String isDeliveryByEc;

    /**
     * 计费时间
     */
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd")
    @DateTimeFormat(pattern = "yyyy-MM-dd")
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
     * 关键业务单号
     */
    @NotBlank(message = "关键业务单号不能为空")
    private String businessCode;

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
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date paidTime;

    /**
     * 海外仓出库时间
     */
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date outboundTime;

    /**
     * ARN号
     */
    private String arn;

    /**
     * 物流服务商
     */
    private String logisticsSupplier;

    /**
     * 预计提货时间
     */
    private String estimatedArrivelTime;

    /**
     * FC code
     */
    private String fcCode;

    /**
     * 明细列表
     */
    @NotEmpty(message = "明细列表不能为空")
    @Valid
    private List<BusinessOrderDetailParam> details;

    /**
     * 明细请求DTO
     */
    @Data
    public static class BusinessOrderDetailParam {

        /**
         * 海外仓SKU
         */
        private String overseasSku;

        /**
         * 产品编号
         */
        @NotBlank(message = "产品编号不能为空")
        private String item;

        /**
         * 数量
         */
        private BigDecimal quantity;

        /**
         * 产品标
         */
        private BigDecimal productLabel;

        /**
         * 外箱标
         */
        private BigDecimal boxLabel;

        /**
         * 托盘标
         */
        private BigDecimal palletLabel;

        /**
         * 托盘数
         */
        private BigDecimal palletQuantity;

        /**
         * 超长托盘数
         */
        private BigDecimal extraPalletQuantity;

        /**
         * 箱数
         */
        private BigDecimal boxQuantity;
    }
}
