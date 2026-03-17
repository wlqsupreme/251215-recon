package org.bsq.tms.fee.modules.accrual.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.util.Date;
import lombok.Data;

/**
 * 计提快照明细展示对象
 */
@Data
@Schema(description = "计提快照明细数据")
public class AccrualSnapshotDetailItemVO {

    @Schema(description = "明细ID", example = "9001")
    private Long detailId;

    @Schema(description = "关联的快照ID", example = "101")
    private Long accrualId;

    @Schema(description = "任务ID", example = "TASK20251112001")
    private String taskId;

    @Schema(description = "来源类型", example = "IMS")
    private String sourceType;

    @Schema(description = "源单号", example = "IMS-20251001-001")
    private String sourceDocNo;

    @Schema(description = "源明细标识", example = "IMS-DETAIL-001")
    private String sourceDetailId;

    @Schema(description = "计费日期", example = "2025-10-01")
    private Date billingDate;

    @Schema(description = "国家", example = "US")
    private String country;

    @Schema(description = "服务商", example = "FEDEX")
    private String serviceProvider;

    @Schema(description = "仓库编码", example = "WH001")
    private String warehouseCode;

    @Schema(description = "仓库名称", example = "深圳前海仓")
    private String warehouseName;

    @Schema(description = "店铺编码", example = "PLG-US")
    private String shopCode;

    @Schema(description = "销售渠道", example = "AMAZON")
    private String channel;

    @Schema(description = "一级费用类型", example = "STORAGE")
    private String feeTypeLevel1;

    @Schema(description = "二级费用类型", example = "COLD_CHAIN")
    private String feeTypeLevel2;

    @Schema(description = "三级费用类型", example = "FBA")
    private String feeTypeLevel3;

    @Schema(description = "费用维度", example = "SKU")
    private String feeDimension;

    @Schema(description = "费用大类", example = "物流费")
    private String feeCategory;

    @Schema(description = "费用种类", example = "仓储费")
    private String feeType;

    @Schema(description = "费用小类", example = "冷链仓储费")
    private String feeSubType;

    @Schema(description = "承运商", example = "UPS")
    private String carrier;

    @Schema(description = "运输方式", example = "AIR")
    private String transportMode;

    @Schema(description = "系统出库单号", example = "BC25062770084")
    private String systemOutboundNo;

    @Schema(description = "海外仓订单号", example = "PM-250627-0118")
    private String overseasWarehouseNo;

    @Schema(description = "平台订单号", example = "260267311-A")
    private String platformOrderNo;

    @Schema(description = "海外仓SKU", example = "SKU-001")
    private String overseasSku;

    @Schema(description = "Item编码", example = "ITEM-001")
    private String itemCode;

    @Schema(description = "计提数量", example = "100")
    private Integer quantity;

    @Schema(description = "订单数量", example = "100")
    private Integer orderQuantity;

    @Schema(description = "仓租库龄", example = "20")
    private Integer rentAge;

    @Schema(description = "库龄段", example = "0-30天")
    private String rentAgeBucket;

    @Schema(description = "体积(m3)", example = "34.0000")
    private BigDecimal volumeCbm;

    @Schema(description = "重量(kg)", example = "4.3000")
    private BigDecimal weightKg;

    @Schema(description = "库内收费标准（工时/件）", example = "工时")
    private String rateStandard;

    @Schema(description = "费用单价", example = "12.3400")
    private BigDecimal unitPrice;

    @Schema(description = "费用金额", example = "1234.0000")
    private BigDecimal amount;

    @Schema(description = "物流渠道", example = "BBY-FEDEX-富勒")
    private String transportChannel;

    @Schema(description = "柜数", example = "1")
    private Integer containerCount;

    @Schema(description = "柜型", example = "40HQ")
    private String containerType;

    @Schema(description = "物流运单号", example = "882323")
    private String trackingNo;

    @Schema(description = "产品标", example = "xxx")
    private String productLabel;

    @Schema(description = "外箱标", example = "xxx")
    private String outerLabel;

    @Schema(description = "托盘标", example = "xxx")
    private String palletLabel;

    @Schema(description = "超长托盘标", example = "xxx")
    private String overlengthPalletLabel;

    @Schema(description = "箱数", example = "10")
    private Integer boxCount;

    @Schema(description = "海外仓出库时间", example = "2025-07-07T10:00:00Z")
    private Date overseasOutboundTime;

    @Schema(description = "付款时间", example = "2025-07-08T12:00:00Z")
    private Date paymentTime;

    @Schema(description = "币种", example = "USD")
    private String currency;

    @Schema(description = "异常标记（0正常，1异常）", example = "0")
    private Integer issueFlag;

    @Schema(description = "异常类型", example = "PRICE_MISMATCH")
    private String issueType;
}

