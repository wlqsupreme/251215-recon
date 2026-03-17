package org.bsq.tms.fee.modules.reconciliation.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.util.Date;

/**
 * 对账结果视图-账单视角
 * @TableName recon_bill_view_archive
 */
@TableName(value ="recon_bill_view_archive")
@Data
public class ReconBillViewArchive {
    /**
     * 主键
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 账单源表ID
     */
    private Long storageBillWideId;

    /**
     * 计提快照ID
     */
    private Long snapshotId;

    /**
     * 计提源表ID
     */
    private Long feeAccrualDetailId;

    /**
     * 计提源表ID，逗号分隔
     */
    private String feeAccrualDetailIds;

    /**
     * 服务商简称
     */
    private String providerShortName;

    /**
     * 计费时间
     */
    private Date billingDate;

    /**
     * 计提日期
     */
    private Date accrualDate;

    /**
     * 业务编码（计提头）
     */
    private String businessCode;

    /**
     * 计提时间
     */
    private Date accrualTime;

    /**
     * 易仓仓库代码
     */
    private String ecmWarehouseCode;

    /**
     * 倍思奇仓库代码
     */
    private String bsqWarehouseCode;

    /**
     * 邮编
     */
    private String postalCode;

    /**
     * 发票号
     */
    private String invoiceNo;

    /**
     * 易仓服务商代码
     */
    private String ecmVendorCode;

    /**
     * 倍思奇服务商代码
     */
    private String bsqVendorCode;

    /**
     * 账单 sheet 名
     */
    private String sheetName;

    /**
     * 费用类型
     */
    private String feeType;

    /**
     * 费用项
     */
    private String feeItem;

    /**
     * 费用名称
     */
    private String feeName;

    /**
     * 对账单号命中值
     */
    private String reconBillNo;

    /**
     * 对账单号来源字段（账单侧）
     * 账单维度：overseas_warehouse_order_id, platform_order_id, reference_order_id, outbound_order_id
     */
    private String reconBillNoType;

    /**
     * 对账单号来源字段（计提侧）
     * 计提维度：overseas_order_no, platform_order_no, business_code
     */
    private String reconBillNoAccrualField;

    /**
     * item / 物料标识
     */
    private String item;

    /**
     * 计提最小维度/费用项
     */
    private String feeDimension;

    /**
     * 物流承运商
     */
    private String carrier;

    /**
     * 平台订单号
     */
    private String platformOrderNo;

    /**
     * 海外仓SKU
     */
    private String overseasSku;

    /**
     * 海外仓SKU（账单）
     */
    private String overseasSkuBill;

    /**
     * 海外仓SKU（计提）
     */
    private String overseasSkuAccrual;

    /**
     * 出库单号
     */
    private String outboundOrderNo;

    /**
     * 参考单号
     */
    private String referenceOrderNo;

    /**
     * 海外仓单号
     */
    private String overseasOrderNo;

    /**
     * ISA
     */
    private String isaNo;

    /**
     * ARN号
     */
    private String arnNo;

    /**
     * 跟踪号
     */
    private String trackingNo;

    /**
     * PENDING|PROCESSING|SUCCESS|FAILED|RESET
     */
    private String status;

    /**
     * 归档状态：0-正常, 1-待归档, 2-已归档
     */
    private Integer archiveStatus;

    /**
     * 对账触发批次标识/幂等键
     */
    private String processToken;

    /**
     * 计费数量-账单
     */
    private BigDecimal qtyBill;

    /**
     * 计费数量-计提
     */
    private BigDecimal qtyAccrual;

    /**
     * 计费数量差异
     */
    private BigDecimal qtyDiff;

    /**
     * 箱数-账单
     */
    private BigDecimal boxBill;

    /**
     * 箱数-计提
     */
    private BigDecimal boxAccrual;

    /**
     * 箱数差异
     */
    private BigDecimal boxDiff;

    /**
     * 托数（账单）
     */
    private BigDecimal palletCountBill;

    /**
     * 托数（计提）
     */
    private BigDecimal palletCountAccrual;

    /**
     * 贴标数
     */
    private Long labelCount;

    /**
     * SKU数-账单
     */
    private BigDecimal skuBill;

    /**
     * SKU数-计提
     */
    private BigDecimal skuAccrual;

    /**
     * SKU数差异
     */
    private BigDecimal skuDiff;

    /**
     * 长-账单(统一单位后)
     */
    private BigDecimal lengthBill;

    /**
     * 长-计提
     */
    private BigDecimal lengthAccrual;

    /**
     * 长差异
     */
    private BigDecimal lengthDiff;

    /**
     * 长使用的单位类型 cm|inch
     */
    private String lengthUnitType;

    /**
     * 宽-账单
     */
    private BigDecimal widthBill;

    /**
     * 宽-计提
     */
    private BigDecimal widthAccrual;

    /**
     * 宽差异
     */
    private BigDecimal widthDiff;

    /**
     * 宽使用的单位类型 cm|inch
     */
    private String widthUnitType;

    /**
     * 高-账单
     */
    private BigDecimal heightBill;

