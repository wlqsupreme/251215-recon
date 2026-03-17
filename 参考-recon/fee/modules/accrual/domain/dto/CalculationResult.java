package org.bsq.tms.fee.modules.accrual.domain.dto;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 计算结果
 * CalculationEngine输出的单个费用计算结果
 */
@Data
public class CalculationResult implements Serializable {

    /**
     * 源标准化记录（关联原始数据）
     */
    private StandardizedRecord sourceRecord;

    /**
     * 一级业务类型
     */
    private String bizTypeLevel1;

    /**
     * 二级业务类型
     */
    private String bizTypeLevel2;

    /**
     * 三级业务类型
     */
    private String bizTypeLevel3;

    /**
     * 费用大类
     */
    private String feeTypeLevel1;

    /**
     * 费用中类
     */
    private String feeTypeLevel2;

    /**
     * 费用小类
     */
    private String feeTypeLevel3;

    /**
     * 费用计提最小维度
     */
    private String feeDimension;

    /**
     * 费用单价
     */
    private BigDecimal unitPrice;

    /**
     * 费用金额
     */
    private BigDecimal amount;

    /**
     * 计算公式描述
     */
    private String calcFormula;

    /**
     * 价卡ID
     */
    private String priceTableId;

    /**
     * 规则编码
     */
    private String ruleCode;

    /**
     * 规则名称
     */
    private String ruleName;

    /**
     * 是否成功
     */
    private Boolean success;

    /**
     * 失败原因
     */
    private String failureReason;

    /**
     * 异常类型
     */
    private String issueType;
}

