package org.bsq.tms.fee.modules.reconciliation.domain.enums;

import lombok.Getter;

/**
 * 对账源类型枚举
 */
@Getter
public enum ReconSourceType {
    /**
     * 账单视角
     */
    BILL("BILL", "账单"),

    /**
     * 计提视角
     */
    ACCRUAL("ACCRUAL", "计提");

    private final String code;
    private final String desc;

    ReconSourceType(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    /**
     * 根据code获取枚举
     */
    public static ReconSourceType fromCode(String code) {
        if (code == null) {
            return null;
        }
        for (ReconSourceType type : values()) {
            if (type.code.equals(code)) {
                return type;
            }
        }
        return null;
    }
}

