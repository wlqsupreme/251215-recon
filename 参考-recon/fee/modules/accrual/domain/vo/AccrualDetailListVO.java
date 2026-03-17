package org.bsq.tms.fee.modules.accrual.domain.vo;

import com.alibaba.excel.annotation.ExcelIgnore;
import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.format.DateTimeFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.util.Date;

/**
 * 费用计提明细列表展示对象（明细维度分页）
 */
@Data
@Schema(description = "费用计提明细列表数据（明细行维度）")
public class AccrualDetailListVO {

    // =============== 明细表字段 ===============
    @Schema(description = "明细ID", example = "9001")
    @ExcelIgnore
    private Long detailId;

    @Schema(description = "关联的快照ID", example = "101")
    @ExcelIgnore
    private Long accrualId;

    @ExcelIgnore
    @Schema(description = "来源类型", example = "IMS")
    private String sourceType;

    @ExcelIgnore
    @Schema(description = "源单号", example = "IMS-20251001-001")
    private String sourceDocNo;

    @Schema(description = "源明细标识", example = "IMS-DETAIL-001")
    @ExcelIgnore
    private String sourceDetailId;

    @Schema(description = "店铺编码", example = "PLG-US")
    @ExcelIgnore
    private String shopCode;

    @Schema(description = "sku种类数", example = "1")
    @ExcelIgnore
    private Integer skuCount;

    @Schema(description = "计算公式描述", example = "数量*单价")
    @ExcelIgnore
    private String calcFormula;

    @Schema(description = "异常标记（0正常，1异常）", example = "0")
    @ExcelIgnore
    private Integer issueFlag;

    // =============== 快照表字段（关联） ===============
    @Schema(description = "快照状态", example = "SUCCESS")
    @ExcelIgnore
    private String status;

    @Schema(description = "快照计提总金额", example = "12345.6700")
    @ExcelIgnore
    private BigDecimal totalAmount;

    @ExcelProperty(value = "计提状态", order = 56)
    @Schema(description = "是否计提", example = "SYSTEM")
    private String isAccrual;

    @ExcelProperty(value = "规则版本号", order = 100)
    @Schema(description = "规则版本", example = "RULE_V1")
    private String ruleVersion;

    @ExcelProperty(value = "创建时间", order = 100)
    @Schema(description = "创建时间", example = "2025-10-02T09:10:00Z")
    @DateTimeFormat("yyyy-MM-dd HH:mm:ss")
    private Date createdTime;

    @ExcelProperty(value = "计算完成时间", order = 100)
    @DateTimeFormat("yyyy-MM-dd HH:mm:ss")
    private Date calcTime;

    @ExcelProperty(value = "最近更新时间", order = 63)
    @DateTimeFormat("yyyy-MM-dd HH:mm:ss")
    private Date updatedTime;

    @ExcelProperty(value = "备注信息", order = 30)
    private String remark;

    // =============== IMS出入库数据来源字段 ===============

    @ExcelProperty(value = "仓库名称", order = 5)
    private String warehouseCode;

    @ExcelProperty(value = "销售渠道", order = 7)
    private String channel;

    @ExcelProperty(value = "物流承运商", order = 12)
    private String carrier;

    @ExcelProperty(value = "运输方式", order = 13)
    private String transportMode;

    @ExcelProperty(value = "物流渠道", order = 14)
    private String transportChannel;

    @ExcelProperty(value = "计提数量", order = 18)
    private Integer quantity;

    @ExcelProperty(value = "库存分摊数量", order = 18)
    private BigDecimal rentAllocationQuantity;

    @ExcelProperty(value = "海外仓SKU", order = 20)
    private String overseasSku;

    @ExcelProperty(value = "Item", order = 21)
    private String itemCode;

    @ExcelProperty(value = "海外仓订单号", order = 25)
    private String overseasOrderNo;

    @ExcelProperty(value = "业务单号", order = 26)
    private String businessCode;

    @ExcelProperty(value = "出库单号", order = 27)
    private String systemOutboundNo;

    @ExcelProperty(value = "平台订单号", order = 28)
    private String platformOrderNo;

    @ExcelProperty(value = "柜数", order = 29)
    private Integer containerCount;

    @ExcelProperty(value = "柜型", order = 30)
    private String containerType;

    @ExcelProperty(value = "物流运单号", order = 40)
    private String trackingNo;

    @ExcelProperty(value = "产品标", order = 50)
    private String productLabel;

    @ExcelProperty(value = "外箱标", order = 51)
    private String outerLabel;

    @ExcelProperty(value = "托盘标", order = 52)
    private String palletLabel;

    @ExcelProperty(value = "超长托盘标", order = 53)
    private String overLengthPalletLabel;

    @ExcelProperty(value = "托盘数", order = 53)
    private String palletCount;

    @ExcelProperty(value = "超长托盘数", order = 54)
    private String extraPalletCount;

