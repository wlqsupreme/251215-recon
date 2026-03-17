package org.bsq.tms.fee.modules.accrual.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 费用补录重新计提请求
 */
@Data
@Schema(description = "费用补录重新计提请求")
public class ManualEntryReaccrualRequest implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @NotEmpty(message = "请选择至少一条补录单")
    @Schema(description = "需要重新计提的补录单ID列表", example = "[1001,1002]")
    private List<Long> entryIds;

    @Schema(description = "操作备注", example = "重新计提补录单，核对差异")
    private String remark;
}

