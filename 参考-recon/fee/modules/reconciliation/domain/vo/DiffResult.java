package org.bsq.tms.fee.modules.reconciliation.domain.vo;

import org.bsq.tms.fee.modules.reconciliation.domain.enums.DiffType;

import java.util.ArrayList;
import java.util.List;

/**
 * 差异结果
 */
public class DiffResult {
    private final DiffType diffType;
    private final String diffFlag;
    private final List<DiffValue> diffValues;

    public DiffResult(DiffType diffType, String diffFlag, List<DiffValue> diffValues) {
        this.diffType = diffType;
        this.diffFlag = diffFlag;
        this.diffValues = diffValues;
    }

    public DiffResult(DiffType diffType) {
        this.diffType = diffType;
        this.diffFlag = diffType.getCode();
        this.diffValues = new ArrayList<>();
    }

    public DiffType getDiffType() {
        return diffType;
    }

    public String getDiffFlag() {
        return diffFlag;
    }

    public List<DiffValue> getDiffValues() {
        return diffValues;
    }
}

