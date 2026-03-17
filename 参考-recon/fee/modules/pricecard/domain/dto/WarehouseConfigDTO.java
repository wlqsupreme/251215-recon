package org.bsq.tms.fee.modules.pricecard.domain.dto;

import lombok.Data;

/**
 * 仓库配置DTO
 * 
 * @author TMS Team
 * @since 2025-10-25
 */
@Data
public class WarehouseConfigDTO {
    
    /**
     * 仓库代码
     */
    private String warehouseCode;

    /**
     * 仓库ID
     */
    private Long warehouseId;
    
    /**
     * 国家二字码
     */
    private String countryCode;
    
    /**
     * 币种
     */
    private String currency;
}

