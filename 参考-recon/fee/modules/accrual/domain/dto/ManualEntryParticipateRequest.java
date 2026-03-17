package org.bsq.tms.fee.modules.accrual.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 参与计提请求
 */
@Data
@Schema(description = "参与计提请求")
public class ManualEntryParticipateRequest implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @NotEmpty
    @Schema(description = "补录单ID列表", example = "[1001,1002]")
    private List<Long> entryIds;
}

