package org.bsq.tms.fee.modules.accrual.domain.dto;

import com.alibaba.excel.annotation.ExcelIgnore;
import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.write.style.*;
import com.alibaba.excel.enums.poi.FillPatternTypeEnum;
import lombok.Data;

/**
 * 费用映射Excel DTO（用于导入模板和错误文件，包含错误原因字段）
 *
 * @author tms
 * @since 2025-11-18
 */
@HeadRowHeight(60)
@HeadStyle(fillPatternType = FillPatternTypeEnum.SOLID_FOREGROUND, fillForegroundColor = 44)
@ContentRowHeight(15)
@ColumnWidth(21)
@ContentFontStyle(fontHeightInPoints = (short) 12)
@Data
public class FeeMappingExcelDTO {

    /**
     * 行号（不在Excel中）
     */
    @ExcelIgnore
    private Integer rowIndex;

    /**
     * *易仓服务商
     */
    @ExcelProperty(value = "*易仓服务商", index = 0)
    private String spName;

    /**
     * *收费项目
     */
    @ExcelProperty(value = "*收费项目", index = 1)
    private String chargeItem;

    /**
     * *费用类型
     */
    @ExcelProperty(value = "*费用类型", index = 2)
    private String feeType;

    /**
     * *费用名称
     */
    @ExcelProperty(value = "*费用名称", index = 3)
    private String feeName;

    /**
     * *计费单位
     */
    @ExcelProperty(value = "*计费单位", index = 4)
    private String unit;

    /**
     * *BSQ一级费用
     */
    @ExcelProperty(value = "*BSQ一级费用", index = 5)
    private String bsqFeeLevel1Name;

    /**
     * *BSQ二级费用
     */
    @ExcelProperty(value = "*BSQ二级费用", index = 6)
    private String bsqFeeLevel2Name;

    /**
     * *BSQ费用计提最小维度
     */
    @ExcelProperty(value = "*BSQ费用计提最小维度", index = 7)
    private String bsqFeeMinDimensionName;

    /**
     * *BSQ财务分类
     */
    @ExcelProperty(value = "*BSQ财务分类", index = 8)
    private String financeCategoryName;

    /**
     * 错误原因（导出错误数据时使用）
     */
    @ExcelProperty(value = "错误原因", index = 9)
    private String errorMessage;

    /**
     * 转换为导入DTO
     */
    public FeeMappingImportDTO toImportDTO() {
        FeeMappingImportDTO dto = new FeeMappingImportDTO();
        dto.setRowIndex(this.rowIndex);
        dto.setSpName(this.spName);
        dto.setChargeItem(this.chargeItem);
        dto.setFeeType(this.feeType);
        dto.setFeeName(this.feeName);
        dto.setUnit(this.unit);
        dto.setBsqFeeLevel1Name(this.bsqFeeLevel1Name);
        dto.setBsqFeeLevel2Name(this.bsqFeeLevel2Name);
        dto.setBsqFeeMinDimensionName(this.bsqFeeMinDimensionName);
        dto.setFinanceCategoryName(this.financeCategoryName);
        return dto;
    }
}

