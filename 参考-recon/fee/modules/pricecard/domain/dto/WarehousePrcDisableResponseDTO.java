package org.bsq.tms.fee.modules.pricecard.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;

/**
 * 仓库价卡禁用配置响应DTO
 *
 * @author TMS Team
 * @since 2025-10-24
 */
@Data
@Schema(description = "仓库价卡禁用配置响应DTO")
public class WarehousePrcDisableResponseDTO implements Serializable {
    
    private static final long serialVersionUID = 1L;
    
    @Schema(description = "是否成功", example = "true")
    private Boolean success;
    
    @Schema(description = "响应码", example = "200")
    private Integer code;
    
    @Schema(description = "响应消息", example = "操作成功")
    private String message;
    
    @Schema(description = "返回数据")
    private Object result;
    
    @Schema(description = "时间戳", example = "1729858324000")
    private Long timestamp;
}

