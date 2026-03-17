package org.bsq.tms.fee.modules.accrual.domain.dto;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 费用映射导入DTO
 *
 * @author tms
 * @since 2025-11-18
 */
@Data
public class FeeMappingImportDTO {

    /**
     * 行号
     */
    private Integer rowIndex;

    /**
     * 易仓服务商名称
     */
    private String spName;

    /**
     * 服务商ID（校验后填充）
     */
    private Long serviceId;

    /**
     * 服务商代码（校验后填充）
     */
    private String spCode;

    /**
     * 收费项目
     */
    private String chargeItem;

    /**
     * 费用类型
     */
    private String feeType;

    /**
     * 费用名称
     */
    private String feeName;

    /**
     * 单位
     */
    private String unit;

    /**
     * BSQ一级费用名称
     */
    private String bsqFeeLevel1Name;

    /**
     * BSQ一级费用编码（校验后填充）
     */
    private String bsqFeeLevel1Code;

    /**
     * BSQ二级费用名称
     */
    private String bsqFeeLevel2Name;

    /**
     * BSQ二级费用编码（校验后填充）
     */
    private String bsqFeeLevel2Code;

    /**
     * BSQ费用计提最小维度名称
     */
    private String bsqFeeMinDimensionName;

    /**
     * BSQ费用计提最小维度编码（校验后填充）
     */
    private String bsqFeeMinDimensionCode;

    /**
     * BSQ财务分类名称
     */
    private String financeCategoryName;

    /**
     * BSQ财务分类编码（校验后填充）
     */
    private String financeCategoryCode;

    /**
     * 校验错误信息列表
     */
    private List<String> errors = new ArrayList<>();

    /**
     * 添加错误信息
     */
    public void addError(String error) {
        this.errors.add(error);
    }

    /**
     * 是否有错误
     */
    public boolean hasErrors() {
        return !errors.isEmpty();
    }

    /**
     * 获取所有错误信息（用于导出错误数据）
     */
    public String getErrorMessage() {
        return String.join("; ", errors);
    }

    /**
     * 去除所有文本字段的前后空格
     * 在 Excel 解析阶段调用，避免因空格导致的重复或校验问题
     */
    public void trimAllTextFields() {
        this.spName = trim(this.spName);
        this.chargeItem = trim(this.chargeItem);
        this.feeType = trim(this.feeType);
        this.feeName = trim(this.feeName);
        this.unit = trim(this.unit);
        this.bsqFeeLevel1Name = trim(this.bsqFeeLevel1Name);
        this.bsqFeeLevel2Name = trim(this.bsqFeeLevel2Name);
        this.bsqFeeMinDimensionName = trim(this.bsqFeeMinDimensionName);
        this.financeCategoryName = trim(this.financeCategoryName);
        this.feeType = trim(this.feeType);
    }

    private String trim(String value) {
        return value == null ? null : value.trim();
    }

    /**
     * 转换为Excel导出DTO（用于导出错误数据）
     */
    public FeeMappingExcelDTO toExcelDTO() {
        FeeMappingExcelDTO excelDTO = new FeeMappingExcelDTO();
        excelDTO.setRowIndex(this.rowIndex);
        excelDTO.setSpName(this.spName);
        excelDTO.setChargeItem(this.chargeItem);
        excelDTO.setFeeType(this.feeType);
        excelDTO.setFeeName(this.feeName);
        excelDTO.setUnit(this.unit);
        excelDTO.setBsqFeeLevel1Name(this.bsqFeeLevel1Name);
        excelDTO.setBsqFeeLevel2Name(this.bsqFeeLevel2Name);
        excelDTO.setBsqFeeMinDimensionName(this.bsqFeeMinDimensionName);
        excelDTO.setFinanceCategoryName(this.financeCategoryName);
        excelDTO.setErrorMessage(this.getErrorMessage());
        return excelDTO;
    }
}

