package org.bsq.tms.fee.modules.reconciliation.domain.vo;

import java.math.BigDecimal;

/**
 * 阈值检查结果
 */
public class ThresholdCheckResult {
    private final boolean hitThreshold;
    private final BigDecimal thresholdRatio;
    private final BigDecimal thresholdAbs;

    public ThresholdCheckResult(boolean hitThreshold, BigDecimal thresholdRatio, BigDecimal thresholdAbs) {
        this.hitThreshold = hitThreshold;
        this.thresholdRatio = thresholdRatio;
        this.thresholdAbs = thresholdAbs;
    }

    public boolean isHitThreshold() {
        return hitThreshold;
    }

    public BigDecimal getThresholdRatio() {
        return thresholdRatio;
    }

    public BigDecimal getThresholdAbs() {
        return thresholdAbs;
    }
}

