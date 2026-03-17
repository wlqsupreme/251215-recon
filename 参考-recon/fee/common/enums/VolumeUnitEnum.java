package org.bsq.tms.fee.common.enums;

import lombok.Getter;

/**
 * 体积单位枚举
 * 标准单位：立方厘米（cm³）
 */
@Getter
public enum VolumeUnitEnum {
    
    // 立方厘米（标准单位）
    CUBIC_CENTIMETER("cm³", 1.0),
    CUBIC_CENTIMETER_CN("立方厘米", 1.0),
    
    // 立方分米
    CUBIC_DECIMETER("dm³", 1000.0),
    CUBIC_DECIMETER_CN("立方分米", 1000.0),
    
    // 立方米
    CUBIC_METER("m³", 1000000.0),
    CUBIC_METER_CN("立方米", 1000000.0),
    
    // 立方英寸
    CUBIC_INCH("inchi³", 16.3871),
    CUBIC_INCH_CN("立方英寸", 16.3871),
    
    // 立方英尺 (1立方英尺 = 1728立方英寸)
    CUBIC_FOOT("ft³", 28316.8466),
    CUBIC_FOOT_CN("立方英尺", 28316.8466);
    
    /**
     * 单位符号
     */
    private final String symbol;
    
    /**
     * 转换系数（转换到立方厘米）
     */
    private final double toCubicCentimeter;
    
    VolumeUnitEnum(String symbol, double toCubicCentimeter) {
        this.symbol = symbol;
        this.toCubicCentimeter = toCubicCentimeter;
    }
    
    /**
     * 根据单位符号获取枚举
     */
    public static VolumeUnitEnum fromSymbol(String symbol) {
        if (symbol == null) {
            return null;
        }
        for (VolumeUnitEnum unit : values()) {
            if (unit.getSymbol().equalsIgnoreCase(symbol)) {
                return unit;
            }
        }
        return null;
    }
    
    /**
     * 判断是否为中文单位
     */
    public boolean isChinese() {
        return symbol.contains("立方");
    }
    
    /**
     * 判断是否为英文单位
     */
    public boolean isEnglish() {
        return !isChinese();
    }
}

