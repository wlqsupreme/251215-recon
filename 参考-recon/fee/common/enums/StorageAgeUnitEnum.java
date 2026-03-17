package org.bsq.tms.fee.common.enums;

import lombok.Getter;

/**
 * 库龄时间单位枚举
 *
 * @author system
 * @date 2024
 */
@Getter
public enum StorageAgeUnitEnum {
    
    /**
     * 按天计费
     */
    DAY("inventoryAgeDay", "库龄（天）", "天", 1),
    
    /**
     * 按月计费
     */
    MONTH("inventoryAgeMonth", "库龄（月）", "月", 2);
    
    /**
     * 参数代码（用于表达式）
     */
    private final String paramCode;
    
    /**
     * 中文描述
     */
    private final String description;
    
    /**
     * 单位文本
     */
    private final String unitText;

    /**
     * kuaijiage类型（1=按天，2=按月）
     */
    private final Integer inventoryAgeType;
    
    StorageAgeUnitEnum(String paramCode, String description, String unitText, Integer inventoryAgeType) {
        this.paramCode = paramCode;
        this.description = description;
        this.unitText = unitText;
        this.inventoryAgeType = inventoryAgeType;
    }
    
    /**
     * 根据参数代码获取枚举
     *
     * @param paramCode 参数代码
     * @return 枚举值，未找到返回null
     */
    public static StorageAgeUnitEnum fromParamCode(String paramCode) {
        for (StorageAgeUnitEnum e : values()) {
            if (e.getParamCode().equals(paramCode)) {
                return e;
            }
        }
        return null;
    }
    
    /**
     * 根据单位字符串判断是按天还是按月
     *
     * @param unitString 单位字符串（如："/m³·天"、"/立方米·月"）
     * @return 枚举值
     */
    public static StorageAgeUnitEnum fromUnitString(String unitString) {
        if (unitString == null) {
            return DAY; // 默认按天
        }
        
        if (unitString.contains("月")) {
            return MONTH;
        } else if (unitString.contains("天")) {
            return DAY;
        }
        
        return DAY; // 默认按天
    }
    
    /**
     * 检查是否为库龄参数代码
     *
     * @param paramCode 参数代码
     * @return true=是库龄参数, false=不是
     */
    public static boolean isStorageAgeParam(String paramCode) {
        return DAY.getParamCode().equals(paramCode) || MONTH.getParamCode().equals(paramCode);
    }
}

