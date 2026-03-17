package org.bsq.tms.fee.modules.base.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.util.List;

/**
 * 列头查询请求
 */
@Data
@Schema(description = "列头查询请求参数")
public class BaseColumnConfigQueryRequest {

    @NotBlank(message = "reportName不能为空")
    @Schema(description = "报告名称", requiredMode = Schema.RequiredMode.REQUIRED)
    private String reportName;

    @Schema(description = "字段ID列表，若为空则查询全部")
    private List<Long> list;

    @Schema(description = "导出标识，非空表示仅查询展示字段")
    private String export;
}


