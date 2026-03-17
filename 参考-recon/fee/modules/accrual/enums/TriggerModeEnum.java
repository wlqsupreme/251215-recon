package org.bsq.tms.fee.modules.accrual.enums;

import lombok.Getter;

/**
 * 触发模式枚举
 */
@Getter
public enum TriggerModeEnum {
    
    /**
     * 定时任务
     */
    CRON("CRON", "定时任务"),
    
    /**
     * 手动触发
     */
    MANUAL("MANUAL", "手动触发"),
    
    /**
     * 重试
     */
    RETRY("RETRY", "重试");

    private final String code;
    private final String name;

    TriggerModeEnum(String code, String name) {
        this.code = code;
        this.name = name;
    }

    public static TriggerModeEnum fromCode(String code) {
        for (TriggerModeEnum mode : values()) {
            if (mode.getCode().equals(code)) {
                return mode;
            }
        }
        throw new IllegalArgumentException("未知的触发模式: " + code);
    }
}

