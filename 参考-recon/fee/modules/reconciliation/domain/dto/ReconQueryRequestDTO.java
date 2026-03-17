package org.bsq.tms.fee.modules.reconciliation.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 对账列表查询入参
 */
@Schema(description = "对账列表查询入参")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ReconQueryRequestDTO extends ReconQueryRequestBaseDTO {

    @Min(1)
    @Schema(description = "页码，从1开始", example = "1", defaultValue = "1")
    private Integer pageNo;

    @Min(1)
    @Schema(description = "每页大小", example = "100", defaultValue = "100")
    private Integer pageSize;
}

