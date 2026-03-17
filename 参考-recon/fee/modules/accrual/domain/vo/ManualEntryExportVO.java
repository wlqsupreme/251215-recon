package org.bsq.tms.fee.modules.accrual.domain.vo;

import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.write.style.*;
import com.alibaba.excel.enums.poi.FillPatternTypeEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;
import java.io.Serializable;

/**
 * 费用补录导出VO（单sheet导出）
 * 
 * @author tms
 * @since 2025-11-19
 */
@HeadRowHeight(30)  //表头行高
@HeadStyle(fillPatternType = FillPatternTypeEnum.SOLID_FOREGROUND, fillForegroundColor = 44 )
@ContentRowHeight(15)  //内容行高
@ColumnWidth(21)  //列宽
@ContentFontStyle(fontHeightInPoints = (short) 12)  //字体大小
@Data
public class ManualEntryExportVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ExcelProperty(value = "计费时间", index = 0)
    @ColumnWidth(15)
    private String billingDate;

    @ExcelProperty(value = "国家", index = 1)
    @ColumnWidth(10)
    private String country;

    @ExcelProperty(value = "仓库", index = 2)
    @ColumnWidth(15)
    private String warehouse;

    @ExcelProperty(value = "销售渠道", index = 3)
    @ColumnWidth(15)
    private String channel;

    @ExcelProperty(value = "店铺", index = 4)
    @ColumnWidth(15)
    private String shop;

    @ExcelProperty(value = "币种", index = 5)
    @ColumnWidth(10)
    private String currency;

    @ExcelProperty(value = "系统出库单号", index = 6)
    @ColumnWidth(20)
    private String systemOutboundNo;

    @ExcelProperty(value = "平台订单号", index = 7)
    @ColumnWidth(20)
    private String platformOrderNo;

    @ExcelProperty(value = "海外仓单号", index = 8)
    @ColumnWidth(20)
    private String overseasOrderNo;

    @ExcelProperty(value = "ISA号", index = 9)
    @ColumnWidth(20)
    private String isa;

    @ExcelProperty(value = "一级业务类型", index = 10)
    private String bizTypeLevel1;

    @ExcelProperty(value = "二级业务类型", index = 11)
    private String bizTypeLevel2;

    @ExcelProperty(value = "三级业务类型", index = 12)
    private String bizTypeLevel3;

    @ExcelProperty(value = "海外仓SKU", index = 13)
    @ColumnWidth(20)
    private String overseasSku;

    @ExcelProperty(value = "item", index = 14)
    @ColumnWidth(20)
    private String item;

    @ExcelProperty(value = "model", index = 15)
    @ColumnWidth(15)
    private String model;

    @ExcelProperty(value = "一级费用类型", index = 16)
    @ColumnWidth(15)
    private String feeTypeLevel1;

    @ExcelProperty(value = "二级费用类型", index = 17)
    @ColumnWidth(15)
    private String feeTypeLevel2;

    @ExcelProperty(value = "计提费用项", index = 18)
    @ColumnWidth(15)
    private String feeTypeLevel3;

    @ExcelProperty(value = "计费数量", index = 19)
    @ColumnWidth(12)
    private String quantity;

    @ExcelProperty(value = "单位", index = 20)
    @ColumnWidth(10)
    private String unit;

    @ExcelProperty(value = "费用单价", index = 21)
    @ColumnWidth(12)
    private String unitPrice;

    @ExcelProperty(value = "总费用", index = 22)
    @ColumnWidth(12)
    private String totalAmount;

    @ExcelProperty(value = "备注", index = 23)
    @ColumnWidth(20)
    private String remark;
}
