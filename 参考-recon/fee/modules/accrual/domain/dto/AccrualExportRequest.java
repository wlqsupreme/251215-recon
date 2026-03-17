package org.bsq.tms.fee.modules.accrual.domain.dto;

import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 计提结果导出请求
 */
@Data
@Schema(description = "计提结果导出请求")
public class AccrualExportRequest extends AccrualSnapshotQueryRequest {

    @Schema(description = "导出字段", example = "true")
    private List<String> exportColumnList;

}


