package org.bsq.tms.fee.modules.pricecard.domain.dto;

import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.write.style.ColumnWidth;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 仓库价卡详情导出Excel DTO
 * 对应表头：价卡名称、xxx、国家、xxxx、币种、XXXX、关联仓库、xxxxx
 * 费项分类、费用项、国际运输方式、入库方式、入库属性、库存类型、派送方式、订单属性、计费条件1、条件规则1、计费条件2、条件规则2、收费金额1、单位1、收费金额2、单位2、封顶费、参与分仓分渠道
 */
@Data
public class WarehousePriceCardExportDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    // ========== 价卡基本信息（表头第一行）==========
    
    @ExcelProperty(value = "价卡名称", index = 0)
    @ColumnWidth(25)
    private String priceCardName;

    @ExcelProperty(value = "价卡ID", index = 1)
    @ColumnWidth(15)
    private String priceCardId;

    @ExcelProperty(value = "国家", index = 2)
    @ColumnWidth(15)
    private String countryCode;

    @ExcelProperty(value = "国家名称", index = 3)
    @ColumnWidth(20)
    private String countryName;

    @ExcelProperty(value = "币种", index = 4)
    @ColumnWidth(15)
    private String currency;

    @ExcelProperty(value = "状态", index = 5)
    @ColumnWidth(15)
    private String status;

    @ExcelProperty(value = "关联仓库", index = 6)
    @ColumnWidth(30)
    private String warehouseNames;

    @ExcelProperty(value = "备注", index = 7)
    @ColumnWidth(20)
    private String remark;

    // ========== 费用项详情（表头第二行开始）==========

    @ExcelProperty(value = "费项分类", index = 8)
    @ColumnWidth(20)
    private String feeCategory;

    @ExcelProperty(value = "费用项", index = 9)
    @ColumnWidth(20)
    private String feeItem;

    @ExcelProperty(value = "国际运输方式", index = 10)
    @ColumnWidth(20)
    private String transportMode;

    @ExcelProperty(value = "入库方式", index = 11)
    @ColumnWidth(15)
    private String inboundMode;

    @ExcelProperty(value = "入库属性", index = 12)
    @ColumnWidth(15)
    private String inboundAttr;

    @ExcelProperty(value = "库存类型", index = 13)
    @ColumnWidth(15)
    private String inventoryType;

    @ExcelProperty(value = "派送方式", index = 14)
    @ColumnWidth(15)
    private String deliveryMode;

    @ExcelProperty(value = "订单属性", index = 15)
    @ColumnWidth(15)
    private String orderAttr;

    @ExcelProperty(value = "计费条件1", index = 16)
    @ColumnWidth(20)
    private String billingCondition1;

    @ExcelProperty(value = "条件规则1", index = 17)
    @ColumnWidth(25)
    private String conditionRule1;

    @ExcelProperty(value = "计费条件2", index = 18)
    @ColumnWidth(20)
    private String billingCondition2;

    @ExcelProperty(value = "条件规则2", index = 19)
    @ColumnWidth(25)
    private String conditionRule2;

    @ExcelProperty(value = "收费金额1", index = 20)
    @ColumnWidth(15)
    private BigDecimal chargedAmount1;

    @ExcelProperty(value = "单位1", index = 21)
    @ColumnWidth(10)
    private String billingUnit1;

    @ExcelProperty(value = "收费金额2", index = 22)
    @ColumnWidth(15)
    private BigDecimal chargedAmount2;

    @ExcelProperty(value = "单位2", index = 23)
    @ColumnWidth(10)
    private String billingUnit2;

    @ExcelProperty(value = "封顶费", index = 24)
    @ColumnWidth(15)
    private BigDecimal maxCharge;

    @ExcelProperty(value = "参与分仓分渠道", index = 25)
    @ColumnWidth(20)
    private String participateAllocation;
}
