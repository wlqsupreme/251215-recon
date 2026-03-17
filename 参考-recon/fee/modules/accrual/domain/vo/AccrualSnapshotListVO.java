package org.bsq.tms.fee.modules.accrual.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.util.Date;

/**
 * 计提快照列表展示对象
 */
@Data
@Schema(description = "计提快照列表数据")
public class AccrualSnapshotListVO {

    // =============== 计提快照基础信息 ===============

    @Schema(description = "计提快照ID", example = "101")
    private Long accrualId;

    @Schema(description = "明细ID", example = "1001")
    private Long detailId;

    @Schema(description = "是否计提状态(SUCCESS/PENDING/FAILED)", example = "SUCCESS")
    private String status;

    @Schema(description = "规则版本号", example = "RULE_V1")
    private String ruleVersion;

    @Schema(description = "创建时间", example = "2025-10-02T08:30:00Z")
    private Date createdTime;

    @Schema(description = "计算完成时间", example = "2025-10-02T09:15:00Z")
    private Date calcTime;

    @Schema(description = "最近更新时间", example = "2025-10-02T09:20:00Z")
    private Date updatedTime;

    @Schema(description = "备注信息", example = "批量任务成功")
    private String remark;

    // =============== IMS出入库数据来源字段 ===============

    @Schema(description = "仓库代码", example = "PW-CATOR01")
    private String warehouseCode;

    @Schema(description = "销售渠道", example = "Best Buy-3P")
    private String channel;

    @Schema(description = "物流承运商", example = "FDEG")
    private String carrier;

    @Schema(description = "运输方式", example = "快递")
    private String transportMode;

    @Schema(description = "物流渠道", example = "BBY-FEDEX-富勒")
    private String transportChannel;

    @Schema(description = "计提数量", example = "100")
    private Integer quantity;

    @Schema(description = "海外仓SKU", example = "EMDS0923Hnn001")
    private String overseasSku;

    @Schema(description = "Item", example = "EMDS0923Hnn001")
    private String itemCode;

    @Schema(description = "业务单号", example = "BC25062770084")
    private String businessCode;

    @Schema(description = "出库单号", example = "BC25062770084")
    private String systemOutboundNo;

    @Schema(description = "海外仓订单号", example = "PM-250627-0118")
    private String overseasOrderNo;

    @Schema(description = "平台订单号", example = "260267311-A")
    private String platformOrderNo;

    @Schema(description = "柜数", example = "2")
    private Integer containerCount;

    @Schema(description = "柜型", example = "40尺柜")
    private String containerType;

    @Schema(description = "物流运单号", example = "882323")
    private String trackingNo;

    @Schema(description = "产品标")
    private String productLabel;

    @Schema(description = "外箱标")
    private String outerLabel;

    @Schema(description = "托盘标")
    private String palletLabel;

    @Schema(description = "超长托盘标")
    private String overLengthPalletLabel;

    @Schema(description = "箱数")
    private Integer boxCount;

    @Schema(description = "付款的时间")
    private Date paymentTime;

    @Schema(description = "海外仓出库时间")
    private Date overseasOutboundTime;

    @Schema(description = "托数", example = "xxx")
    private Integer palletCount;

    @Schema(description = "超长托数", example = "xxx")
    private Integer extraPalletCount;

    @Schema(description = "总标签数", example = "xxx")
    private Integer allLabelCount;

    // =============== 天机日库龄报表来源字段 ===============

    @Schema(description = "计费时间", example = "2025-10-01")
    private String billingDate;

    @Schema(description = "仓租费库龄", example = "20")
    private Integer rentAge;

    @Schema(description = "仓租费体积", example = "34.0000")
    private BigDecimal volumeCbm;

    // =============== TMS处理来源字段 ===============

    @Schema(description = "国家", example = "US")
    private String country;

    @Schema(description = "付款公司", example = "深圳倍思奇创新科技")
    private String payCompany;

    @Schema(description = "服务商", example = "德威海外仓（美国）")
    private String serviceProvider;

    @Schema(description = "物流服务商", example = "WHS-001")
    private String logisticsServiceProvider;// 保留字段 logistics_service_provider

    @Schema(description = "仓库名称", example = "PW-CATOR01")
    private String warehouseName;

    @Schema(description = "一级业务类型", example = "出库")
    private String bizTypeLevel1;

    @Schema(description = "二级业务类型", example = "销售出库")
    private String bizTypeLevel2;

    @Schema(description = "三级业务类型")
    private String bizTypeLevel3;

    @Schema(description = "店铺名称", example = "PLG-US 店铺")
    private String shopName;

    @Schema(description = "店铺主体", example = "深圳倍思奇创新科技")
    private String shopMainBody;

    @Schema(description = "订单数量", example = "100")
    private Integer orderQuantity;

    @Schema(description = "费用大类", example = "仓租费")
    private String feeTypeLevel1;

    @Schema(description = "费用中类", example = "仓租")
    private String feeTypeLevel2;

    @Schema(description = "费用小类", example = "基础仓租")
    private String feeTypeLevel3;

    @Schema(description = "费用单价", example = "123.45")
    private BigDecimal unitPrice;

    @Schema(description = "费用金额", example = "12345.6700")
    private BigDecimal amount;

    @Schema(description = "库内收费标准（工时/件）", example = "工时")
    private String rateStandard;

    @Schema(description = "价格表ID", example = "PRICE_TABLE_001")
    private String priceTableId;

    @Schema(description = "币种", example = "USD")
    private String currency;

    @Schema(description = "分区", example = "8区")
    private String zoneCode;

    @Schema(description = "库龄段", example = "0-30天")
    private String rentAgeBucket;

    @Schema(description = "费用计提最小维度", example = "仓库+SKU+库龄段")
    private String feeDimension;

    // =============== 商品维度信息（通过 item_code 关联 base_system_goods） ===============

    @Schema(description = "品线", example = "家居线")
    private String productLine;

    @Schema(description = "一级类目", example = "家居类 Home")
    private String categoryLevel1;

    @Schema(description = "三级类目", example = "实用推车 Utility Cart")
    private String categoryLevel3;

    @Schema(description = "Model", example = "HDNS-7")
    private String model;

    @Schema(description = "商品长", example = "1.3")
    private BigDecimal productLength;

    @Schema(description = "商品宽", example = "3.2")
    private BigDecimal productWidth;

    @Schema(description = "商品高", example = "5.4")
    private BigDecimal productHeight;

    @Schema(description = "长度单位", example = "cm")
    private String lengthUnit;

    @Schema(description = "商品重量", example = "4.3")
    private BigDecimal weightKg;

    @Schema(description = "重量单位", example = "kg")
    private String weightUnit;

    @Schema(description = "产品规格")
    private String productSpecification;

    // =============== 其他来源字段 ===============

    @Schema(description = "WMS创建时间")
    private Date wmsCreatedTime;

    @Schema(description = "签收时间")
    private Date receiptTime;

    @Schema(description = "异常类型", example = "CANCEL")
    private String issueType;

    @Schema(description = "是否计提")
    private String isAccrual;

    @Schema(description = "库存分摊数量", example = "1")
    private BigDecimal rentAllocationQuantity;

    private Integer totalProductLabel;

    private Integer totalOuterLabel;

    private Integer totalPalletLabel;

    private Integer allPalletCount;

    private String isa;

    private String fcCode;
}