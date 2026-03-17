package org.bsq.tms.fee.modules.accrual.domain.dto;

import lombok.Data;
import org.bsq.tms.common.log.annotation.ChangeField;
import org.bsq.tms.common.log.annotation.ChangeObject;

import java.io.Serial;
import java.io.Serializable;

/**
 * 费用补录单状态对比DTO - 用于状态变更操作日志记录（参与计提、失效等）
 *
 * @author tms
 * @since 2025-11-25
 */
@Data
@ChangeObject
public class ManualEntryAccrualCompareDTO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ChangeField(name = "补录单ID", primaryKey = true, order = 0)
    private Long entryId;

    @ChangeField(name = "是否已计提", compare = true, order = 1)
    private String accrualFlag;

}

