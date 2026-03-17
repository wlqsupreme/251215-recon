package org.bsq.tms.fee.common.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * @Author：qh --- @Date：2025/12/6 14:20
 */
@Getter
@RequiredArgsConstructor
public enum AccrualStatusEnum {

    SUCCESS("SUCCESS", "已计提"), PENDING("PENDING", "待计提"), FAILED("FAILED", "失败");

    private final String code;
    private final String desc;
}
