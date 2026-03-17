package org.bsq.tms.fee.modules.reconciliation.domain.vo;

import org.bsq.tms.fee.modules.reconciliation.domain.enums.DiffType;

import java.math.BigDecimal;

/**
 * 差异值
 */
public class DiffValue {
    private final DiffType diffType;
    private final BigDecimal billValue;
    private final BigDecimal accrualValue;
    private final String unit;
    private final BigDecimal thresholdRatio;
    private final BigDecimal thresholdAbs;
    private final boolean hitThreshold;

    public DiffValue(DiffType diffType, BigDecimal billValue, BigDecimal accrualValue, String unit) {
        this(diffType, billValue, accrualValue, unit, null, null, false);
    }

    public DiffValue(DiffType diffType, BigDecimal billValue, BigDecimal accrualValue, String unit,
                     BigDecimal thresholdRatio, BigDecimal thresholdAbs, boolean hitThreshold) {
        this.diffType = diffType;
        this.billValue = billValue;
        this.accrualValue = accrualValue;
        this.unit = unit;
        this.thresholdRatio = thresholdRatio;
        this.thresholdAbs = thresholdAbs;
        this.hitThreshold = hitThreshold;
    }

    public DiffType getDiffType() {
        return diffType;
    }

    public String getDiffTypeCode() {
        return diffType != null ? diffType.getCode() : null;
    }

    public BigDecimal getBillValue() {
        return billValue;
    }

    public BigDecimal getAccrualValue() {
        return accrualValue;
    }

    public String getUnit() {
        return unit;
    }

    public BigDecimal getThresholdRatio() {
        return thresholdRatio;
    }

    public BigDecimal getThresholdAbs() {
        return thresholdAbs;
    }

    public boolean isHitThreshold() {
        return hitThreshold;
    }
}

