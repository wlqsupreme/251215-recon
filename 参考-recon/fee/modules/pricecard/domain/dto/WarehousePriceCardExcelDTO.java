package org.bsq.tms.fee.modules.pricecard.domain.dto;

import com.alibaba.excel.annotation.ExcelIgnore;
import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.write.style.*;
import com.alibaba.excel.enums.poi.FillPatternTypeEnum;
import lombok.Data;

/**
 * 仓库价卡Excel导入模板DTO
 */
@HeadRowHeight(60)  // 表头行高
@HeadStyle(fillPatternType = FillPatternTypeEnum.SOLID_FOREGROUND, fillForegroundColor = 44)
@ContentRowHeight(15)  // 内容行高
@ColumnWidth(21)  // 列宽
@ContentFontStyle(fontHeightInPoints = (short) 12)  // 字体大小
@Data
public class WarehousePriceCardExcelDTO {

    /**
     * 行号（不在Excel中）
     */
    @ExcelIgnore
    private Integer rowIndex;

    @ExcelProperty(value = "费项分类", index = 0)
    private String feeCategory;

    @ExcelProperty(value = "费用项", index = 1)
    private String feeItem;

    @ExcelProperty(value = "国际运输方式", index = 2)
    private String transportMode;

    @ExcelProperty(value = "入库方式", index = 3)
    private String inboundMode;

    @ExcelProperty(value = "入库属性", index = 4)
    private String inboundAttr;


    @ExcelProperty(value = "库存类型", index = 5)
    private String inventoryType;

    @ExcelProperty(value = "派送方式", index = 6)
    private String deliveryMode;

    @ExcelProperty(value = "订单属性", index = 7)
    private String orderAttr;

    @ExcelProperty(value = "计费条件1", index = 8)
    private String billingCondition1;

    @ExcelProperty(value = "条件规则1", index = 9)
    private String conditionRule1;

    @ExcelProperty(value = "计费条件2", index = 10)
    private String billingCondition2;

    @ExcelProperty(value = "条件规则2", index = 11)
    private String conditionRule2;

    @ExcelProperty(value = "计费条件3", index = 12)
    private String billingCondition3;

    @ExcelProperty(value = "条件规则3", index = 13)
    private String conditionRule3;

    @ExcelProperty(value = "收费金额1", index = 14)
    private String chargedAmount1;

    @ExcelProperty(value = "计费单位1", index = 15)
    private String billingUnit1;

    @ExcelProperty(value = "收费金额2", index = 16)
    private String chargedAmount2;

    @ExcelProperty(value = "计费单位2", index = 17)
    private String billingUnit2;

    @ExcelProperty(value = "封顶费", index = 18)
    private String maxCharge;

    @ExcelProperty(value = "是否参与分仓分渠道", index = 19)
    private String participateAllocation;

    /**
     * 异常信息（导出时使用）
     */
    @ExcelProperty(value = "异常信息", index = 20)
    private String errorMessage;

    /**
     * 转换为WarehousePriceCardImportDTO
     */
    public WarehousePriceCardImportDTO toImportDTO() {
        WarehousePriceCardImportDTO dto = new WarehousePriceCardImportDTO();
        dto.setRowIndex(this.rowIndex);
        dto.setFeeCategory(this.feeCategory);
        dto.setFeeItem(this.feeItem);
        dto.setInboundAttr(this.inboundAttr);
        dto.setTransportMode(this.transportMode);
        dto.setInboundMode(this.inboundMode);
        dto.setInventoryType(this.inventoryType);
        dto.setDeliveryMode(this.deliveryMode);
        dto.setOrderAttr(this.orderAttr);

        dto.setBillingCondition1(this.billingCondition1);
        dto.setConditionRule1(this.conditionRule1);
        dto.setBillingCondition2(this.billingCondition2);
        dto.setConditionRule2(this.conditionRule2);
        dto.setBillingCondition3(this.billingCondition3);
        dto.setConditionRule3(this.conditionRule3);

        dto.setChargedAmount1(this.chargedAmount1);
        dto.setBillingUnit1(this.billingUnit1);
        dto.setChargedAmount2(this.chargedAmount2);
        dto.setBillingUnit2(this.billingUnit2);
        dto.setMaxCharge(this.maxCharge);

        dto.setParticipateAllocation(this.participateAllocation);

        return dto;
    }
}

