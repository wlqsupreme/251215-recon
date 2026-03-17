package org.bsq.tms.fee.modules.pricecard.domain.dto;

import com.alibaba.excel.annotation.ExcelIgnore;
import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.write.style.*;
import com.alibaba.excel.enums.poi.FillPatternTypeEnum;
import lombok.Data;

/**
 * ToB价卡Excel导入模板DTO
 */
@HeadRowHeight(60)
@HeadStyle(fillPatternType = FillPatternTypeEnum.SOLID_FOREGROUND, fillForegroundColor = 44)
@ContentRowHeight(15)
@ColumnWidth(21)
@ContentFontStyle(fontHeightInPoints = (short) 12)
@Data
public class TobPriceCardExcelDTO {

    /**
     * 行号（不在Excel中）
     */
    @ExcelIgnore
    private Integer rowIndex;

    @ExcelProperty(value = "起始仓FC code", index = 0)
    private String originFcCode;

    @ExcelProperty(value = "目的仓FC code", index = 1)
    private String destFcCode;

    @ExcelProperty(value = "运输方式", index = 2)
    private String deliveryMode;

    @ExcelProperty(value = "发货模式", index = 3)
    private String shippingMode;

    @ExcelProperty(value = "托盘类型", index = 4)
    private String palletType;

    @ExcelProperty(value = "数量范围", index = 5)
    private String quantityRange;

    @ExcelProperty(value = "价格", index = 6)
    private String price;

    @ExcelProperty(value = "币种", index = 7)
    private String currency;

    @ExcelProperty(value = "单位", index = 8)
    private String unit;


    @ExcelProperty(value = "生效日期", index = 9)
    private String effectiveDate;

    /**
     * 异常信息（导出时使用）
     */
    @ExcelProperty(value = "异常信息", index = 10)
    private String errorMessage;

    /**
     * 转换为TobPriceCardImportDTO
     */
    public TobPriceCardImportDTO toImportDTO() {
        TobPriceCardImportDTO dto = new TobPriceCardImportDTO();
        dto.setRowIndex(this.rowIndex);
        dto.setOriginFcCode(this.originFcCode);
        dto.setDestFcCode(this.destFcCode);
        dto.setDeliveryMode(this.deliveryMode);
        dto.setShippingMode(this.shippingMode);
        dto.setPalletType(this.palletType);
        dto.setQuantityRange(this.quantityRange);
        dto.setPrice(this.price);
        dto.setUnit(this.unit);
        dto.setCurrency(this.currency);
        dto.setEffectiveDate(this.effectiveDate);
        return dto;
    }
}

