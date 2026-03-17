package org.bsq.tms.fee.modules.accrual.enums;

import lombok.Getter;

/**
 * 仓租计提周期类型枚举
 */
@Getter
public enum RentCycleTypeEnum {
    
    /**
     * 按日计提
     */
    DAY("DAY", "按日计提"),
    
    /**
     * 按周计提
     */
    WEEK("WEEK", "按周计提");

    private final String code;
    private final String name;

    RentCycleTypeEnum(String code, String name) {
        this.code = code;
        this.name = name;
    }

    public static RentCycleTypeEnum fromCode(String code) {
        for (RentCycleTypeEnum type : values()) {
            if (type.getCode().equals(code)) {
                return type;
            }
        }
        throw new IllegalArgumentException("未知的周期类型: " + code);
    }
}

