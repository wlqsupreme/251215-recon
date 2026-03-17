package org.bsq.tms.fee.modules.reconciliation.domain.dto;

import java.util.List;
import lombok.Builder;
import lombok.Data;

/**
 * 对账标记消息
 */
@Data
@Builder
public class ReconFlagMessage {

    /**
     * 源类型：BILL / ACCRUAL
     */
    private String sourceType;

    /**
     * 主键ID列表
     */
    private List<Long> ids;

    /**
     * 更新时间戳（毫秒）
     */
    private Long updatedAt;
}


