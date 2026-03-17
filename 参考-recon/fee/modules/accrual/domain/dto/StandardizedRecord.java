package org.bsq.tms.fee.modules.accrual.domain.dto;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * 标准化记录
 * DataNormalizer输出的统一数据格式
 */
@Data
public class StandardizedRecord implements Serializable {

    // ========== 基础维度字段 ==========
    
    /**
     * 计费日期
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

    private String storeCode;

    /**
     * 目的仓库代码
     */
    private String destinationWarehouseCode;

    private String destinationStoreCode;

    /**
     * 仓库代码
     */
    private String originFcCode;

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

    // ========== 业务类型维度 ==========
    
    /**
     * 业务类型（OUT_O2O/OUT_O2P/IN_D2O等）
     */
    private String businessType;

    /**
     * 业务单号（关键业务单号）
     */
    private String businessCode;

    private String overseasOrderCode;

    private String platformOrderCode;

    /**
     * 渠道代码（AMZVC/WMT1P等）
     */
    private String channelCode;

    /**
     * VC类型（COLLECT/PREPAID/DF）
     */
    private String vcType;

    /**
     * 一级业务类型
     */
    private String feeTypeLevel1;

    /**
     * 二级业务类型
     */
    private String feeTypeLevel2;

    /**
     * 三级业务类型
     */
    private String feeTypeLevel3;

    /**
     * 费用最小维度
     */
    private String feeDimension;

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

    // ========== 物流信息 ==========
    
    /**
     * 物流承运商
     */
    private String carrier;

    private String logisticsSupplier;

    private String shippingChannel;

    private Integer isPallet;

    /**
     * 承运商代码
     */
    private String carrierCode;

    /**
     * 运输方式
     */
    private String transportMode;

    private String transportName;

    /**
     * 发货模式（卡派/搬仓/快递/自提）
     */
    private String shippingMethod;

    /**
     * 是否自提
     */
    private Integer selfDelivery;

    /**
     * 物流渠道
     */
    private String transportChannel;

    /**
     * 物流运单号
     */
    private String trackingNo;

    /**
     * FC code（调入仓/目的仓）
     */
    private String fcCode;

    /**
     * 是否整车
     */
    private String isFullTruck;

    /**
     * ISA号
     */
    private String isa;

    // ========== 单据信息 ==========
    
    /**
     * 源业务单号/仓租批次
     */
    private String sourceDocNo;

    /**
     * 源明细标识
     */
    private String sourceDetailId;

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

    // ========== SKU/ITEM信息 ==========
    
    /**
     * 海外仓SKU
     */
    private String overseasSku;

    /**
     * ITEM
     */
    private String itemCode;

    /**
     * 型号
     */
    private String model;

    // ========== 数量/重量/体积 ==========
    
    /**
     * 计提数量
     */
    private Integer quantity;

    /**
     * 订单数量
     */
    private Integer orderQuantity;

    /**
     * 重量(kg)
     */
    private BigDecimal weightKg;

    /**
     * 体积(m3)
     */
    private BigDecimal volumeCbm;

    /**
     * 长度(cm)
     */
    private BigDecimal lengthCm;

    /**
     * 宽度(cm)
     */
    private BigDecimal widthCm;

    /**
     * 高度(cm)
     */
    private BigDecimal heightCm;

    // ========== 仓租特有字段 ==========

    /**
     * 仓租渠道库存
     */
    private Integer channelQty;
    
    /**
     * 仓租库龄
     */
    private Integer rentAge;

    /**
     * 库存分摊数量
     */
    private BigDecimal rentAllocationQuantity;

    /**
     * 库龄段
     */
    private String rentAgeBucket;

    /**
     * 分区
     */
    private String zoneCode;

    // ========== 产品信息 ==========
    
    /**
     * 产品线
     */
    private String productLine;

    /**
     * 一级品类
     */
    private String categoryLv1;

    /**
     * 三级品类
     */
    private String categoryLv3;

    // ========== 标签信息 ==========
    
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
    private Integer palletLabel;

    private Integer totalProductLabel;

    private Integer totalOuterLabel;

    private Integer totalPalletLabel;

    private Integer allPalletCount;

    private Integer allLabelCount;

    /**
     * 超长托盘标
     */
    private Integer overlengthPalletLabel;

    /**
     * 产品标
     */
    private Integer boxQuantity;

    /**
     * 托盘数量
     */
    private Integer palletQuantity;

    /**
     * 托盘数量
     */
    private Double tobPalletQuantity;

    /**
     * 托盘数量
     */
    private Integer extraPalletQuantity;

    /**
     * 托盘数量
     */
    private Integer palletCount;

    /**
     * 箱数
     */
    private Integer boxCount;

    /**
     * SKU种数
     */
    private Integer skuCount;

    // ========== 柜信息 ==========
    
    /**
     * 柜数
     */
    private Integer containerCount;

    /**
     * 柜型
     */
    private String containerType;

    // ========== 时间字段 ==========
    
    /**
     * 海外仓出库时间
     */
    private LocalDateTime overseasOutboundTime;

    /**
     * 付款时间
     */
    private LocalDateTime paymentTime;

    // ========== 其他字段 ==========
    
    /**
     * 币种
     */
    private String currency;

    /**
     * 库内收费标准
     */
    private String rateStandard;

    /**
     * 数据版本/批次
     */
    private String dataVersion;

    /**
     * 订单属性（标准/销毁/样品/退货/2B/2C）
     */
    private String orderAttribute;

    /**
     * 入库属性（标准）
     */
    private String inboundAttribute;

    /**
     * 是否易仓履约
     */
    private String isDeliveryByEc;

    /**
     * 仓租费用
     */
    private BigDecimal storageRentFee;

    /**
     * 预计提货时间
     */
    private String estimatedArrivelTime;


    /**
     * 是否不良品
     */
    private String isDefective;

    /**
     * 扩展字段（用于存储临时计算字段）
     */
    private Map<String, Object> extFields = new HashMap<>();

    /**
     * 数据质量问题列表
     */
    private java.util.List<String> qualityIssues = new java.util.ArrayList<>();

    // ========== 计算结果字段 (从CalculationResult合并) ==========

    /**
     * 费用单价
     */
    private BigDecimal unitPrice;

    /**
     * 费用金额
     */
    private BigDecimal amount;

    /**
     * 计算公式描述
     */
    private String calcFormula;

    /**
     * 价卡ID
     */
    private String priceTableId;

    /**
     * 价卡版本
     */
    private String priceVersion;

    /**
     * 规则编码
     */
    private String ruleCode;

    /**
     * 规则名称
     */
    private String ruleName;

    /**
     * 是否成功
     */
    private Boolean success = true; // 默认为成功

    /**
     * 失败原因
     */
    private String failureReason;


    private Long sourceId;

    /**
     * 问题标记 (0:正常 1:有问题)
     */
    private Integer issueFlag = 0;

    /**
     * 异常类型
     */
    private String issueType;

    {
        quantity = 0;
    }
}

