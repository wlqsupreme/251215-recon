package org.bsq.tms.fee.modules.pricecard.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 仓库价卡重量尺寸条件DTO
 *
 * @author TMS Team
 * @since 2025-10-24
 */
@Data
@Schema(description = "仓库价卡重量尺寸条件DTO")
public class WarehousePrcOverRuleConditionDTO implements Serializable {
    
    private static final long serialVersionUID = 1L;
    
    @Schema(description = "条件序号（分组，同一括号里的传相同值）", example = "1")
    private Integer overIndex;
    
    @Schema(description = "判断类型", example = "10")
    private String overType;
    
    @Schema(description = "判断符号", example = "gt")
    private String overSign;
    
    @Schema(description = "判断值", example = "1")
    private BigDecimal overValue;
}

