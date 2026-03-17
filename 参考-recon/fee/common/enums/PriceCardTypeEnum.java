package org.bsq.tms.fee.common.enums;

import lombok.Getter;

/**
 * 价卡类型枚举
 *
 * @author system
 * @date 2024
 */
@Getter
public enum PriceCardTypeEnum {
    
    /**
     * 仓库价卡
     */
    WAREHOUSE("warehouse", "仓库价卡"),
    
    /**
     * ToB价卡
     */
    TOB("tob", "ToB价卡");
    
    /**
     * 代码（数据库存储值）
     */
    private final String code;
    
    /**
     * 中文名称
     */
    private final String name;
    
    PriceCardTypeEnum(String code, String name) {
        this.code = code;
        this.name = name;
    }
    
    /**
     * 根据代码获取枚举
     *
     * @param code 价卡类型代码
     * @return 枚举值，未找到返回null
     */
    public static PriceCardTypeEnum fromCode(String code) {
        for (PriceCardTypeEnum e : values()) {
            if (e.getCode().equals(code)) {
                return e;
            }
        }
        return null;
    }
    
    /**
     * 判断是否为有效代码
     *
     * @param code 代码
     * @return true=有效, false=无效
     */
    public static boolean isValidCode(String code) {
        return fromCode(code) != null;
    }
}
