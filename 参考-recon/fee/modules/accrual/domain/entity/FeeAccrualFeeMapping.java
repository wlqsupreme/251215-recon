package org.bsq.tms.fee.modules.accrual.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 费用映射表
 *
 * @author tms
 * @since 2025-11-18
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("fee_accrual_fee_mapping")
@Schema(description = "费用映射表")
public class FeeAccrualFeeMapping implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 费用映射ID
     */
    @TableId(type = IdType.AUTO)
    @Schema(description = "费用映射ID")
    private Long id;

    /**
     * 服务商编码
     */
    @TableField("sp_code")
    @Schema(description = "服务商编码")
    private String spCode;

    /**
     * 收费项目
     */
    @TableField("charge_item")
    @Schema(description = "收费项目")
    private String chargeItem;

    /**
     * 费用类型
     */
    @TableField("fee_type")
    @Schema(description = "费用类型")
    private String feeType;

    /**
     * 费用名称
     */
    @TableField("fee_name")
    @Schema(description = "费用名称")
    private String feeName;

    /**
     * 计费单位
     */
    @TableField("unit")
    @Schema(description = "计费单位")
    private String unit;

    /**
     * BSQ费用计提最小维度编码
     */
    @TableField("bsq_fee_code")
    @Schema(description = "BSQ费用计提最小维度编码")
    private String bsqFeeCode;

    /**
     * BSQ财务分类最小维度编码
     */
    @TableField("finance_category_code")
    @Schema(description = "BSQ财务分类最小维度编码")
    private String financeCategoryCode;

    /**
     * 启用状态 0禁用 1启用
     */
    @TableField("status")
    @Schema(description = "启用状态 0禁用 1启用")
    private Integer status;

    /**
     * 来源（IMPORT/UI）
     */
    @TableField("last_updated_from")
    @Schema(description = "来源（IMPORT/UI）")
    private String lastUpdatedFrom;

    /**
     * 创建人
     */
    @TableField("created_by")
    @Schema(description = "创建人")
    private String createdBy;

    /**
     * 创建时间
     */
    @TableField("created_time")
    @Schema(description = "创建时间")
    private LocalDateTime createdTime;

    /**
     * 修改人
     */
    @TableField("updated_by")
    @Schema(description = "修改人")
    private String updatedBy;

    /**
     * 修改时间
     */
    @TableField("updated_time")
    @Schema(description = "修改时间")
    private LocalDateTime updatedTime;

    /**
     * 删除标志（0=未删除，1=已删除）
     * 注意：不使用 @TableLogic，手动处理软删除
     */
    @TableField("is_deleted")
    @Schema(description = "删除标志（0=未删除，1=已删除）")
    private Integer isDeleted;
}
