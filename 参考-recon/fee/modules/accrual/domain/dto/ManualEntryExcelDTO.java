package org.bsq.tms.fee.modules.accrual.domain.dto;

import com.alibaba.excel.annotation.ExcelIgnore;
import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.write.style.*;
import com.alibaba.excel.enums.poi.FillPatternTypeEnum;
import lombok.Data;

import java.io.Serializable;

/**
 * 费用补录Excel导入导出DTO
 * 
 * @author tms
 * @since 2025-11-19
 */
@Data
@HeadRowHeight(60)
@HeadStyle(fillPatternType = FillPatternTypeEnum.SOLID_FOREGROUND, fillForegroundColor = 44)
@ContentRowHeight(15)
@ColumnWidth(21)
@ContentFontStyle(fontHeightInPoints = (short) 12)
public class ManualEntryExcelDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    @ExcelProperty(value = "计费时间*", index = 0)
    private String billingDate;

    @ExcelProperty(value = "国家*", index = 1)
    private String country;

    @ExcelProperty(value = "仓库*", index = 2)
    private String warehouse;

    @ExcelProperty(value = "销售渠道*", index = 3)
    private String channel;

    @ExcelProperty(value = "店铺", index = 4)
    private String shop;

    @ExcelProperty(value = "币种*", index = 5)
    private String currency;

    @ExcelProperty(value = "系统出库单号", index = 6)
    private String systemOutboundNo;

    @ExcelProperty(value = "平台订单号", index = 7)
    private String platformOrderNo;

    @ExcelProperty(value = "海外仓单号", index = 8)
    private String overseasOrderNo;

    @ExcelProperty(value = "ISA号", index = 9)
    private String isa;

    @ExcelProperty(value = "一级业务类型*", index = 10)
    private String bizTypeLevel1;

    @ExcelProperty(value = "二级业务类型*", index = 11)
    private String bizTypeLevel2;

    @ExcelProperty(value = "三级业务类型*", index = 12)
    private String bizTypeLevel3;

    @ExcelProperty(value = "海外仓SKU", index = 13)
    private String overseasSku;

    @ExcelProperty(value = "item*", index = 14)
    private String item;

    @ExcelProperty(value = "一级费用类型", index = 15)
    private String feeTypeLevel1;

    @ExcelProperty(value = "二级费用类型", index = 16)
    private String feeTypeLevel2;

    @ExcelProperty(value = "计提费用项", index = 17)
    private String feeTypeLevel3;

    @ExcelProperty(value = "计费数量*", index = 18)
    private String quantity;

    @ExcelProperty(value = "单位*", index = 19)
    private String unit;

    @ExcelProperty(value = "费用总价", index = 20)
    private String totalAmount;

    @ExcelProperty(value = "备注", index = 21)
    private String remark;

    @ExcelProperty(value = "错误信息", index = 22)
    @ColumnWidth(50)
    private String errorMessage;

    /**
     * 行号（Excel中的行号，用于错误提示）
     */
    @ExcelIgnore
    private Integer rowIndex;

    /**
     * 转换为导入DTO
     */
    public ManualEntryImportDTO toImportDTO() {
        ManualEntryImportDTO importDTO = new ManualEntryImportDTO();
        importDTO.setRowIndex(this.rowIndex);
        importDTO.setBillingDate(this.billingDate);
        importDTO.setCountry(this.country);
        importDTO.setWarehouse(this.warehouse);
        importDTO.setChannel(this.channel);
        importDTO.setShop(this.shop);
        importDTO.setCurrency(this.currency);
        importDTO.setSystemOutboundNo(this.systemOutboundNo);
        importDTO.setPlatformOrderNo(this.platformOrderNo);
        importDTO.setIsa(this.isa);
        importDTO.setOverseasOrderNo(this.overseasOrderNo);
        importDTO.setOverseasSku(this.overseasSku);
        importDTO.setItem(this.item);
        importDTO.setBizTypeLevel1(this.bizTypeLevel1);
        importDTO.setBizTypeLevel2(this.bizTypeLevel2);
        importDTO.setBizTypeLevel3(this.bizTypeLevel3);
        importDTO.setFeeTypeLevel1(this.feeTypeLevel1);
        importDTO.setFeeTypeLevel2(this.feeTypeLevel2);
        importDTO.setFeeTypeLevel3(this.feeTypeLevel3);
        importDTO.setQuantity(this.quantity);
        importDTO.setUnit(this.unit);
        importDTO.setTotalAmount(this.totalAmount);
        importDTO.setRemark(this.remark);
        return importDTO;
    }
}
