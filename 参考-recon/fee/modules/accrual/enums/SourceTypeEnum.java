package org.bsq.tms.fee.modules.accrual.enums;

import lombok.Getter;

/**
 * 数据来源类型枚举
 */
@Getter
public enum SourceTypeEnum {
    
    /**
     * 出入库
     */
    OUTBOUND("OUTBOUND", "出入库"),
    
    /**
     * 仓租
     */
    RENT("RENT", "仓租"),
    
    /**
     * 补录
     */
    MANUAL("MANUAL", "补录");

    private final String code;
    private final String name;

    SourceTypeEnum(String code, String name) {
        this.code = code;
        this.name = name;
    }

    public static SourceTypeEnum fromCode(String code) {
        for (SourceTypeEnum type : values()) {
            if (type.getCode().equals(code)) {
                return type;
            }
        }
        throw new IllegalArgumentException("未知的来源类型: " + code);
    }
}

