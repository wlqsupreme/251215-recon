package org.bsq.tms.fee.modules.accrual.domain.vo;

import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.write.style.ColumnWidth;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 费用补录导出明细信息
 */
@Data
@ColumnWidth(18)
public class ManualEntryExportDetailVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ExcelProperty("补录单号")
    private String entryNo;

    @ExcelProperty("行号")
    private Integer lineNo;

    @ExcelProperty("海外仓SKU")
    private String overseasSku;

    @ExcelProperty("Item编码")
    private String itemCode;

    @ExcelProperty("型号")
    private String model;

    @ExcelProperty("一级费用类型")
    private String feeTypeLevel1;

    @ExcelProperty("二级费用类型")
    private String feeTypeLevel2;

    @ExcelProperty("三级费用类型")
    private String feeTypeLevel3;

    @ExcelProperty("计费数量")
    private String quantity;

    @ExcelProperty("计费单位")
    private String unit;

    @ExcelProperty("费用单价")
    private String unitPrice;

    @ExcelProperty("费用金额")
    private String amount;

    @ExcelProperty("币种")
    private String currency;

    @ExcelProperty("重量(kg)")
    private String weightKg;

    @ExcelProperty("体积(m3)")
    private String volumeCbm;

    @ExcelProperty("长度(cm)")
    private String lengthCm;

    @ExcelProperty("宽度(cm)")
    private String widthCm;

    @ExcelProperty("高度(cm)")
    private String heightCm;

    @ExcelProperty("备注")
    private String remark;

    @ExcelProperty("附件名称列表")
    private String attachmentNames;

    @ExcelProperty("附件URL列表")
    private String attachmentUrls;
}

