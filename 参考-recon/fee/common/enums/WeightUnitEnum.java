package org.bsq.tms.fee.common.enums;

import lombok.Getter;

/**
 * 重量单位枚举
 */
@Getter
public enum WeightUnitEnum {
    
    KG("kg", "千克", 1.0),
    KG_CN("千克", "千克", 1.0),
    LB("lb", "磅", 0.4536),
    LB_CN("磅", "磅", 0.4536);
    
    /**
     * 单位代码
     */
    private final String code;
    
    /**
     * 单位中文名称
     */
    private final String nameCn;
    
    /**
     * 转换为kg的比率
     */
    private final double toKgRate;
    
    WeightUnitEnum(String code, String nameCn, double toKgRate) {
        this.code = code;
        this.nameCn = nameCn;
        this.toKgRate = toKgRate;
    }
    
    /**
     * 根据单位字符串获取枚举
     */
    public static WeightUnitEnum fromString(String unit) {
        for (WeightUnitEnum weightUnit : values()) {
            if (weightUnit.getCode().equalsIgnoreCase(unit)) {
                return weightUnit;
            }
        }
        return null;
    }
    
    /**
     * 检查是否为合法的重量单位
     */
    public static boolean isValid(String unit) {
        return fromString(unit) != null;
    }
}

