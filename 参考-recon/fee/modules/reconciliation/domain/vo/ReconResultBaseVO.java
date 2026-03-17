package org.bsq.tms.fee.modules.reconciliation.domain.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 对账通用结果 VO（分页/导出共用，字段为分页与导出并集）
 * 编码与名称同时返回：业务/费用多级均保留 code + name
 */
@Data
@Schema(description = "对账结果（分页/导出通用字段）")
public class ReconResultBaseVO {

    @Schema(description = "主键ID / 明细ID")
    private Long id;

    @Schema(description = "账单源表ID")
    private Long storageBillWideId;

    @Schema(description = "计提快照ID")
    private Long snapshotId;

    @Schema(description = "计提源表ID")
    private Long feeAccrualDetailId;

    @Schema(description = "计提源表ID列表（逗号分隔）")
    private String feeAccrualDetailIds;

    @Schema(description = "服务商简称")
    private String providerShortName;

    @Schema(description = "仓库代码")
    private String warehouseCode;

    @Schema(description = "仓库名称")
    private String warehouseName;

    @JsonFormat(pattern = "yyyy-MM-dd")
    @Schema(description = "计费时间")
    private LocalDate billingDate;

    @JsonFormat(pattern = "yyyy-MM-dd")
    @Schema(description = "计提日期")
    private LocalDate accrualDate;

    @Schema(description = "业务编码（计提头）")
    private String businessCode;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Schema(description = "计提时间")
    private LocalDateTime accrualTime;

    @Schema(description = "易仓仓库代码")
    private String ecmWarehouseCode;

    @Schema(description = "倍思奇仓库代码")
    private String bsqWarehouseCode;

    @Schema(description = "邮编")
    private String postalCode;

    @Schema(description = "发票号")
    private String invoiceNo;

    @Schema(description = "易仓服务商代码")
    private String ecmVendorCode;

    @Schema(description = "倍思奇服务商代码")
    private String bsqVendorCode;

    @Schema(description = "账单 sheet 名")
    private String sheetName;

    @Schema(description = "费用类型（编码）")
    private String feeType;

    @Schema(description = "费用类型名称")
    private String feeTypeName;

    @Schema(description = "费用项")
    private String feeItem;

    @Schema(description = "费用名称")
    private String feeName;

    @Schema(description = "对账单号命中值")
    private String reconBillNo;

    @Schema(description = "对账单号来源字段")
    private String reconBillNoType;

    @Schema(description = "item / 物料标识")
    private String item;

    @Schema(description = "二级费用/费用中类（编码）")
    private String feeSubCategory;

    @Schema(description = "二级费用/费用中类名称")
    private String feeSubCategoryName;

    @Schema(description = "费用大类（编码）")
    private String feeCategory;

    @Schema(description = "费用大类名称")
    private String feeCategoryName;

    @Schema(description = "费用计提/费用计提最小维度/费用项（编码）")
    private String feeDimension;

    @Schema(description = "费用计提/费用计提最小维度/费用项名称")
    private String feeDimensionName;

    @Schema(description = "物流承运商")
    private String carrier;

    @Schema(description = "平台订单号")
    private String platformOrderNo;

    @Schema(description = "海外仓SKU")
    private String overseasSku;

    @Schema(description = "海外仓SKU（账单）")
    private String overseasSkuBill;

    @Schema(description = "海外仓SKU（计提）")
    private String overseasSkuAccrual;

    @Schema(description = "出库单号")
    private String outboundOrderNo;

    @Schema(description = "参考单号")
    private String referenceOrderNo;

    @Schema(description = "海外仓单号")
    private String overseasOrderNo;

    @Schema(description = "ISA")
    private String isaNo;

    @Schema(description = "ARN号")
    private String arnNo;

    @Schema(description = "跟踪号")
    private String trackingNo;

    @Schema(description = "状态")
    private String status;

    @Schema(description = "归档状态：0-正常, 1-待归档, 2-已归档")
    private Integer archiveStatus;

