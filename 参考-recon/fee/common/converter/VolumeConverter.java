package org.bsq.tms.fee.common.converter;

import org.bsq.tms.fee.common.enums.VolumeUnitEnum;

/**
 * 体积单位转换器
 * 标准单位：立方厘米（cm³）
 */
public class VolumeConverter implements UnitConverter {
    
    @Override
    public double convert(double value, String fromUnit) {
        VolumeUnitEnum from = VolumeUnitEnum.fromSymbol(fromUnit);
        if (from == null) {
            throw new IllegalArgumentException("不支持的体积单位: " + fromUnit);
        }
        // 转换为标准单位（立方厘米）
        return value * from.getToCubicCentimeter();
    }
    
    @Override
    public String getStandardUnit() {
        return "cm³";
    }
    
    /**
     * 获取转换系数（转换为立方厘米）
     */
    public double getConversionFactor(String fromUnit) {
        VolumeUnitEnum from = VolumeUnitEnum.fromSymbol(fromUnit);
        if (from == null) {
            throw new IllegalArgumentException("不支持的体积单位: " + fromUnit);
        }
        return from.getToCubicCentimeter();
    }
}

