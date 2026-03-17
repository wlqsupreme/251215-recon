package org.bsq.tms.fee.modules.pricecard.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serializable;

/**
 * 仓库价卡禁用配置请求DTO
 *
 * @author TMS Team
 * @since 2025-10-24
 */
@Data
@Schema(description = "仓库价卡禁用配置请求DTO")
public class WarehousePrcDisableRequestDTO implements Serializable {
    
    private static final long serialVersionUID = 1L;
    
    @Schema(description = "配置ID", required = true, example = "1")
    @NotNull(message = "配置ID不能为空")
    private Long id;
}

