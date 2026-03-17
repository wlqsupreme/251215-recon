package org.bsq.tms.fee.modules.ecang.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 物流试算结果表（主表）
 * 
 * @author AI Assistant
 * @date 2025-10-23
 */
@Data
@TableName("tms_logistics_trial_calculation")
public class LogisticsTrialCalculation implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键ID
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 请求批次号（用于关联同一次请求的多个结果）
     */
    private String requestBatchNo;

    /**
     * 请求客户编号
     */
    private String customerNo;

    /**
     * 请求产品代码
     */
    private String requestProductCode;

    private String ruleId;

    private String ruleName;

    /**
     * 产品代码（返回）
     */
    private String productCode;

    /**
     * 产品名称
     */
    private String productName;

    /**
     * 产品名称（第二语言）
     */
    private String productNameLang2;

    /**
     * 货币代码
     */
    private String currencyCode;

    /**
     * 总价（原币种）
     */
    private BigDecimal totalPrice;

    /**
     * 总价（人民币）
     */
    private BigDecimal totalRmbPrice;

    /**
     * 计费重量
     */
    private BigDecimal chargedWeight;

    /**
     * 重量尺寸单位
     */
    private Integer weightSizeUnit;

    /**
     * 时效/生效时间
     */
    private String effectiveTime;

    /**
     * 收入分区名称
     */
    private String incomeZdName;

    /**
     * 是否偏远地区（0-否，1-是）
     */
    private Integer remoteFlag;

    /**
     * 是否存在费用偏差（0-否，1-是）
     */
    private Integer feeDeviation;

    /**
     * 创建时间
     */
    private LocalDateTime createdTime;

    /**
     * 更新时间
     */
    private LocalDateTime updatedTime;

    /**
     * 是否删除（0-未删除，1-已删除）
     */
    private Integer isDeleted;

    private String createdBy;

    private String updatedBy;
}

