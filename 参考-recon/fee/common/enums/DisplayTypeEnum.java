package org.bsq.tms.fee.common.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 展示类型枚举
 * 对应 price_card_condition_dict 表中的 display_type 字段
 * 0-展示 1-不展示
 *
 * @author system
 * @since 2025-11-03
 */
@Getter
@AllArgsConstructor
public enum DisplayTypeEnum {

    /**
     * 展示
     */
    DISPLAY(0, "展示"),

    /**
     * 不展示
     */
    NOT_DISPLAY(1, "不展示");

    private final Integer code;
    private final String description;

    private static final Map<Integer, DisplayTypeEnum> CODE_MAP = Arrays.stream(values())
            .collect(Collectors.toMap(DisplayTypeEnum::getCode, Function.identity()));

    /**
     * 根据code获取枚举实例
     *
     * @param code 编码值
     * @return 对应的枚举实例，如果未找到则返回null
     */
    public static DisplayTypeEnum fromCode(Integer code) {
        if (code == null) {
            return null;
        }
        return CODE_MAP.get(code);
    }
}