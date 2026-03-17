package org.bsq.tms.fee.common.converter;

/**
 * 单位换算器接口
 */
public interface UnitConverter {
    
    /**
     * 将指定单位的值转换为标准单位
     * 
     * @param value 原始值
     * @param fromUnit 原始单位
     * @return 标准单位的值
     */
    double convert(double value, String fromUnit);
    
    /**
     * 获取标准单位名称
     */
    String getStandardUnit();
}

