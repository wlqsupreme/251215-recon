package org.bsq.tms.fee.modules.accrual.domain.enums;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * 费用计提任务状态
 */
public enum FeeAccrualStatus {
    PENDING,
    RUNNING,
    SUCCESS,
    FAILED;

    private static final Set<String> NAMES = new HashSet<>();

    static {
        Arrays.stream(values()).forEach(status -> NAMES.add(status.name()));
    }

    public static boolean contains(String status) {
        return status != null && NAMES.contains(status.toUpperCase());
    }
}


