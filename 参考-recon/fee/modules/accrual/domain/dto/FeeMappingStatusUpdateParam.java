package org.bsq.tms.fee.modules.accrual.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 费用映射状态更新参数
 *
 * @author tms
 * @since 2025-11-18
 */
@Data
@Schema(description = "费用映射状态更新参数")
public class FeeMappingStatusUpdateParam implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 费用映射ID列表
     */
    @NotEmpty(message = "费用映射ID列表不能为空")
    @Schema(description = "费用映射ID列表", required = true)
    private List<Long> ids;

    /**
     * 状态 0不可用 1启用中
     */
    @NotNull(message = "状态不能为空")
    @Schema(description = "状态 0不可用 1启用中", required = true)
    private Integer status;
}

