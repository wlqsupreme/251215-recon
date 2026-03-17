package org.bsq.tms.fee.modules.base.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serializable;

/**
 * 运输方式状态更新参数
 *
 * @author tms
 * @since 2025-11-10
 */
@Data
@Schema(description = "运输方式状态更新参数")
public class BaseTransportModeStatusUpdateParam implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "运输方式ID", requiredMode = Schema.RequiredMode.REQUIRED, example = "1")
    @NotNull(message = "运输方式ID不能为空")
    private Long transportId;

    @Schema(description = "状态：0-不可用，1-启用中", 
            requiredMode = Schema.RequiredMode.REQUIRED, 
            allowableValues = {"0", "1"}, 
            example = "1")
    @NotNull(message = "状态不能为空")
    private Integer status;
}

