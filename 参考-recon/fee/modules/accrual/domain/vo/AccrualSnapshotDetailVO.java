package org.bsq.tms.fee.modules.accrual.domain.vo;

import java.math.BigDecimal;
import java.util.Map;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 计提快照详情视图
 */
@Data
@Schema(description = "计提快照详情数据")
public class AccrualSnapshotDetailVO {

    @Schema(description = "快照ID", example = "101")
    private Long accrualId;

    @Schema(description = "任务ID", example = "TASK20251112001")
    private String taskId;

    @Schema(description = "明细ID", example = "1001")
    private Long detailId;

    @Schema(description = "费用明细")
    Map<String, BigDecimal> feeDetailMap;

    @Schema(description = "费用汇总")
    Map<String, BigDecimal> feeTotalMap;

    @Schema(description = "价格表名称")
    private String priceName;
}


