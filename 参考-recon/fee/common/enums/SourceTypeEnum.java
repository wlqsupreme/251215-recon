package org.bsq.tms.fee.common.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Arrays;

/**
 * @Author：qh --- @Date：2025/12/1  14:03
 */
@Getter
@RequiredArgsConstructor
public enum SourceTypeEnum {


    IMS("IMS", "IMS"),
    RENT("RENT", "仓租"),
    MANUAL("MANUAL", "补录");


    private final String code;

    private final String description;

    public static SourceTypeEnum getByCode(String code) {
        return Arrays.stream(values()).filter(item -> item.code.equals(code)).findFirst().orElse(null);
    }

}
