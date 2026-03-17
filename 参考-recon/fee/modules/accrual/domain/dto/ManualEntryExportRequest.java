package org.bsq.tms.fee.modules.accrual.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 费用补录导出请求
 */
@Data
@Schema(description = "费用补录导出请求")
public class ManualEntryExportRequest implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @Schema(description = "勾选导出的补录单ID列表，若为空则导出当前筛选条件下的全部数据", example = "[1001,1002]")
    private List<Long> selectedEntryIds;

    @Schema(description = "导出条件快照")
    @Valid
    private ManualEntryQueryRequest queryCondition;
}

