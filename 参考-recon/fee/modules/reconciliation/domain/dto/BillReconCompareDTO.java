package org.bsq.tms.fee.modules.reconciliation.domain.dto;

import lombok.Data;
import org.bsq.tms.common.log.annotation.ChangeField;
import org.bsq.tms.common.log.annotation.ChangeObject;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * 账单对账对比DTO - 用于操作日志记录
 * 封装 StorageBillWide 和 FeeAccrualDetail 的数据
 *
 * @author tms
 * @since 2025-01-XX
 */
@Data
@ChangeObject
public class BillReconCompareDTO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ChangeField(name = "对账记录ID", primaryKey = true, order = 0)
    private Long reconBillViewId;

    @ChangeField(name = "账单明细", compare = true, renderAsTable = true, order = 1)
    private List<StorageBillWideDTO> billItems;

    @ChangeField(name = "计提明细", compare = true, renderAsTable = true, order = 1)
    private List<FeeAccrualDetailDTO> detailItems;

    @Data
    @ChangeObject
    public static class StorageBillWideDTO {
        // StorageBillWide 字段
        @ChangeField(name = "账单ID", primaryKey = true, order = 0)
        private Long billId;

        @ChangeField(name = "业务月份", compare = true, order = 1)
        private String month;

        @ChangeField(name = "计费日期", compare = true, order = 2)
        private String billingDate;

        @ChangeField(name = "下单时间", compare = true, order = 4)
        private String orderTime;

        @ChangeField(name = "预计提货时间", compare = true, order = 5)
        private String estimatedPickupTime;

        @ChangeField(name = "发货时间", compare = true, order = 6)
        private String shippingTime;

        @ChangeField(name = "暂存天数", compare = true, order = 7)
        private Long tempStorageDays;

        @ChangeField(name = "服务商名称", compare = true, order = 8)
        private String vendorName;

        @ChangeField(name = "服务商代码", compare = true, order = 9)
        private String vendorCode;

        @ChangeField(name = "Sheet名称", compare = true, order = 10)
        private String sheetName;

        @ChangeField(name = "发票号", compare = true, order = 11)
        private String invoiceNo;

        @ChangeField(name = "国家代码", compare = true, order = 12)
        private String countryCode;

        @ChangeField(name = "销售渠道", compare = true, order = 13)
        private String salesChannel;

        @ChangeField(name = "仓库名称", compare = true, order = 14)
        private String warehouseName;

        @ChangeField(name = "收件国家二字码", compare = true, order = 15)
        private String recipientCountryCode;

        @ChangeField(name = "收件邮编", compare = true, order = 16)
        private String recipientPostalCode;

        @ChangeField(name = "分区", compare = true, order = 17)
        private String recipientZone;

        @ChangeField(name = "仓点", compare = true, order = 18)
        private String warehousePoint;

        @ChangeField(name = "客户退货单号", compare = true, order = 19)
        private String customerReturnOrderId;

        @ChangeField(name = "海外仓单号", compare = true, order = 20)
        private String overseasWarehouseOrderId;

        @ChangeField(name = "参考单号", compare = true, order = 21)
        private String referenceOrderId;

        @ChangeField(name = "出库单号", compare = true, order = 22)
        private String outboundOrderId;

        @ChangeField(name = "平台订单号", compare = true, order = 23)
        private String platformOrderId;

        @ChangeField(name = "跟踪号", compare = true, order = 24)
        private String trackingNumber;

        @ChangeField(name = "ISA产品状态", compare = true, order = 25)
        private String isaProductStatus;

        @ChangeField(name = "产品状态", compare = true, order = 26)
        private String productStatus;

        @ChangeField(name = "海外仓SKU", compare = true, order = 27)
        private String overseasSku;

        @ChangeField(name = "产品名称", compare = true, order = 28)
        private String productName;

        @ChangeField(name = "柜型", compare = true, order = 29)
        private String containerType;

        @ChangeField(name = "托数", compare = true, order = 30)
        private Long palletCount;

        @ChangeField(name = "贴标数", compare = true, order = 31)
        private String labelCount;

        @ChangeField(name = "托盘标签数", compare = true, order = 32)
        private Integer palletLabelCount;

        @ChangeField(name = "产品标签数", compare = true, order = 33)
        private Integer productLabelCount;

        @ChangeField(name = "箱标签数", compare = true, order = 34)
        private Integer boxLabelCount;

        @ChangeField(name = "SKU数量", compare = true, order = 35)
        private Long skuQuantity;

        @ChangeField(name = "件数", compare = true, order = 36)
        private Long pieceCount;

        @ChangeField(name = "库龄(天)", compare = true, order = 37)
        private Long storageAgeDays;

        @ChangeField(name = "箱数", compare = true, order = 38)
        private Long boxCount;

        @ChangeField(name = "长(cm)", compare = true, order = 39)
        private BigDecimal lengthCm;

        @ChangeField(name = "宽(cm)", compare = true, order = 40)
        private BigDecimal widthCm;

        @ChangeField(name = "高(cm)", compare = true, order = 41)
        private BigDecimal heightCm;

        @ChangeField(name = "尺寸(cm)", compare = true, order = 42)
        private String dimensionsCmText;

        @ChangeField(name = "重量(KG)", compare = true, order = 43)
        private BigDecimal weightKg;

        @ChangeField(name = "三边和(cm)", compare = true, order = 44)
        private String threeSideSumCm;

        @ChangeField(name = "规格", compare = true, order = 45)
        private String specification;

        @ChangeField(name = "尺寸(inch)", compare = true, order = 46)
        private String dimensionsInchText;

        @ChangeField(name = "长(in)", compare = true, order = 47)
        private BigDecimal lengthIn;

        @ChangeField(name = "宽(in)", compare = true, order = 48)
        private BigDecimal widthIn;

        @ChangeField(name = "高(in)", compare = true, order = 49)
        private BigDecimal heightIn;

        @ChangeField(name = "计费重(KG)", compare = true, order = 50)
        private BigDecimal chargeableWeightKg;

        @ChangeField(name = "处理结果", compare = true, order = 51)
        private String processingResult;

        @ChangeField(name = "是否拍照", compare = true, order = 52)
        private String isPhotographed;

        @ChangeField(name = "拍照数量", compare = true, order = 53)
        private String photoQuantity;

        @ChangeField(name = "渠道名称", compare = true, order = 54)
        private String channelName;

        @ChangeField(name = "燃油附加费", compare = true, order = 55)
        private String fuelSurcharge;

        @ChangeField(name = "单价", compare = true, order = 56)
        private BigDecimal unitPrice;

        @ChangeField(name = "金额", compare = true, order = 57)
        private BigDecimal amount;

        @ChangeField(name = "币种", compare = true, order = 58)
        private String currency;

        @ChangeField(name = "费用项", compare = true, order = 59)
        private String feeItem;

        @ChangeField(name = "费用类型", compare = true, order = 60)
        private String feeType;

        @ChangeField(name = "费用名称", compare = true, order = 61)
        private String feeName;

        @ChangeField(name = "计费单位", compare = true, order = 62)
        private String billingUnit;

        @ChangeField(name = "类型", compare = true, order = 63)
        private String feeCategoryType;

        @ChangeField(name = "费用大类", compare = true, order = 65)
        private String feeMajorCategory;

        @ChangeField(name = "费用-种类", compare = true, order = 66)
        private String feeSubCategory;

        @ChangeField(name = "费用小类", compare = true, order = 67)
        private String feeMinorCategory;

        @ChangeField(name = "费用计提最小维度", compare = true, order = 68)
        private String accrualMinDimension;

        @ChangeField(name = "财务分类-24", compare = true, order = 69)
        private String financialCategory24;

        @ChangeField(name = "计提费用", compare = true, order = 70)
        private String accruedFeeAmount;

        @ChangeField(name = "Model", compare = true, order = 71)
        private String model;

        @ChangeField(name = "Item", compare = true, order = 72)
        private String item;

        @ChangeField(name = "体积(立方厘米)", compare = true, order = 83)
        private BigDecimal volumeCm3;

        @ChangeField(name = "体积(立方英寸)", compare = true, order = 84)
        private BigDecimal volumeIn3;

        @ChangeField(name = "重量(磅)", compare = true, order = 85)
        private BigDecimal weightLbs;


    }

    @Data
    @ChangeObject
    public static class FeeAccrualDetailDTO {
        // FeeAccrualDetail 字段
        @ChangeField(name = "计提ID", primaryKey = true, order = 93)
        private Long accrualId;

        @ChangeField(name = "计费日期", compare = true, order = 94)
        private String billingDate;

        @ChangeField(name = "国家", compare = true, order = 95)
        private String country;

        @ChangeField(name = "付款公司", compare = true, order = 96)
        private String payCompany;

        @ChangeField(name = "服务商", compare = true, order = 97)
        private String serviceProvider;

        @ChangeField(name = "仓库代码", compare = true, order = 98)
        private String warehouseCode;

        @ChangeField(name = "ISA", compare = true, order = 99)
        private String isa;

        @ChangeField(name = "FC代码", compare = true, order = 100)
        private String fcCode;

        @ChangeField(name = "仓库名称", compare = true, order = 101)
        private String warehouseName;

        @ChangeField(name = "店铺编码", compare = true, order = 102)
        private String shopCode;

        @ChangeField(name = "销售渠道", compare = true, order = 103)
        private String channel;

        @ChangeField(name = "一级业务类型", compare = true, order = 104)
        private String bizTypeLevel1;

        @ChangeField(name = "二级业务类型", compare = true, order = 105)
        private String bizTypeLevel2;

        @ChangeField(name = "三级业务类型", compare = true, order = 106)
        private String bizTypeLevel3;

        @ChangeField(name = "物流承运商", compare = true, order = 107)
        private String carrier;

        @ChangeField(name = "物流服务商", compare = true, order = 108)
        private String logisticsSupplier;

        @ChangeField(name = "运输方式", compare = true, order = 109)
        private String transportMode;

        @ChangeField(name = "系统出库单号", compare = true, order = 110)
        private String systemOutboundNo;

        @ChangeField(name = "海外仓订单号", compare = true, order = 111)
        private String overseasOrderNo;

        @ChangeField(name = "平台订单号", compare = true, order = 112)
        private String platformOrderNo;

        @ChangeField(name = "海外仓单号", compare = true, order = 91)
        private String overseasWarehouseNo;

        @ChangeField(name = "海外仓SKU", compare = true, order = 113)
        private String aoverseasSku;

        @ChangeField(name = "SKU数量", compare = true, order = 114)
        private Integer skuCount;

        @ChangeField(name = "ITEM", compare = true, order = 115)
        private String itemCode;

        @ChangeField(name = "Model", compare = true, order = 116)
        private String model;

        @ChangeField(name = "计提数量", compare = true, order = 117)
        private Integer quantity;

        @ChangeField(name = "订单数量", compare = true, order = 118)
        private Integer orderQuantity;

        @ChangeField(name = "库存分摊数量", compare = true, order = 119)
        private BigDecimal rentAllocationQuantity;

        @ChangeField(name = "仓租库龄", compare = true, order = 120)
        private Integer rentAge;

        @ChangeField(name = "库龄段", compare = true, order = 121)
        private String rentAgeBucket;

        @ChangeField(name = "体积(m3)", compare = true, order = 122)
        private BigDecimal volumeCbm;

        @ChangeField(name = "重量(kg)", compare = true, order = 123)
        private BigDecimal weightKg;

        @ChangeField(name = "库内收费标准", compare = true, order = 124)
        private String rateStandard;

        @ChangeField(name = "一级费用类型", compare = true, order = 125)
        private String feeTypeLevel1;

        @ChangeField(name = "二级费用类型", compare = true, order = 126)
        private String feeTypeLevel2;

        @ChangeField(name = "三级费用类型", compare = true, order = 127)
        private String feeTypeLevel3;

        @ChangeField(name = "费用计提最小维度", compare = true, order = 128)
        private String feeDimension;

        @ChangeField(name = "费用单价", compare = true, order = 129)
        private BigDecimal unitPrice;

        @ChangeField(name = "费用金额", compare = true, order = 130)
        private BigDecimal amount;

        @ChangeField(name = "物流渠道", compare = true, order = 131)
        private String transportChannel;

        @ChangeField(name = "柜数", compare = true, order = 132)
        private Integer containerCount;

        @ChangeField(name = "柜型", compare = true, order = 133)
        private String containerType;

        @ChangeField(name = "物流运单号", compare = true, order = 134)
        private String trackingNo;

        @ChangeField(name = "产品标", compare = true, order = 135)
        private String productLabel;

        @ChangeField(name = "外箱标", compare = true, order = 136)
        private String outerLabel;

        @ChangeField(name = "托盘数", compare = true, order = 137)
        private Integer palletCount;

        @ChangeField(name = "产品标", compare = true, order = 138)
        private Integer extraPalletCount;

        @ChangeField(name = "托盘标", compare = true, order = 139)
        private Integer palletLabel;

        @ChangeField(name = "超长托盘标", compare = true, order = 140)
        private Integer overlengthPalletLabel;

        @ChangeField(name = "箱数", compare = true, order = 141)
        private Integer boxCount;

        @ChangeField(name = "海外仓出库时间", compare = true, order = 142)
        private String overseasOutboundTime;

        @ChangeField(name = "付款时间", compare = true, order = 143)
        private String paymentTime;

        @ChangeField(name = "计算公式描述", compare = true, order = 146)
        private String calcFormula;

        @ChangeField(name = "币种", compare = true, order = 147)
        private String currency;

        @ChangeField(name = "分区", compare = true, order = 148)
        private String zoneCode;
    }

}

