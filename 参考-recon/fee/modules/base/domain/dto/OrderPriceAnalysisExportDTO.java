package org.bsq.tms.fee.modules.base.domain.dto;

import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.write.style.ColumnWidth;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 订单价格分析导出DTO
 *
 * @author tms
 * @since 2025-11-19
 */
@Data
@ColumnWidth(15)
public class OrderPriceAnalysisExportDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主表ID（用于分组，不导出到Excel）
     */
    private Long id;

    /**
     * 原表ID
     */
    private Long referenceId;

    @ExcelProperty(value = "平台订单号", index = 0)
    @ColumnWidth(20)
    private String platformOrderNo;

    @ExcelProperty(value = "系统订单号", index = 1)
    @ColumnWidth(20)
    private String orderCode;

    @ExcelProperty(value = "仓库单号", index = 2)
    @ColumnWidth(20)
    private String warehouseOrderCode;

    @ExcelProperty(value = "平台付款时间", index = 3)
    @ColumnWidth(20)
    private String platformPaidDate;

    @ExcelProperty(value = "审核时间", index = 4)
    @ColumnWidth(20)
    private String verifyDate;

    @ExcelProperty(value = "平台", index = 5)
    @ColumnWidth(15)
    private String platform;

    @ExcelProperty(value = "仓库代码", index = 6)
    @ColumnWidth(15)
    private String warehouseCode;

    @ExcelProperty(value = "店铺", index = 7)
    @ColumnWidth(15)
    private String shopName;

    @ExcelProperty(value = "收件人国家", index = 8)
    @ColumnWidth(15)
    private String countryCode;

    @ExcelProperty(value = "收件人州/省", index = 9)
    @ColumnWidth(15)
    private String state;

    @ExcelProperty(value = "运输方式", index = 10)
    @ColumnWidth(20)
    private String shippingMethodName;

    @ExcelProperty(value = "物流渠道", index = 11)
    @ColumnWidth(20)
    private String shippingMethod;

    @ExcelProperty(value = "Model", index = 12)
    @ColumnWidth(15)
    private String model;

    @ExcelProperty(value = "邮编", index = 13)
    @ColumnWidth(15)
    private String postalCode;

    @ExcelProperty(value = "邮编前3位", index = 14)
    @ColumnWidth(15)
    private String postalCodePrefix;

    @ExcelProperty(value = "总运费", index = 15)
    @ColumnWidth(15)
    private BigDecimal priceShipFee;

    @ExcelProperty(value = "币种", index = 16)
    @ColumnWidth(10)
    private String priceCurrencyCode;

    @ExcelProperty(value = "基础运费", index = 17)
    @ColumnWidth(15)
    private BigDecimal priceBasicFee;

    @ExcelProperty(value = "其他运费", index = 18)
    @ColumnWidth(15)
    private BigDecimal priceOtherFee;

    @ExcelProperty(value = "操作费", index = 19)
    @ColumnWidth(15)
    private BigDecimal priceOperatingFee;

    @ExcelProperty(value = "海外仓SKU", index = 20)
    @ColumnWidth(20)
    private String overseasWarehouseSku;

    @ExcelProperty(value = "Item", index = 21)
    @ColumnWidth(15)
    private String item;

    @ExcelProperty(value = "数量", index = 22)
    @ColumnWidth(10)
    private Integer qty;

    @ExcelProperty(value = "内盒包装-毛重(KG)", index = 23)
    @ColumnWidth(20)
    private BigDecimal innerBoxGrossWeight;

    @ExcelProperty(value = "内盒包装-高(CM)", index = 24)
    @ColumnWidth(20)
    private BigDecimal innerBoxHeight;

    @ExcelProperty(value = "内盒包装-宽(CM)", index = 25)
    @ColumnWidth(20)
    private BigDecimal innerBoxWide;

    @ExcelProperty(value = "内盒包装-长(CM)", index = 26)
    @ColumnWidth(20)
    private BigDecimal innerBoxLong;

    @ExcelProperty(value = "内盒包装-毛重(LBS)", index = 27)
    @ColumnWidth(20)
    private BigDecimal innerBoxGrossWeightLbs;

    @ExcelProperty(value = "内盒包装-高(INCH)", index = 28)
    @ColumnWidth(20)
    private BigDecimal innerBoxHeightInch;

    @ExcelProperty(value = "内盒包装-宽(INCH)", index = 29)
    @ColumnWidth(20)
    private BigDecimal innerBoxWideInch;

    @ExcelProperty(value = "内盒包装-长(INCH)", index = 30)
    @ColumnWidth(20)
    private BigDecimal innerBoxLongInch;

    @ExcelProperty(value = "费用类型", index = 31)
    @ColumnWidth(15)
    private String feeTypeText;

    @ExcelProperty(value = "费用名称", index = 32)
    @ColumnWidth(20)
    private String expenseTypeDictText;

    @ExcelProperty(value = "费用类型编码", index = 33)
    @ColumnWidth(20)
    private String expenseType;

    @ExcelProperty(value = "费用金额", index = 34)
    @ColumnWidth(15)
    private BigDecimal expenseAmount;

    @ExcelProperty(value = "费用单价", index = 35)
    @ColumnWidth(15)
    private BigDecimal unitPrice;

    @ExcelProperty(value = "币种", index = 36)
    @ColumnWidth(10)
    private String currencyCode;

    @ExcelProperty(value = "汇率", index = 37)
    @ColumnWidth(15)
    private BigDecimal currencyRate;

    @ExcelProperty(value = "人民币金额", index = 38)
    @ColumnWidth(15)
    private BigDecimal rmbAmount;

    @ExcelProperty(value = "费用更新时间", index = 39)
    @ColumnWidth(20)
    private String feeUpdatedTime;
}

