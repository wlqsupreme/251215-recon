package org.bsq.tms.fee.modules.pricecard.domain.dto;

import org.bsq.tms.common.log.annotation.ChangeField;
import org.bsq.tms.common.log.annotation.ChangeObject;

import lombok.Data;

/**
 * 运输方式状态对比DTO
 * 
 * @author tms
 * @since 2025-11-12
 */
@Data
@ChangeObject
public class BaseTransportModeCompareStatusDTO {

    @ChangeField(name = "运输方式ID", primaryKey = true, order = 1)
    private Long id;
    
    @ChangeField(name = "状态", compare = true, order = 2)
    private String status;

}

