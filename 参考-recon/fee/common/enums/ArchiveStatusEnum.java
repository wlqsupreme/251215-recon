package org.bsq.tms.fee.common.enums;

import lombok.Getter;

/**
 * 归档状态枚举
 *
 * @author linyinghao
 * @since 2025-10-16
 */
@Getter
public enum ArchiveStatusEnum {

    /**
     * 正常：当前生效的数据
     */
    NORMAL(0, "正常"),

    /**
     * 待归档：标记为待归档，等待异步任务归档
     */
    PENDING_ARCHIVE(1, "待归档"),

    /**
     * 已归档：已完成归档
     */
    ARCHIVED(2, "已归档");

    private final Integer code;
    private final String description;

    ArchiveStatusEnum(Integer code, String description) {
        this.code = code;
        this.description = description;
    }

    /**
     * 根据code获取枚举
     */
    public static ArchiveStatusEnum fromCode(Integer code) {
        if (code == null) {
            return null;
        }
        for (ArchiveStatusEnum status : values()) {
            if (status.getCode().equals(code)) {
                return status;
            }
        }
        return null;
    }

    /**
     * 验证code是否有效
     */
    public static boolean isValid(Integer code) {
        return fromCode(code) != null;
    }
}

