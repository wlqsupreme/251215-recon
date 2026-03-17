package org.bsq.tms.fee.modules.accrual.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 费用计提记录表
 * 新增的计提明细记录，不影响原有的费用计提分摊明细表
 */
@Data
@TableName("fee_accrual_record")
public class FeeAccrualRecord {

    /**
     * 计提记录ID
     */
    @TableId(type = IdType.AUTO)
    private Long recordId;

    /**
     * 关联快照ID
     */
    private Long accrualId;

    /**
     * 任务ID
     */
    private String taskId;

    /**
     * 来源 IMS/RENT/MANUAL
     */
    private String sourceType;

    /**
     * 源业务单号/仓租批次
     */
    private String sourceDocNo;

    /**
     * 源明细标识
     */
    private String sourceDetailId;

    /**
     * 计费时间
     */
    private LocalDate billingDate;

    /**
     * 国家
     */
    private String country;

    /**
     * 付款公司
     */
    private String payCompany;

    /**
     * 服务商
     */
    private String serviceProvider;

    /**
     * 仓库代码
     */
    private String warehouseCode;

    /**
     * 仓库名称
     */
    private String warehouseName;

    /**
     * 店铺编码
     */
    private String shopCode;

    /**
     * 销售渠道
     */
    private String channel;


    private String bizTypeLevel1;


    private String bizTypeLevel2;


    private String bizTypeLevel3;

    /**
     * 物流承运商
     */
    private String carrier;

    /**
     * 运输方式
     */
    private String transportMode;

    /**
     * 系统出库单号
     */
    private String systemOutboundNo;

    /**
     * 海外仓订单号
     */
    private String overseasWarehouseNo;

    /**
     * 平台订单号
     */
    private String platformOrderNo;

    /**
     * 海外仓SKU
     */
    private String overseasSku;

    /**
     * ITEM
     */
    private String itemCode;

    /**
     * 计提数量
     */
    private Integer quantity;

    /**
     * 订单数量
     */
    private Integer orderQuantity;

    /**
     * 仓租库龄
     */
    private Integer rentAge;

    /**
     * 库龄段
     */
    private String rentAgeBucket;

    /**
     * 体积(m3)
     */
    private BigDecimal volumeCbm;

    /**
     * 重量(kg)
     */
    private BigDecimal weightKg;

    /**
     * 库内收费标准
     */
    private String rateStandard;


    private String feeTypeLevel1;


    private String feeTypeLevel2;


    private String feeTypeLevel3;

    /**
     * 费用计提最小维度
     */
    private String feeDimension;

    /**
     * 费用单价
     */
    private BigDecimal unitPrice;

    /**
     * 费用金额
     */
    private BigDecimal amount;

    /**
     * 物流渠道
     */
    private String transportChannel;

    /**
     * 柜数
     */
    private Integer containerCount;

    /**
     * 柜型
     */
    private String containerType;

    /**
     * 物流运单号
     */
    private String trackingNo;

    /**
     * 产品标
     */
    private String productLabel;

    /**
     * 外箱标
     */
    private String outerLabel;

    /**
     * 托盘标
     */
    private String palletLabel;

    /**
     * 超长托盘标
     */
    private String overlengthPalletLabel;

    /**
     * 箱数
     */
    private Integer boxCount;

    /**
     * 海外仓出库时间
     */
    private LocalDateTime overseasOutboundTime;

    /**
     * 付款的时间
     */
    private LocalDateTime paymentTime;

    /**
     * 价卡ID
     */
    private String priceTableId;

    /**
     * 计算公式描述
     */
    private String calcFormula;

    /**
     * 币种
     */
    private String currency;

    /**
     * 分区
     */
    private String zoneCode;

    /**
     * 异常标记 0正常 1异常
     */
    private Integer issueFlag;

    /**
     * 异常类型
     */
    private String issueType;

    /**
     * 源数据版本/批次
     */
    private String dataVersion;

}

