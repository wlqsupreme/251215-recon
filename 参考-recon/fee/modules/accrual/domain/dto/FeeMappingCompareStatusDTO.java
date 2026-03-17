package org.bsq.tms.fee.modules.accrual.domain.dto;

import lombok.Data;
import org.bsq.tms.common.log.annotation.ChangeField;
import org.bsq.tms.common.log.annotation.ChangeObject;

/**
 * 费用映射状态对比DTO（用于操作日志）
 *
 * @author tms
 * @since 2025-11-26
 */
@Data
@ChangeObject
public class FeeMappingCompareStatusDTO {

    /**
     * 费用映射ID
     */
    @ChangeField(name = "费用映射ID", primaryKey = true, order = 1)
    private Long id;

    /**
     * 状态
     */
    @ChangeField(name = "状态", compare = true, order = 2)
    private String status;
}

