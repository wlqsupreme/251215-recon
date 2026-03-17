package org.bsq.tms.fee.modules.accrual.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 费用计提质量异常表
 *
 * @author tms
 * @since 2025-11-25
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("fee_accrual_quality_issue")
@Schema(description = "费用计提质量异常表")
public class FeeAccrualQualityIssue implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 异常记录ID
     */
    @TableId(type = IdType.AUTO)
    @Schema(description = "异常记录ID")
    private Long id;

    /**
     * 关联分摊明细ID
     */
    @Schema(description = "关联分摊明细ID")
    private Long detailId;

    /**
     * 任务ID
     */
    @Schema(description = "任务ID")
    private String taskId;

    private String sourceType;

    private String sourceDocNo;

    private String businessCode;

    private String businessType;

    private String warehouseCode;

    private String issueDescription;

    /**
     * 异常类型
     */
    @Schema(description = "异常类型")
    private String issueType;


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

