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
 * 费用计提上游同步日志表
 *
 * @author tms
 * @since 2025-11-25
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("fee_accrual_source_sync_log")
@Schema(description = "费用计提上游同步日志表")
public class FeeAccrualSourceSyncLog implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    @TableId(type = IdType.AUTO)
    @Schema(description = "主键")
    private Long id;

    /**
     * 来源类型 OUTBOUND/RENT/MANUAL
     */
    @Schema(description = "来源类型 OUTBOUND/RENT/MANUAL")
    private String sourceType;

    /**
     * 业务日期或批次日期
     */
    @Schema(description = "业务日期或批次日期")
    private LocalDate bizDate;

    /**
     * 上游批次号
     */
    @Schema(description = "上游批次号")
    private String batchNo;

    /**
     * 状态 INIT/PROCESSING/READY/FAILED
     */
    @Schema(description = "状态 INIT/PROCESSING/READY/FAILED")
    private String status;

    /**
     * 预期应到条数
     */
    @Schema(description = "预期应到条数")
    private Integer expectedCount;

    /**
     * 实际入库条数
     */
    @Schema(description = "实际入库条数")
    private Integer actualCount;

    /**
     * 校验码/快照哈希
     */
    @Schema(description = "校验码/快照哈希")
    private String checksum;

    /**
     * 标记 READY 的时间
     */
    @Schema(description = "标记 READY 的时间")
    private LocalDateTime readyTime;

    /**
     * 备注/异常说明
     */
    @Schema(description = "备注/异常说明")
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

