package org.bsq.tms.fee.modules.pricecard.domain.dto;

import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.write.style.ColumnWidth;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * ToB尾程价卡详情导出Excel DTO
 * 对应表头：价卡名称、XXXXX、价卡ID、XXXXXX、倍思奇服务商名称、XXXXX、国家、US
 * 起始仓FCcode、目的仓FC code、运输方式、发货模式、托盘类型、数量范围、价格、计费单位、币种、生效时间
 */
@Data
public class TobPriceCardExportDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    // ========== 价卡基本信息（表头第一行）==========
    
    @ExcelProperty(value = "价卡名称", index = 0)
    @ColumnWidth(25)
    private String priceCardName;

    @ExcelProperty(value = "价卡状态", index = 1)
    @ColumnWidth(15)
    private String priceCardStatus;

    @ExcelProperty(value = "价卡ID", index = 2)
    @ColumnWidth(15)
    private String priceCardId;

    @ExcelProperty(value = "价卡编码", index = 3)
    @ColumnWidth(20)
    private String priceCardCode;

    @ExcelProperty(value = "倍思奇服务商名称", index = 4)
    @ColumnWidth(25)
    private String providerName;

    @ExcelProperty(value = "服务商编码", index = 5)
    @ColumnWidth(20)
    private String providerCode;

    @ExcelProperty(value = "国家", index = 6)
    @ColumnWidth(15)
    private String countryCode;

    @ExcelProperty(value = "国家名称", index = 7)
    @ColumnWidth(20)
    private String countryName;

    // ========== 费用项详情（表头第二行开始）==========

    @ExcelProperty(value = "起始仓FCcode", index = 8)
    @ColumnWidth(20)
    private String warehouseCode;

    @ExcelProperty(value = "目的仓FC code", index = 9)
    @ColumnWidth(20)
    private String fcCode;

    @ExcelProperty(value = "运输方式", index = 10)
    @ColumnWidth(15)
    private String deliveryMode;

    @ExcelProperty(value = "发货模式", index = 11)
    @ColumnWidth(15)
    private String shippingMode;

    @ExcelProperty(value = "托盘类型", index = 12)
    @ColumnWidth(15)
    private String palletType;

    @ExcelProperty(value = "数量范围", index = 13)
    @ColumnWidth(20)
    private String quantityRange;

    @ExcelProperty(value = "价格", index = 14)
    @ColumnWidth(15)
    private BigDecimal price;

    @ExcelProperty(value = "计费单位", index = 15)
    @ColumnWidth(15)
    private String unit;

    @ExcelProperty(value = "币种", index = 16)
    @ColumnWidth(15)
    private String currency;

    @ExcelProperty(value = "生效时间", index = 17)
    @ColumnWidth(20)
    private String effectiveDate;
}
