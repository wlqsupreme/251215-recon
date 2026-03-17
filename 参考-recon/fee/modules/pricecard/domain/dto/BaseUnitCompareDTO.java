package org.bsq.tms.fee.modules.pricecard.domain.dto;

import org.bsq.tms.common.log.annotation.ChangeField;
import org.bsq.tms.common.log.annotation.ChangeObject;

import lombok.Data;

/**
 * @Author：qh --- @Date：2025/11/12 8:40
 */
@Data
@ChangeObject
public class BaseUnitCompareDTO {

    @ChangeField(name = "单位ID", primaryKey = true, order = 0)
    private Long unitId;

    @ChangeField(name = "单位名称", compare = true, order = 1)
    private String unitName;

    @ChangeField(name = "单位类型", compare = true, order = 2)
    private String unitType;

    @ChangeField(name = "备注", compare = true, order = 3)
    private String remark;

}
