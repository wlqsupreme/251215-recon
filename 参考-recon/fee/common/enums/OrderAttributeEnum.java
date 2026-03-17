package org.bsq.tms.fee.common.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 订单属性枚举
 */
@Getter
@AllArgsConstructor
public enum OrderAttributeEnum {
    /**
     * To C订单
     */
    TO_C("to_c", "To C"),

    /**
     * To B订单
     */
    TO_B("to_b", "To B"),

    /**
     * 销毁订单
     */
    DISPOSAL("disposal", "销毁");

    /**
     * 编码
     */
    private final String code;

    /**
     * 描述
     */
    private final String description;

    /**
     * 根据编码获取枚举值
     *
     * @param code 编码
     * @return 对应的枚举值，未找到返回null
     */
    public static OrderAttributeEnum fromCode(String code) {
        for (OrderAttributeEnum enumValue : values()) {
            if (enumValue.code.equals(code)) {
                return enumValue;
            }
        }
        return null;
    }
}