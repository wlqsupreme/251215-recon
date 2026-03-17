package org.bsq.tms.fee.modules.ecang.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 物流试算费用明细表（子表）
 * 
 * @author AI Assistant
 * @date 2025-10-23
 */
@Data
@TableName("tms_logistics_trial_fee")
public class LogisticsTrialFee implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键ID
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 试算结果表主键ID（外键关联）
     */
    private Long trialCalculationId;

    /**
     * 请求批次号
     */
    private String requestBatchNo;

    /**
     * 产品代码
     */
    private String productCode;

    /**
     * 费用类型代码
     */
    private String expenseType;

    /**
     * 费用类型文本
     */
    private String expenseTypeDictText;

    /**
     * 费用金额（原币种）
     */
    private BigDecimal expenseAmount;

    private BigDecimal unitPrice;

    /**
     * 人民币金额
     */
    private BigDecimal rmbAmount;

    /**
     * 货币代码
     */
    private String currencyCode;

    /**
     * 汇率
     */
    private BigDecimal currencyRate;

    /**
     * 创建时间
     */
    private LocalDateTime createdTime;

    /**
     * 更新时间
     */
    private LocalDateTime updatedTime;

    private Integer isDeleted;

    private String createdBy;

    private String updatedBy;
}
