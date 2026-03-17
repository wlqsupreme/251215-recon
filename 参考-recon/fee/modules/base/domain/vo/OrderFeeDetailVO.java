package org.bsq.tms.fee.modules.base.domain.vo;

import com.alibaba.excel.annotation.ExcelProperty;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 订单明细费用查询响应
 */
@Data
@Schema(description = "订单明细费用查询响应")
public class OrderFeeDetailVO {

    @Schema(description = "订单分析ID")
    @ExcelProperty(value = "订单分析ID")
    private Long sourceOrderAnalysisId;

    @Schema(description = "平台订单号")
    @ExcelProperty(value = "平台订单号")
    private String platformOrderNo;

    @Schema(description = "订单编号")
    @ExcelProperty(value = "订单编号")
    private String orderCode;

    @Schema(description = "运费")
    @ExcelProperty(value = "运费")
    private BigDecimal priceShipFee;

    @Schema(description = "货币代码")
    @ExcelProperty(value = "货币代码")
    private String priceCurrencyCode;

    @Schema(description = "基本费用")
    @ExcelProperty(value = "基本费用")
    private BigDecimal priceBasicFee;

    @Schema(description = "其他费用")
    @ExcelProperty(value = "其他费用")
    private BigDecimal priceOtherFee;

    @Schema(description = "操作费")
    @ExcelProperty(value = "操作费")
    private BigDecimal priceOperatingFee;

    @Schema(description = "费用明细ID")
    @ExcelProperty(value = "费用明细ID")
    private Long feeDetailId;

    @Schema(description = "费用类型")
    @ExcelProperty(value = "费用类型")
    private String feeType;

    @Schema(description = "费用类型字典文本")
    @ExcelProperty(value = "费用类型字典文本")
    private String expenseTypeDictText;

    @Schema(description = "费用类型")
    @ExcelProperty(value = "费用类型编码")
    private String expenseType;

    @Schema(description = "费用金额")
    private BigDecimal expenseAmount;

    @Schema(description = "单价")
    private BigDecimal unitPrice;

    @Schema(description = "货币代码")
    @ExcelProperty(value = "币种")
    private String currencyCode;

    @Schema(description = "汇率")
    @ExcelProperty(value = "汇率")
    private BigDecimal currencyRate;

    @Schema(description = "人民币金额")
    @ExcelProperty(value = "人民币金额")
    private BigDecimal rmbAmount;

    @Schema(description = "创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @com.alibaba.excel.annotation.format.DateTimeFormat("yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime;

    @Schema(description = "更新时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @com.alibaba.excel.annotation.format.DateTimeFormat("yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updateTime;
}

