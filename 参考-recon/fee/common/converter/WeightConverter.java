package org.bsq.tms.fee.common.converter;

import org.bsq.tms.fee.common.enums.WeightUnitEnum;

/**
 * 重量单位换算器
 * 标准单位：kg（千克）
 */
public class WeightConverter implements UnitConverter {
    
    @Override
    public double convert(double value, String fromUnit) {
        WeightUnitEnum weightUnit = WeightUnitEnum.fromString(fromUnit);
        if (weightUnit == null) {
            throw new IllegalArgumentException("不支持的重量单位: " + fromUnit);
        }
        
        // 转换为kg
        return value * weightUnit.getToKgRate();
    }
    
    @Override
    public String getStandardUnit() {
        return "kg";
    }
}