    /**
     * 高-计提
     */
    private BigDecimal heightAccrual;

    /**
     * 高差异
     */
    private BigDecimal heightDiff;

    /**
     * 高使用的单位类型 cm|inch
     */
    private String heightUnitType;

    /**
     * 体积-账单
     */
    private BigDecimal volumeBill;

    /**
     * 体积-计提
     */
    private BigDecimal volumeAccrual;

    /**
     * 体积差异
     */
    private BigDecimal volumeDiff;

    /**
     * 体积单位类型 cm3|inch3
     */
    private String volumeUnitType;

    /**
     * 重量-账单
     */
    private BigDecimal weightBill;

    /**
     * 重量-计提
     */
    private BigDecimal weightAccrual;

    /**
     * 重量差异
     */
    private BigDecimal weightDiff;

    /**
     * 重量单位类型 kg|lbs
     */
    private String weightUnitType;

    /**
     * 单价-账单
     */
    private BigDecimal unitPriceBill;

    /**
     * 单价-计提
     */
    private BigDecimal unitPriceAccrual;

    /**
     * 单价差异
     */
    private BigDecimal unitPriceDiff;

    /**
     * 金额-账单
     */
    private BigDecimal amountBill;

    /**
     * 金额-计提
     */
    private BigDecimal amountAccrual;

    /**
     * 金额差异
     */
    private BigDecimal amountDiff;

    /**
     * 账单币种
     */
    private String billCurrency;

    /**
     * 计提币种
     */
    private String accrualCurrency;

    /**
     * 展示用统一币种（优先账单，其次计提）
     */
    private String currency;

    /**
     * 费用中类
     */
    private String feeSubCategory;

    /**
     * 分区-账单
     */
    private String zoneBill;

    /**
     * 分区-计提
     */
    private String zoneAccrual;

    /**
     * 下单时间
     */
    private Date orderTime;

    /**
     * 预计提货时间
     */
    private Date estimatedPickupTime;

    /**
     * 发货时间
     */
    private Date shippingTime;

    /**
     * 海外仓出库时间
     */
    private Date overseasOutboundTime;

    /**
     * 签收时间
     */
    private Date receiptTime;

    /**
     * 暂存天数
     */
    private Integer storageDays;

    /**
     * 销售渠道
     */
    private String salesChannel;

    /**
     * 客户退货单号
     */
    private String customerReturnOrderId;

    /**
     * 尺寸文本
     */
    private String dimensions;

    /**
     * 三边和
     */
    private String threeSideSumCm;

    /**
     * 规格
     */
    private String specification;

    /**
     * 计费重
     */
    private BigDecimal chargeableWeight;

    /**
     * 收件国家
     */
    private String recipientCountry;

    /**
     * 渠道
     */
    private String channel;

    /**
     * 燃油费率-账单
     */
    private BigDecimal fuelBill;

    /**
     * 燃油费率-计提
     */
    private BigDecimal fuelAccrual;

    /**
     * 付款公司
     */
    private String payCompany;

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
     * 运输方式
     */
    private String transportMode;

    /**
     * 物流渠道
     */
    private String transportChannel;

    /**
     * 柜型
     */
    private String containerType;

    /**
     * 柜型（账单）
     */
    private String containerTypeBill;

    /**
     * 柜型（计提）
     */
    private String containerTypeAccrual;

    /**
     * 品线
     */
    private String productLine;

    /**
     * 一级类目
     */
    private String categoryLevel1;

    /**
     * 三级类目
     */
    private String categoryLevel3;

    /**
     * Model
     */
    private String model;

    /**
     * 订单数量
     */
    private BigDecimal orderQuantity;

    /**
     * 店铺编码
     */
    private String shopCode;

    /**
     * 店铺名称
     */
    private String shopName;

    /**
     * 店铺主体
     */
    private String shopEntity;

    /**
     * 关键业务单号
     */
    private String keyBusinessCode;

    /**
     * 库龄（天）
     */
    private Long storageAgeDays;

    /**
     * 库龄段
     */
    private String inventoryAgeBucket;

    /**
     * 费用大类
     */
    private String feeCategory;

    /**
     * 倍思奇1级费项编码
     */
    private String bsqFeeLevel1Code;

    /**
     * 倍思奇2级费项编码
     */
    private String bsqFeeLevel2Code;

    /**
     * 倍思奇3级费项编码
     */
    private String bsqFeeLevel3Code;

    /**
     * 差异标签（多值拼接）
     */
    private String diffFlag;

    /**
     * 备注/留痕
     */
    private String note;

    /**
     * 创建时间
     */
    private Date createdTime;

    /**
     * 创建人
     */
    private String createdBy;

    /**
     * 更新时间
     */
    private Date updatedTime;

    /**
     * 更新人
     */
    private String updatedBy;

    /**
     * 逻辑删除 0/1
     */
    private Integer isDeleted;

    /**
     * 归档时间
     */
    private Date archivedTime;

    /**
     * 归档批次ID
     */
    private String archivedBatchId;

    /**
     * 是否用户打标：0-否, 1-是
     */
    private Integer userTagged;
}