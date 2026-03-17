package org.bsq.tms.fee.common.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 是否已失效枚举
 * 0-有效 1-失效
 *
 * @author system
 * @since 2025-11-14
 */
@Getter
@AllArgsConstructor
public enum InvalidStatusEnum {

    /**
     * 正常
     */
    VALID(0, "正常"),

    /**
     * 失效
     */
    INVALID(1, "失效");

    private final Integer code;
    private final String description;

    private static final Map<Integer, InvalidStatusEnum> CODE_MAP = Arrays.stream(values())
            .collect(Collectors.toMap(InvalidStatusEnum::getCode, Function.identity()));

    /**
     * 根据code获取枚举实例
     *
     * @param code 编码值
     * @return 对应的枚举实例，如果未找到则返回null
     */
    public static InvalidStatusEnum fromCode(Integer code) {
        if (code == null) {
            return null;
        }
        return CODE_MAP.get(code);
    }
}