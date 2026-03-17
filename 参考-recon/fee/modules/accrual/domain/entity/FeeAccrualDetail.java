package org.bsq.tms.fee.modules.accrual.domain.entity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Date;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import lombok.Data;

/**
 * 费用计提分摊明细表
 * @TableName fee_accrual_detail
 */
@TableName(value ="fee_accrual_detail")
@Data
public class FeeAccrualDetail {
    /**
     * 分摊明细ID
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 关联快照ID
     */
    private Long snapshotId;


    private String taskId;
    /**
     * 来源 IMS/RENT/MANUAL
     */
    private String sourceType;

    private String overseasWarehouseNo;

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

    private String isa;

    private String fcCode;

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

    /**
     * 一级业务类型
     */
    private String bizTypeLevel1;

    /**
     * 二级业务类型
     */
    private String bizTypeLevel2;

    /**
     * 三级业务类型
     */
    private String bizTypeLevel3;

    /**
     * 物流承运商
     */
    private String carrier;

    /**
     * 物流服务商
     */
    private String logisticsSupplier;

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
    private String overseasOrderNo;

    /**
     * 平台订单号
     */
    private String platformOrderNo;

    /**
     * 海外仓SKU
     */
    private String overseasSku;

    private Integer skuCount;

    /**
     * ITEM
     */
    private String itemCode;

    /**
     * Model
     */
    private String model;

    /**
     * 计提数量
     */
    private Integer quantity;

    /**
     * 订单数量
     */
    private Integer orderQuantity;

    /**
     * 库存分摊数量
     */
    private BigDecimal rentAllocationQuantity;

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

    /**
     * 费用大类
     */
    private String feeTypeLevel1;

    /**
     * 费用中类
     */
    private String feeTypeLevel2;

    /**
     * 费用小类
     */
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
     * 托盘数
     */
    private Integer palletCount;

    /**
     * 产品标
     */
    private Integer extraPalletCount;

    /**
     * 托盘标
     */
    private Integer palletLabel;

    /**
     * 超长托盘标
     */
    private Integer overlengthPalletLabel;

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
     * 价卡版本号
     */
    private String priceVersion;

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

    /**
     * 创建人
     */
    private String createdBy;

    /**
     * 创建时间
     */
    private Date createdTime;

    /**
     * 修改人
     */
    private String updatedBy;

    /**
     * 修改时间
     */
    private Date updatedTime;


    private String status;

    private Integer totalProductLabel;

    private Integer totalOuterLabel;

    private Integer totalPalletLabel;

    private Integer allPalletCount;

    private Integer allLabelCount;

    /**
     * 是否已对账 0-否 1-是
     */
    private Integer reconciledFlag;

    /**
     * 对账完成时间
     */
    private Date reconciledTime;
}