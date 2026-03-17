package org.bsq.tms.fee.common.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 费用补录相关枚举
 */
public final class ManualEntryEnums {

    private ManualEntryEnums() {
    }

    /**
     * 计提标识
     */
    @Getter
    @AllArgsConstructor
    public enum AccrualFlag {
        YES(1, "是"),
        NO(0, "否");

        private final Integer code;
        private final String desc;
    }

    /**
     * 失效标识
     */
    @Getter
    @AllArgsConstructor
    public enum InvalidFlag {
        VALID(0),
        INVALID(1);

        private final int code;
    }

    /**
     * 附件标识
     */
    @Getter
    @AllArgsConstructor
    public enum AttachmentFlag {
        NO_ATTACHMENT(0),
        HAS_ATTACHMENT(1);

        private final int code;
    }

    /**
     * 明细/附件有效标识
     */
    @Getter
    @AllArgsConstructor
    public enum ActiveFlag {
        INVALID(0),
        VALID(1);

        private final int code;
    }
}

