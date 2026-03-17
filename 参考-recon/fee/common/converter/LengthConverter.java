package org.bsq.tms.fee.common.converter;

import org.bsq.tms.fee.common.enums.LengthUnitEnum;

/**
 * 长度单位换算器
 * 标准单位：cm（厘米）
 */
public class LengthConverter implements UnitConverter {
    
    @Override
    public double convert(double value, String fromUnit) {
        LengthUnitEnum lengthUnit = LengthUnitEnum.fromString(fromUnit);
        if (lengthUnit == null) {
            throw new IllegalArgumentException("不支持的长度单位: " + fromUnit);
        }
        
        // 转换为cm
        return value * lengthUnit.getToCmRate();
    }
    
    @Override
    public String getStandardUnit() {
        return "cm";
    }
}

