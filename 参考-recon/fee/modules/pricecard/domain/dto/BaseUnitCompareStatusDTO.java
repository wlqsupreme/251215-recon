package org.bsq.tms.fee.modules.pricecard.domain.dto;

import org.bsq.tms.common.log.annotation.ChangeField;
import org.bsq.tms.common.log.annotation.ChangeObject;

import lombok.Data;

/**
 * @Author：qh --- @Date：2025/11/12 8:40
 */
@Data
@ChangeObject
public class BaseUnitCompareStatusDTO {

    @ChangeField(name = "单位ID", primaryKey = true, order = 1)
    private Long id;
    @ChangeField(name = "状态", compare = true, order = 2)
    private String status;

}
