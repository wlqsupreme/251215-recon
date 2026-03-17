package org.bsq.tms.fee.common.enums;

import java.util.Arrays;
import java.util.Objects;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * @Author：qh --- @Date：2025/11/11 10:39
 */
@Getter
@AllArgsConstructor
@NoArgsConstructor
public enum StatusEnum {

    ENABLED(1, "启用"), DISABLED(0, "禁用");

    private Integer code;
    private String value;

    public static String getValueByCode(Integer code) {
        return Objects
            .requireNonNull(
                Arrays.stream(values()).filter(item -> item.getCode().equals(code)).findFirst().orElse(null))
            .getValue();
    }
}
