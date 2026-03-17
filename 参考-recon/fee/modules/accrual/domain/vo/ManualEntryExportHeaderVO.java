package org.bsq.tms.fee.modules.accrual.domain.vo;

import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.write.style.ColumnWidth;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 费用补录导出头部信息
 */
@Data
@ColumnWidth(20)
public class ManualEntryExportHeaderVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ExcelProperty("补录单号")
    private String entryNo;

    @ExcelProperty("计费日期")
    private String billingDate;

    @ExcelProperty("所属年月")
    private String accrualMonth;

    @ExcelProperty("仓库代码")
    private String warehouseCode;

    @ExcelProperty("仓库名称")
    private String warehouseName;

    @ExcelProperty("国家")
    private String country;

    @ExcelProperty("币种")
    private String currency;

    @ExcelProperty("销售渠道")
    private String channel;

    @ExcelProperty("店铺编码")
    private String storeCode;

    @ExcelProperty("店铺名称")
    private String storeName;

    @ExcelProperty("一级业务类型")
    private String bizTypeLevel1;

    @ExcelProperty("二级业务类型")
    private String bizTypeLevel2;

    @ExcelProperty("系统出库号")
    private String systemOutboundNo;

    @ExcelProperty("海外仓单号")
    private String overseasOrderNo;

    @ExcelProperty("平台订单号")
    private String platformOrderNo;

    @ExcelProperty("业务单号/备注")
    private String bizDocNo;

    @ExcelProperty("状态")
    private String status;

    @ExcelProperty("是否存在附件")
    private String attachmentFlag;

    @ExcelProperty("是否已参与计提")
    private String accrualFlag;

    @ExcelProperty("参与计提时间")
    private String accrualTime;

    @ExcelProperty("是否失效")
    private String invalidFlag;

    @ExcelProperty("失效时间")
    private String invalidTime;

    @ExcelProperty("总金额")
    private String totalAmount;

    @ExcelProperty("创建人")
    private String createdBy;

    @ExcelProperty("创建时间")
    private String createdTime;

    @ExcelProperty("修改人")
    private String updatedBy;

    @ExcelProperty("修改时间")
    private String updatedTime;
}