    @Schema(description = "对账触发批次标识/幂等键")
    private String processToken;

    @Schema(description = "计费数量-账单")
    private BigDecimal qtyBill;

    @Schema(description = "计费数量-计提")
    private BigDecimal qtyAccrual;

    @Schema(description = "计费数量差异")
    private BigDecimal qtyDiff;

    @Schema(description = "箱数-账单")
    private BigDecimal boxBill;

    @Schema(description = "箱数-计提")
    private BigDecimal boxAccrual;

    @Schema(description = "箱数差异")
    private BigDecimal boxDiff;

    @Schema(description = "托数（账单）")
    private BigDecimal palletCountBill;

    @Schema(description = "托数（计提）")
    private BigDecimal palletCountAccrual;

    @Schema(description = "贴标数")
    private String labelCount;

    @Schema(description = "SKU数-账单")
    private BigDecimal skuBill;

    @Schema(description = "SKU数-计提")
    private BigDecimal skuAccrual;

    @Schema(description = "SKU数差异")
    private BigDecimal skuDiff;

    @Schema(description = "长-账单")
    private BigDecimal lengthBill;

    @Schema(description = "长-计提")
    private BigDecimal lengthAccrual;

    @Schema(description = "长差异")
    private BigDecimal lengthDiff;

    @Schema(description = "长使用的单位类型 cm|inch")
    private String lengthUnitType;

    @Schema(description = "宽-账单")
    private BigDecimal widthBill;

    @Schema(description = "宽-计提")
    private BigDecimal widthAccrual;

    @Schema(description = "宽差异")
    private BigDecimal widthDiff;

    @Schema(description = "宽使用的单位类型 cm|inch")
    private String widthUnitType;

    @Schema(description = "高-账单")
    private BigDecimal heightBill;

    @Schema(description = "高-计提")
    private BigDecimal heightAccrual;

    @Schema(description = "高差异")
    private BigDecimal heightDiff;

    @Schema(description = "高使用的单位类型 cm|inch")
    private String heightUnitType;

    @Schema(description = "体积-账单")
    private BigDecimal volumeBill;

    @Schema(description = "体积-计提")
    private BigDecimal volumeAccrual;

    @Schema(description = "体积差异")
    private BigDecimal volumeDiff;

    @Schema(description = "体积单位类型 cm3|inch3")
    private String volumeUnitType;

    @Schema(description = "重量-账单")
    private BigDecimal weightBill;

    @Schema(description = "重量-计提")
    private BigDecimal weightAccrual;

    @Schema(description = "重量差异")
    private BigDecimal weightDiff;

    @Schema(description = "重量单位类型 kg|lbs")
    private String weightUnitType;

    @Schema(description = "单价-账单")
    private BigDecimal unitPriceBill;

    @Schema(description = "单价-计提")
    private BigDecimal unitPriceAccrual;

    @Schema(description = "单价差异")
    private BigDecimal unitPriceDiff;

    @Schema(description = "金额-账单")
    private BigDecimal amountBill;

    @Schema(description = "金额-计提")
    private BigDecimal amountAccrual;

    @Schema(description = "金额差异")
    private BigDecimal amountDiff;

    @Schema(description = "账单币种")
    private String billCurrency;

    @Schema(description = "计提币种")
    private String accrualCurrency;

    @Schema(description = "币种")
    private String currency;

    @Schema(description = "分区-账单")
    private String zoneBill;

    @Schema(description = "分区-计提")
    private String zoneAccrual;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Schema(description = "下单时间")
    private LocalDateTime orderTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Schema(description = "预计提货时间")
    private LocalDateTime estimatedPickupTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Schema(description = "发货时间")
    private LocalDateTime shippingTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Schema(description = "海外仓出库时间")
    private LocalDateTime overseasOutboundTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Schema(description = "签收时间")
    private LocalDateTime receiptTime;

    @Schema(description = "暂存天数")
    private Integer storageDays;

