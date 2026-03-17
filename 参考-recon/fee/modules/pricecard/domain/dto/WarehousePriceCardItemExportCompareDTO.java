package org.bsq.tms.fee.modules.pricecard.domain.dto;

import lombok.Data;
import org.bsq.tms.common.log.annotation.ChangeField;
import org.bsq.tms.common.log.annotation.ChangeObject;

@Data
@ChangeObject(value = "费用项明细", asTableRow = true)
public class WarehousePriceCardItemExportCompareDTO {


    @ChangeField(name = "费项分类", compare = true, order = 1)
    private String feeCategory;
    @ChangeField(name = "费用项", primaryKey = true,compare = true, order = 2)
    private String feeItem;

}
