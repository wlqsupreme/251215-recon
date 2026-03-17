package org.bsq.tms.fee.modules.pricecard.domain.dto;

import lombok.Data;
import org.bsq.tms.common.log.annotation.ChangeField;
import org.bsq.tms.common.log.annotation.ChangeObject;

@Data
@ChangeObject
public class PriceCardStatusCompareDTO {
    @ChangeField(name = "价卡ID", compare = false, primaryKey = true, order = 1)
    private Long id;
    @ChangeField(name = "状态", compare = true, order = 2)
    private String status;
}
