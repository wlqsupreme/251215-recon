package org.bsq.tms.fee.modules.pricecard.domain.dto;

import lombok.Data;
import org.bsq.tms.common.log.annotation.ChangeField;
import org.bsq.tms.common.log.annotation.ChangeObject;

@Data
@ChangeObject("计费条件列表")
public class WarehousePriceCardFeeItemConditionCompareDTO {

    @ChangeField(name = "条件编码（英文变量名）", primaryKey = true, display = true, order = 1)
    private String conditionCode;

    /**
     * 条件中文名称
     */
    @ChangeField(name = "计费条件", compare = true, order = 2)
    private String conditionNameCn;

    /**
     * 条件表达式(原始值)
     */
    @ChangeField(name = "条件表达式(原始值)", compare = true, order = 3)
    private String conditionExpressionName;
}
