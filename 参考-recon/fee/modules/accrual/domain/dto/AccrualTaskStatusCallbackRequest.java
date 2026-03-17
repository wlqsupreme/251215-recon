package org.bsq.tms.fee.modules.accrual.domain.dto;

import java.math.BigDecimal;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 计提任务状态回调请求
 */
@Data
@Schema(description = "计提任务状态回调请求")
public class AccrualTaskStatusCallbackRequest {

    /**
     * 任务ID
     */
    @NotBlank(message = "任务ID不能为空")
    @Schema(description = "计提任务ID", example = "TASK20251112001")
    private String taskId;

    /**
     * 任务状态 PENDING/SUCCESS/FAILED
     */
    @NotBlank(message = "任务状态不能为空")
    @Schema(description = "任务状态（PENDING/SUCCESS/FAILED）", example = "SUCCESS")
    private String status;

    /**
     * 总金额
     */
    @Schema(description = "计提总金额，单位：元，失败可为空", example = "12345.6700")
    private BigDecimal totalAmount;

    /**
     * 失败原因或备注
     */
    @Schema(description = "失败原因或备注信息", example = "计算成功")
    private String remark;

    /**
     * 明细数量
     */
    @Schema(description = "写入的明细记录数量", example = "2800")
    private Long detailCount;
}


