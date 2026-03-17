package org.bsq.tms.fee.common.enums;

import lombok.Getter;

/**
 * 长度单位枚举
 */
@Getter
public enum LengthUnitEnum {
    
    CM("cm", "厘米", 1.0),
    CM_CN("厘米", "厘米", 1.0),
    M("m", "米", 100.0),
    M_CN("米", "米", 100.0),
    INCH("inch", "英寸", 2.54),
    INCH_CN("英寸", "英寸", 2.54);
    
    /**
     * 单位代码
     */
    private final String code;
    
    /**
     * 单位中文名称
     */
    private final String nameCn;
    
    /**
     * 转换为cm的比率
     */
    private final double toCmRate;
    
    LengthUnitEnum(String code, String nameCn, double toCmRate) {
        this.code = code;
        this.nameCn = nameCn;
        this.toCmRate = toCmRate;
    }
    
    /**
     * 根据单位字符串获取枚举
     */
    public static LengthUnitEnum fromString(String unit) {
        for (LengthUnitEnum lengthUnit : values()) {
            if (lengthUnit.getCode().equalsIgnoreCase(unit)) {
                return lengthUnit;
            }
        }
        return null;
    }
    
    /**
     * 检查是否为合法的长度单位
     */
    public static boolean isValid(String unit) {
        return fromString(unit) != null;
    }
}

