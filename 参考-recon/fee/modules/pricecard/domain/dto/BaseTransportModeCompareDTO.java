package org.bsq.tms.fee.modules.pricecard.domain.dto;

import org.bsq.tms.common.log.annotation.ChangeField;
import org.bsq.tms.common.log.annotation.ChangeObject;

import lombok.Data;

/**
 * 运输方式对比DTO
 * 
 * @author tms
 * @since 2025-11-12
 */
@Data
@ChangeObject
public class BaseTransportModeCompareDTO {

    @ChangeField(name = "运输方式ID", primaryKey = true, order = 0)
    private Long transportId;

    @ChangeField(name = "运输方式", compare = true, order = 1)
    private String transportName;

    @ChangeField(name = "运输大类", compare = true, order = 2)
    private String transportCategory;

    @ChangeField(name = "运输方式编码", compare = true, order = 3)
    private String transportCode;

    @ChangeField(name = "是否自提", compare = true, order = 4)
    private String selfDelivery;

}

