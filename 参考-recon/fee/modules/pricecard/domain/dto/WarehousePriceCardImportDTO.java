package org.bsq.tms.fee.modules.pricecard.domain.dto;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 仓库价卡导入DTO
 */
@Data
public class WarehousePriceCardImportDTO {

    /**
     * 行号
     */
    private Integer rowIndex;

    /**
     * 费项分类（中文）
     */
    private String feeCategory;

    /**
     * 费项分类（code）
     */
    private String feeCategoryCode;

    /**
     * 费用项（中文）
     */
    private String feeItem;

    /**
     * 费用项（code）
     */
    private String feeItemCode;

    /**
     * 入库属性（中文）
     */
    private String inboundAttr;

    /**
     * 入库属性（code）
     */
    private String inboundAttrCode;

    /**
     * 国际运输方式（中文）
     */
    private String transportMode;

    /**
     * 国际运输方式（code）
     */
    private String transportModeCode;

    /**
     * 入库方式（中文）
     */
    private String inboundMode;

    /**
     * 入库方式（code）
     */
    private String inboundModeCode;

    /**
     * 库存类型（中文）
     */
    private String inventoryType;

    /**
     * 库存类型（code）
     */
    private String inventoryTypeCode;

    /**
     * 派送方式（中文）
     */
    private String deliveryMode;

    /**
     * 派送方式（code）
     */
    private String deliveryModeCode;

    /**
     * 订单属性（中文）
     */
    private String orderAttr;

    /**
     * 订单属性（code）
     */
    private String orderAttrCode;

    /**
     * 计费条件1（中文）
     */
    private String billingCondition1;

    /**
     * 计费条件1（code）
     */
    private String billingCondition1Code;

    /**
     * 条件规则1
     */
    private String conditionRule1;

    /**
     * 计费条件2（中文）
     */
    private String billingCondition2;

    /**
     * 计费条件2（code）
     */
    private String billingCondition2Code;

    /**
     * 条件规则2
     */
    private String conditionRule2;

    /**
     * 计费条件3（中文）
     */
    private String billingCondition3;

    /**
     * 计费条件3（code）
     */
    private String billingCondition3Code;

    /**
     * 条件规则3
     */
    private String conditionRule3;

    /**
     * 收费金额1
     */
    private String chargedAmount1;

    /**
     * 计费单位1（中文）
     */
    private String billingUnit1;

    /**
     * 计费单位1（code）
     */
    private String billingUnit1Code;

    /**
     * 收费金额2
     */
    private String chargedAmount2;

    /**
     * 计费单位2（中文）
     */
    private String billingUnit2;

    /**
     * 计费单位2（code）
     */
    private String billingUnit2Code;

    /**
     * 封顶费
     */
    private String maxCharge;

    /**
     * 是否参与分仓分渠道（中文）
     */
    private String participateAllocation;

    /**
     * 是否参与分仓分渠道（code）
     */
    private String participateAllocationCode;

    /**
     * 计算表达式（生成后的表达式，用于保存到数据库）
     */
    private String calculationExpression;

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
        return !this.errors.isEmpty();
    }
}

