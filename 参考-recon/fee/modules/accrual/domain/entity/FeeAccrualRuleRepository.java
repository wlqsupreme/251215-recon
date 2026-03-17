package org.bsq.tms.fee.modules.accrual.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 费用计提规则仓库
 *
 * @author tms
 * @since 2025-11-25
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("fee_accrual_rule_repository")
@Schema(description = "费用计提规则仓库")
public class FeeAccrualRuleRepository implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 规则ID
     */
    @TableId(type = IdType.AUTO)
    @Schema(description = "规则ID")
    private Long id;

    /**
     * 规则编码
     */
    @Schema(description = "规则编码")
    private String ruleCode;

    /**
     * 场景 OUTBOUND/INBOUND/RENT/MANUAL
     */
    @Schema(description = "场景 OUTBOUND/INBOUND/RENT/MANUAL")
    private String scene;

    /**
     * 费用细项
     */
    @Schema(description = "费用细项")
    private String feeItem;

    /**
     * 命中条件表达式
     */
    @Schema(description = "命中条件表达式")
    private String conditionExpression;

    /**
     * 计算公式表达式
     */
    @Schema(description = "计算公式表达式")
    private String formulaExpression;

    /**
     * 必填参数清单(JSON)
     */
    @Schema(description = "必填参数清单(JSON)")
    private String requiredParams;

    /**
     * 关联价卡参数模板
     */
    @Schema(description = "关联价卡参数模板")
    private String priceTemplateKey;

    /**
     * 版本号
     */
    @Schema(description = "版本号")
    private String ruleVersion;

    /**
     * 生效日期
     */
    @Schema(description = "生效日期")
    private LocalDate effectiveFrom;

    /**
     * 失效日期
     */
    @Schema(description = "失效日期")
    private LocalDate effectiveTo;

    /**
     * 状态 ENABLED/DISABLED
     */
    @Schema(description = "状态 ENABLED/DISABLED")
    private String status;

    /**
     * 备注
     */
    @Schema(description = "备注")
    private String remark;

    /**
     * 创建人
     */
    @Schema(description = "创建人")
    private String createdBy;

    /**
     * 创建时间
     */
    @Schema(description = "创建时间")
    private LocalDateTime createdTime;

    /**
     * 修改人
     */
    @Schema(description = "修改人")
    private String updatedBy;

    /**
     * 修改时间
     */
    @Schema(description = "修改时间")
    private LocalDateTime updatedTime;
}

