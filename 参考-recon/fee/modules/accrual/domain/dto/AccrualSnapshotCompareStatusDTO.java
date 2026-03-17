package org.bsq.tms.fee.modules.accrual.domain.dto;

import org.bsq.tms.common.log.annotation.ChangeField;
import org.bsq.tms.common.log.annotation.ChangeObject;

import lombok.Data;

/**
 * 费用计提快照状态对比DTO
 * 
 * @author tms
 * @since 2025-11-20
 */
@Data
@ChangeObject
public class AccrualSnapshotCompareStatusDTO {

    @ChangeField(name = "计提快照ID", primaryKey = true, order = 1)
    private Long id;

    @ChangeField(name = "状态", compare = true, order = 2)
    private String status;

}
