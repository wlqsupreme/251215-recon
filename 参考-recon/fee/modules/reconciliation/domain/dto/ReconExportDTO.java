package org.bsq.tms.fee.modules.reconciliation.domain.dto;

import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.format.DateTimeFormat;
import lombok.Data;

import java.math.BigDecimal;
import java.util.Date;

/**
 * @description: 对账结果导出DTO
 * @author: Awei
 * @date: 2025/12/22
 */
@Data
public class ReconExportDTO {

    // =============== 对账结果基础信息 ===============
    @ExcelProperty(value = "服务商简称", order = 1)
    private String providerShortName;

    @ExcelProperty(value = "计费时间", order = 2)
    @DateTimeFormat("yyyy-MM-dd")
    private Date billingDate;

    @ExcelProperty(value = "计提时间", order = 3)
    @DateTimeFormat("yyyy-MM-dd HH:mm:ss")
    private Date accrualTime;

    @ExcelProperty(value = "仓库名称", order = 4)
    private String warehouseName;

    @ExcelProperty(value = "差异标记", order = 5)
    private String diffFlag;

    @ExcelProperty(value = "对账单号", order = 6)
    private String reconBillNo;

    @ExcelProperty(value = "物流承运商", order = 7)
    private String carrier;

    @ExcelProperty(value = "item", order = 8)
    private String item;

    // =============== 计费数量 ===============

    @ExcelProperty(value = "计提-计费数量", order = 9)
    private BigDecimal qtyAccrual;

    @ExcelProperty(value = "账单-计费数量", order = 10)
    private BigDecimal qtyBill;

    @ExcelProperty(value = "差异-计费数量", order = 11)
    private BigDecimal qtyDiff;

    // =============== 尺寸、体积维度 ===============

    @ExcelProperty(value = "计提-长", order = 12)
    private BigDecimal lengthAccrual;

    @ExcelProperty(value = "账单-长", order = 13)
    private BigDecimal lengthBill;

    @ExcelProperty(value = "差异-长", order = 14)
    private BigDecimal lengthDiff;

    @ExcelProperty(value = "计提-宽", order = 15)
    private BigDecimal widthAccrual;

    @ExcelProperty(value = "账单-宽", order = 16)
    private BigDecimal widthBill;

    @ExcelProperty(value = "差异-宽", order = 17)
    private BigDecimal widthDiff;

    @ExcelProperty(value = "计提-高", order = 18)
    private BigDecimal heightAccrual;

    @ExcelProperty(value = "账单-高", order = 19)
    private BigDecimal heightBill;

    @ExcelProperty(value = "差异-高", order = 20)
    private BigDecimal heightDiff;

    @ExcelProperty(value = "计提-体积", order = 21)
    private BigDecimal volumeAccrual;

    @ExcelProperty(value = "账单-体积", order = 22)
    private BigDecimal volumeBill;

    @ExcelProperty(value = "差异-体积", order = 23)
    private BigDecimal volumeDiff;

    @ExcelProperty(value = "计提-重量", order = 24)
    private BigDecimal weightAccrual;

    @ExcelProperty(value = "账单-重量", order = 25)
    private BigDecimal weightBill;

    @ExcelProperty(value = "差异-重量", order = 26)
    private BigDecimal weightDiff;

    // =============== 单价与金额维度 ===============

    @ExcelProperty(value = "计提-单价", order = 27)
    private BigDecimal unitPriceAccrual;

    @ExcelProperty(value = "账单-单价", order = 28)
    private BigDecimal unitPriceBill;

    @ExcelProperty(value = "差异-单价", order = 29)
    private BigDecimal unitPriceDiff;

    @ExcelProperty(value = "计提-金额", order = 30)
    private BigDecimal amountAccrual;

    @ExcelProperty(value = "账单-金额", order = 31)
    private BigDecimal amountBill;

    @ExcelProperty(value = "差异-金额", order = 32)
    private BigDecimal amountDiff;

    // =============== 费用项维度 ===============

    @ExcelProperty(value = "计提-二级费用", order = 33)
    private String feeSubCategory;

    @ExcelProperty(value = "计提-费用计提最小维度", order = 34)
    private String feeDimension;

    @ExcelProperty(value = "账单-费用类型", order = 35)
    private String feeType;

    @ExcelProperty(value = "账单-费用名称", order = 36)
    private String feeName;

    // =============== 分区差异 ===============

    @ExcelProperty(value = "计提分区", order = 37)
    private String zoneAccrual;

    @ExcelProperty(value = "账单分区", order = 38)
    private String zoneBill;

    // =============== 剩余信息 ===============

    @ExcelProperty(value = "备注", order = 39)
    private String note;

    @ExcelProperty(value = "运输方式", order = 40)
    private String transportMode;

    @ExcelProperty(value = "账单-单位", order = 41)
    private String unitBill;

    @ExcelProperty(value = "订单维度总差额（对账单号）", order = 42)
    private String totalDiff;
}