    @ExcelProperty(value = "箱数", order = 54)
    private Integer boxCount;

    @ExcelProperty(value = "产品标总数", order = 54)
    private Integer totalProductLabel;

    @ExcelProperty(value = "外箱标总数", order = 54)
    private Integer totalOuterLabel;

    @ExcelProperty(value = "托唛标总数", order = 54)
    private Integer totalPalletLabel;

    @ExcelProperty(value = "托盘总数", order = 54)
    private Integer allPalletCount;

    @ExcelProperty(value = "标签总数", order = 54)
    private Integer allLabelCount;

    @ExcelProperty(value = "ISA", order = 55)
    private String isa;

    @ExcelProperty(value = "FC CODE", order = 56)
    private String fcCode;

    @ExcelProperty(value = "付款时间", order = 59)
    @DateTimeFormat("yyyy-MM-dd HH:mm:ss")
    private Date paymentTime;

    @ExcelProperty(value = "海外仓出库时间", order = 61)
    @DateTimeFormat("yyyy-MM-dd HH:mm:ss")
    private Date overseasOutboundTime;

    // =============== 天机日库龄报表来源字段 ===============

    @ExcelProperty(value = "计费时间", order = 1)
    @DateTimeFormat("yyyy-MM-dd")
    private Date billingDate;

    @ExcelProperty(value = "仓租费库龄", order = 41)
    private Integer rentAge;

    @ExcelProperty(value = "仓租费体积", order = 43)
    private BigDecimal volumeCbm;

    // =============== TMS处理来源字段 ===============

    @ExcelProperty(value = "国家", order = 2)
    private String country;

    @ExcelProperty(value = "付款公司", order = 3)
    private String payCompany;

    @ExcelProperty(value = "服务商", order = 4)
    private String serviceProvider;

    @ExcelProperty(value = "物流服务商", order = 11)
    private String logisticsServiceProvider;

    @ExcelProperty(value = "一级业务类型", order = 8)
    private String bizTypeLevel1;

    @ExcelProperty(value = "二级业务类型", order = 9)
    private String bizTypeLevel2;

    @ExcelProperty(value = "三级业务类型", order = 10)
    private String bizTypeLevel3;

    @ExcelProperty(value = "店铺名称", order = 23)
    private String shopName;

    @ExcelProperty(value = "店铺主体", order = 24)
    private String shopMainBody;

    @ExcelProperty(value = "订单数量", order = 19)
    private Integer orderQuantity;

    @ExcelProperty(value = "费用大类", order = 31)
    private String feeTypeLevel1;

    @ExcelProperty(value = "费用中类", order = 32)
    private String feeTypeLevel2;

    @ExcelProperty(value = "费用小类", order = 33)
    private String feeTypeLevel3;

    @ExcelProperty(value = "费用单价", order = 35)
    private BigDecimal unitPrice;

    @ExcelProperty(value = "费用金额", order = 36)
    private BigDecimal amount;

    @ExcelProperty(value = "库内收费标准", order = 38)
    private String rateStandard;

    @ExcelProperty(value = "价格表ID", order = 37)
    private String priceTableId;

    @ExcelProperty(value = "币种", order = 38)
    private String currency;

    @ExcelProperty(value = "分区", order = 39)
    private String zoneCode;

    @ExcelProperty(value = "库龄段", order = 42)
    private String rentAgeBucket;

    @ExcelProperty(value = "费用计提最小维度", order = 34)
    private String feeDimension;

    // =============== 商品维度信息 ===============

    @ExcelProperty(value = "品线", order = 15)
    private String productLine;

    @ExcelProperty(value = "一级类目", order = 16)
    private String categoryLevel1;

    @ExcelProperty(value = "三级类目", order = 17)
    private String categoryLevel3;

    @ExcelProperty(value = "Model", order = 22)
    private String model;

    @ExcelProperty(value = "商品长", order = 44)
    private BigDecimal productLength;

    @ExcelProperty(value = "商品宽", order = 45)
    private BigDecimal productWidth;

    @ExcelProperty(value = "商品高", order = 46)
    private BigDecimal productHeight;

    @ExcelProperty(value = "长度单位", order = 47)
    private String lengthUnit;

    @ExcelProperty(value = "商品重量", order = 48)
    private BigDecimal weightKg;

    @ExcelProperty(value = "重量单位", order = 49)
    private String weightUnit;

    @ExcelProperty(value = "产品规格", order = 55)
    private String productSpecification;

    // =============== 其他来源字段 ===============

    @ExcelProperty(value = "WMS创建时间", order = 60)
    @DateTimeFormat("yyyy-MM-dd HH:mm:ss")
    private Date wmsCreatedTime;

    @ExcelProperty(value = "签收时间", order = 62)
    @DateTimeFormat("yyyy-MM-dd HH:mm:ss")
    private Date receiptTime;

    @ExcelProperty(value = "异常类型", order = 57)
    private String issueType;
}

