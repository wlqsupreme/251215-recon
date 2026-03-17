package org.bsq.tms.fee.modules.accrual.domain.dto;

import lombok.Data;
import org.bsq.tms.common.log.annotation.ChangeField;
import org.bsq.tms.common.log.annotation.ChangeObject;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 费用计提快照重新计提状态对比DTO - 用于重新计提操作日志记录
 *
 * @author tms
 * @since 2025-11-25
 */
@Data
@ChangeObject
public class FeeAccrualReAccrualCompareDTO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ChangeField(name = "计提快照ID", primaryKey = true, order = 0)
    private Long accrualId;

    @ChangeField(name = "状态", compare = true, order = 1)
    private String status;

    @ChangeField(name = "创建人", compare = true, order = 2)
    private String createdBy;

    @ChangeField(name = "创建时间", compare = true, order = 3)
    private Date createdTime;

    @ChangeField(name = "更新人", compare = true, order = 4)
    private String updatedBy;

    @ChangeField(name = "更新时间", compare = true, order = 5)
    private Date updatedTime;

}

