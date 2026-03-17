package org.bsq.tms.fee.modules.reconciliation.domain.vo;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;
import lombok.Builder;
import lombok.Value;

/**
 * 对账配置详情响应（包含默认配置和用户配置列表）
 */
@Value
@Builder
public class ReconConfigDetailVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 默认配置
     */
    ReconBillNoConfigVO defaultBillNoConfig;

    /**
     * 默认差异阈值配置
     */
    ReconDiffThresholdVO defaultDiffThresholdConfig;

    /**
     * 用户对账单号配置列表
     */
    List<ReconBillNoConfigVO> userBillNoConfigs;

    /**
     * 用户差异阈值配置列表
     */
    List<ReconDiffThresholdVO> userDiffThresholdConfigs;
}
