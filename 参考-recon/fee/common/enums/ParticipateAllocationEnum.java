package org.bsq.tms.fee.common.enums;

import lombok.Getter;

/**
 * 是否参与分仓分渠道枚举
 *
 * @author system
 * @date 2024
 */
@Getter
public enum ParticipateAllocationEnum {
    
    /**
     * 参与
     */
    YES("是", 1, "参与分仓分渠道"),
    
    /**
     * 不参与
     */
    NO("否", 0, "不参与分仓分渠道");
    
    /**
     * 中文描述
     */
    private final String text;
    
    /**
     * 数据库存储值
     */
    private final Integer value;
    
    /**
     * 描述
     */
    private final String description;
    
    ParticipateAllocationEnum(String text, Integer value, String description) {
        this.text = text;
        this.value = value;
        this.description = description;
    }
    
    /**
     * 根据文本获取枚举
     *
     * @param text 中文文本（"是"/"否"）
     * @return 枚举值
     */
    public static ParticipateAllocationEnum fromText(String text) {
        for (ParticipateAllocationEnum e : values()) {
            if (e.getText().equals(text)) {
                return e;
            }
        }
        return NO; // 默认返回不参与
    }
    
    /**
     * 根据数据库值获取枚举
     *
     * @param value 数据库存储值（1/0）
     * @return 枚举值
     */
    public static ParticipateAllocationEnum fromValue(Integer value) {
        for (ParticipateAllocationEnum e : values()) {
            if (e.getValue().equals(value)) {
                return e;
            }
        }
        return NO; // 默认返回不参与
    }
    
    /**
     * 判断是否为有效文本
     *
     * @param text 文本
     * @return true=有效, false=无效
     */
    public static boolean isValidText(String text) {
        for (ParticipateAllocationEnum e : values()) {
            if (e.getText().equals(text)) {
                return true;
            }
        }
        return false;
    }
}

