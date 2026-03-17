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
 * 费用计提任务日志表
 *
 * @author tms
 * @since 2025-11-25
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("fee_accrual_task_log")
@Schema(description = "费用计提任务日志表")
public class FeeAccrualTaskLog implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    @TableId(type = IdType.AUTO)
    @Schema(description = "主键")
    private Long id;

    /**
     * 任务ID
     */
    @Schema(description = "任务ID")
    private String taskId;

    /**
     * 触发模式 CRON/MANUAL/RETRY
     */
    @Schema(description = "触发模式 CRON/MANUAL/RETRY")
    private String triggerMode;

    /**
     * 费用类型 OUTBOUND/INBOUND/RENT/MANUAL
     */
    @Schema(description = "费用类型 OUTBOUND/INBOUND/RENT/MANUAL")
    private String jobType;

    /**
     * 任务范围（日期区间/业务单号列表）
     */
    @Schema(description = "任务范围（日期区间/业务单号列表）")
    private String scopeJson;

    /**
     * 分布式锁键值
     */
    @Schema(description = "分布式锁键值")
    private String lockKey;

    /**
     * 任务状态 RUNNING/SUCCESS/FAILED/PARTIAL
     */
    @Schema(description = "任务状态 RUNNING/SUCCESS/FAILED/PARTIAL")
    private String status;

    /**
     * 开始时间
     */
    @Schema(description = "开始时间")
    private LocalDateTime startedAt;

    /**
     * 结束时间
     */
    @Schema(description = "结束时间")
    private LocalDateTime finishedAt;

    /**
     * 操作人（手动触发）
     */
    @Schema(description = "操作人（手动触发）")
    private String operator;

    /**
     * 失败编码
     */
    @Schema(description = "失败编码")
    private String errorCode;

    /**
     * 失败描述
     */
    @Schema(description = "失败描述")
    private String errorMessage;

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

