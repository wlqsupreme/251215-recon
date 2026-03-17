package org.bsq.tms.fee.modules.pricecard.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 价卡状态更新参数
 */
@Data
@Schema(description = "价卡状态更新参数")
public class PriceCardStatusUpdateParam implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "价卡ID列表（支持批量）", requiredMode = Schema.RequiredMode.REQUIRED, example = "[1, 2, 3]")
    @NotEmpty(message = "价卡ID列表不能为空")
    private List<Long> ids;

    @Schema(description = "状态：-1-已废弃，0-不可用，1-启用中", 
            requiredMode = Schema.RequiredMode.REQUIRED, 
            allowableValues = {"-1", "0", "1"}, 
            example = "1")
    @NotNull(message = "状态不能为空")
    private Integer status;

}