    @Schema(description = "库龄（天）")
    private Long storageAgeDays;

    @Schema(description = "三边和（cm）")
    private String threeSideSumCm;

    @Schema(description = "规格")
    private String specification;

    @Schema(description = "销售渠道")
    private String salesChannel;

    @Schema(description = "客户退货单号")
    private String customerReturnOrderId;

    @Schema(description = "尺寸文本")
    private String dimensions;

    @Schema(description = "计费重")
    private BigDecimal chargeableWeight;

    @Schema(description = "收件国家")
    private String recipientCountry;

    @Schema(description = "渠道")
    private String channel;

    @Schema(description = "燃油费率-账单")
    private BigDecimal fuelBill;

    @Schema(description = "燃油费率-计提")
    private BigDecimal fuelAccrual;

    @Schema(description = "付款公司")
    private String payCompany;

    @Schema(description = "一级业务类型（编码）")
    private String bizTypeLevel1;

    @Schema(description = "二级业务类型（编码）")
    private String bizTypeLevel2;

    @Schema(description = "三级业务类型（编码）")
    private String bizTypeLevel3;

    @Schema(description = "一级业务类型名称")
    private String bizTypeLevel1Name;

    @Schema(description = "二级业务类型名称")
    private String bizTypeLevel2Name;

    @Schema(description = "三级业务类型名称")
    private String bizTypeLevel3Name;

    @Schema(description = "运输方式")
    private String transportMode;

    @Schema(description = "运输通道")
    private String transportChannel;

    @Schema(description = "柜型")
    private String containerType;

    @Schema(description = "柜型（账单）")
    private String containerTypeBill;

    @Schema(description = "柜型（计提）")
    private String containerTypeAccrual;

    @Schema(description = "品线")
    private String productLine;

    @Schema(description = "一级类目")
    private String categoryLevel1;

    @Schema(description = "三级类目")
    private String categoryLevel3;

    @Schema(description = "Model")
    private String model;

    @Schema(description = "订单数量")
    private BigDecimal orderQuantity;

    @Schema(description = "店铺编码")
    private String shopCode;

    @Schema(description = "店铺名称")
    private String shopName;

    @Schema(description = "店铺主体")
    private String shopEntity;

    @Schema(description = "关键业务单号")
    private String keyBusinessCode;

    @Schema(description = "库龄段")
    private String inventoryAgeBucket;

    @Schema(description = "备注/留痕")
    private String note;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Schema(description = "创建时间")
    private LocalDateTime createdTime;

    @Schema(description = "创建人")
    private String createdBy;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Schema(description = "更新时间")
    private LocalDateTime updatedTime;

    @Schema(description = "更新人")
    private String updatedBy;

    @Schema(description = "逻辑删除 0/1")
    private Integer isDeleted;

    @Schema(description = "是否用户打标：0-否, 1-是")
    private Integer userTagged;

    @Schema(description = "差异标记名称（系统）（多值拼接name，逗号分隔），CLEARED时返回null")
    private String diffTypeNameSystem;

    @Schema(description = "差异标记名称（用户）（多值拼接name，逗号分隔），CLEARED时返回null")
    private String diffTypeNameUser;

    @Schema(description = "差异标记代码（系统）（多值拼接code，逗号分隔），CLEARED时返回null")
    private String diffTypeCodeSystem;

    @Schema(description = "差异标记代码（用户）（多值拼接code，逗号分隔），CLEARED时返回null")
    private String diffTypeCodeUser;

    @Schema(description = "长度单位（导出兼容字段）")
    private String lengthUnit;

    @Schema(description = "宽度单位（导出兼容字段）")
    private String widthUnit;

    @Schema(description = "高度单位（导出兼容字段）")
    private String heightUnit;

    @Schema(description = "重量单位（导出兼容字段）")
    private String weightUnit;

    @Schema(description = "账单-单位（导出兼容字段）")
    private String unitBill;

    @Schema(description = "订单维度总差额（对账单号）")
    private String totalDiff;
}

