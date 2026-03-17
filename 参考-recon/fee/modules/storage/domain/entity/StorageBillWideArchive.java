package org.bsq.tms.fee.modules.storage.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.util.Date;

/**
 * 账单归档表
 *
 * @TableName storage_bill_wide_archive
 */
@TableName(value = "storage_bill_wide_archive")
@Data
public class StorageBillWideArchive {
    /**
     * 主键ID
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 原始记录ID（来自storage_bill_wide）
     */
    private Long originalId;

    /**
     * 归档批次ID（UUID）
     */
    private String archiveBatchId;

    /**
     * 业务主键
     */
    private String businessKey;

    /**
     * 归档原因：DUPLICATE_BATCH/MANUAL
     */
    private String archiveReason;

    /**
     * 归档时间
     */
    private Date archiveTime;

    /**
     * 归档状态：0-正常, 1-待归档, 2-已归档
     */
    private Integer archiveStatus;

    /**
     * 业务月份 (YYYY-MM)
     */
    private String month;

    /**
     * 计费日期
     */
    private String billingDate;

    /**
     * 计费时间
     */
    private Date billingTime;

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
     * 暂存天数
     */
    private Long tempStorageDays;

    /**
     * 服务商名称
     */
    private String vendorName;


    /**
     * 服务商名称
     */
    private String vendorCode;

    /**
     * Sheet名称描述
     */
    private String sheetName;

    /**
     * 发票号
     */
    private String invoiceNo;

    /**
     * 国家代码
     */
    private String countryCode;

    /**
     * 销售渠道
     */
    private String salesChannel;

    /**
     * 仓库名称
     */
    private String warehouseName;

    /**
     * 收件国家二字码
     */
    private String recipientCountryCode;

    /**
     * 收件邮编
     */
    private String recipientPostalCode;

    /**
     * 分区
     */
    private String recipientZone;

    /**
     * 仓点
     */
    private String warehousePoint;

    /**
     * 客户退货单号
     */
    private String customerReturnOrderId;

    /**
     * 海外仓单号
     */
    private String overseasWarehouseOrderId;

    /**
     * 参考单号
     */
    private String referenceOrderId;

    /**
     * 出库单号
     */
    private String outboundOrderId;

    /**
     * 平台订单号
     */
    private String platformOrderId;

    /**
     * 跟踪号
     */
    private String trackingNumber;

    /**
     * ISA产品状态
     */
    private String isaProductStatus;

    /**
     * 产品状态
     */
    private String productStatus;

    /**
     * 海外仓SKU
     */
    private String overseasSku;

    /**
     * 产品名称
     */
    private String productName;

    /**
     * 柜型
     */
    private String containerType;

    /**
     * 托数
     */
    private Long palletCount;

    /**
     * 贴标数
     */
    private Long labelCount;

    /**
     * 托盘标签数
     */
    private Integer palletLabelCount;

    /**
     * 产品标签数
     */
    private Integer productLabelCount;

    /**
     * 箱标签数
     */
    private Integer boxLabelCount;

    /**
     * 其他标签
     */
    private Long otherLabel;

    /**
     * A4纸标签
     */
    private Long a4Label;

    /**
     * SKU数量
     */
    private Long skuQuantity;

    /**
     * 件数
     */
    private Long pieceCount;

    /**
     * 库龄(天)
     */
    private Long storageAgeDays;

    /**
     * 箱数
     */
    private Long boxCount;

    /**
     * 长(cm)
     */
    private BigDecimal lengthCm;

    /**
     * 宽(cm)
     */
    private BigDecimal widthCm;

    /**
     * 高(cm)
     */
    private BigDecimal heightCm;

    /**
     * 尺寸 (cm) - 文本描述
     */
    private String dimensionsCmText;

    /**
     * 重量(KG)
     */
    private BigDecimal weightKg;

    /**
     * 三边和(cm)
     */
    private String threeSideSumCm;

    /**
     * 规格
     */
    private String specification;

    /**
     * 尺寸(inch)-文本描述
     */
    private String dimensionsInchText;

    /**
     * 长(in)
     */
    private BigDecimal lengthIn;

    /**
     * 宽(in)
     */
    private BigDecimal widthIn;

    /**
     * 高(in)
     */
    private BigDecimal heightIn;

    /**
     * 计费重(KG)
     */
    private BigDecimal chargeableWeightKg;

    /**
     * 处理结果
     */
    private String processingResult;

    /**
     * 是否拍照
     */
    private String isPhotographed;

    /**
     * 拍照数量
     */
    private String photoQuantity;

    /**
     * 渠道名称
     */
    private String channelName;

    /**
     * 燃油附加费
     */
    private String fuelSurcharge;

    /**
     * 单价
     */
    private BigDecimal unitPrice;

    /**
     * 金额
     */
    private BigDecimal amount;

    /**
     * 币种
     */
    private String currency;

    /**
     * 费用项
     */
    private String feeItem;

    /**
     * 费用类型
     */
    private String feeType;

    /**
     * 费用名称
     */
    private String feeName;

    /**
     * 计费单位
     */
    private String billingUnit;

    /**
     * 类型
     */
    private String feeCategoryType;

    /**
     * 状态
     */
    private String feeStatus;

    /**
     * 费用大类
     */
    private String feeMajorCategory;

    /**
     * 费用-种类
     */
    private String feeSubCategory;

    /**
     * 费用小类
     */
    private String feeMinorCategory;

    /**
     * 费用计提最小维度
     */
    private String accrualMinDimension;

    /**
     * 财务分类-24
     */
    private String financialCategory24;

    /**
     * 计提费用
     */
    private String accruedFeeAmount;

    /**
     * Model
     */
    private String model;

    /**
     * Item
     */
    private String item;

    /**
     * ETL处理批次ID
     */
    private String etlBatchId;

    /**
     * 导入记录id
     */
    private Long recordId;

    /**
     * 导入年月（日期格式，存储年月第一天）
     */
    private Date importYearMonth;

    /**
     * Excel原始行号（用于保持导入顺序）
     */
    private Integer excelRowNumber;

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
    /**
     * 体积（立方厘米）
     */
    private BigDecimal volumeCm3;
    /**
     * 体积（立方英寸）
     */
    private BigDecimal volumeIn3;
    /**
     * 体积（立方米）
     */
    private BigDecimal volumeM3;
    /**
     * 重量（磅）
     */
    private BigDecimal weightLbs;

    /**
     * 数据来源, api 或者 excel
     */
    private String dataSource;
}