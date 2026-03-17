package org.bsq.tms.fee.common.enums;

/**
 * 单位类型枚举
 */
public enum UnitTypeEnum {
    
    /**
     * 简单映射（如：/柜 → containerCount）
     */
    SIMPLE,
    
    /**
     * 固定值（如：/单 → 1）
     */
    FIXED,
    
    /**
     * 动态替换（如：/张 → sheetCount，计费时动态确定）
     */
    DYNAMIC,
    
    /**
     * 体积类（如：/m³·天 → pcsCount * volume * inventoryAgeDay）
     */
    VOLUME,

    /**
     * 体积类（如：/m³·天 → pcsCount * volume * inventoryAgeDay）
     */
    BOX_VOLUME,
    
    /**
     * 托数类（如：/托·天 → palletCount * inventoryAgeDay）
     */
    PALLET
}

