package org.bsq.tms.fee.modules.reconciliation.domain.dto;

import java.util.List;
import lombok.Data;

/**
 * 差异阈值配置持久化载体
 */
@Data
public class ReconDiffThresholdConfigPayload {

    /**
     * 指标阈值列表
     */
    private List<ReconDiffThresholdMetricDTO> metrics;
}


