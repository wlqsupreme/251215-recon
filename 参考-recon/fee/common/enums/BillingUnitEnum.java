package org.bsq.tms.fee.common.enums;

import lombok.Getter;

/**
 * 计费单位枚举
 */
@Getter
public enum BillingUnitEnum {

    // ========== 基础单位（简单映射） ==========
    CONTAINER("/柜", "containerCount", UnitTypeEnum.SIMPLE),
    BOX("/箱(单)", "boxCount", UnitTypeEnum.SIMPLE),
    BOX_SKU("/箱(SKU)", "boxCountSku", UnitTypeEnum.SIMPLE),
    BY_100_BOX("/100箱", "boxCount", UnitTypeEnum.SIMPLE),
    PALLET("/托", "palletCount", UnitTypeEnum.SIMPLE),
    PCS("/PCS(单)", "pcsCount", UnitTypeEnum.SIMPLE),
    PCS_SKU("/PCS(SKU)", "pcsCountSku", UnitTypeEnum.SIMPLE),
    KG_SKU("/KG(SKU)", "weightSku", UnitTypeEnum.SIMPLE),
    KG("/KG(单)", "weight", UnitTypeEnum.SIMPLE),
    LB_SKU("/LB(SKU)", "weightSku", UnitTypeEnum.SIMPLE),
    LB("/LB(单)", "weight", UnitTypeEnum.SIMPLE),
    SKU("/SKU种类", "skuKinds", UnitTypeEnum.SIMPLE),
    SKU_LOWER("/sku种类", "skuKinds", UnitTypeEnum.SIMPLE),

    // ========== 固定值单位 ==========
    ORDER("/单", "1", UnitTypeEnum.FIXED),

    // ========== 特殊单位（动态替换） ==========
    SHEET("/张", "sheetCount", UnitTypeEnum.DYNAMIC),

    // ========== 库龄单位 - 体积类（按天计费） ==========
    CUBIC_METER_DAY_CN("/立方米·天", "pcsCount,volume,inventoryAgeDay", UnitTypeEnum.VOLUME),
    CUBIC_METER_CN("/立方米", "volume", UnitTypeEnum.BOX_VOLUME),
    CUBIC_METER_DAY_EN("/m³·天", "pcsCount,volume,inventoryAgeDay", UnitTypeEnum.VOLUME),
    CUBIC_METER_EN("/m³", "volume", UnitTypeEnum.BOX_VOLUME),
    CUBIC_FOOT_DAY_CN("/立方英尺·天", "pcsCount,volume,inventoryAgeDay", UnitTypeEnum.VOLUME),
    CUBIC_FOOT_CN("/立方英尺", "volume", UnitTypeEnum.BOX_VOLUME),
    CUBIC_FOOT_DAY_EN("/inch³·天", "pcsCount,volume,inventoryAgeDay", UnitTypeEnum.VOLUME),
    CUBIC_FOOT_EN("/inch³", "volume", UnitTypeEnum.BOX_VOLUME),
    CUBIC_DECIMETER_DAY_CN("/立方分米·天", "pcsCount,volume,inventoryAgeDay", UnitTypeEnum.VOLUME),
    CUBIC_DECIMETER_CN("/立方分米", "volume", UnitTypeEnum.BOX_VOLUME),
    CUBIC_DECIMETER_DAY_EN("/dm³·天", "pcsCount,volume,inventoryAgeDay", UnitTypeEnum.VOLUME),
    CUBIC_DECIMETER_EN("/dm³", "volume", UnitTypeEnum.BOX_VOLUME),
    CUBIC_CENTIMETER_DAY_CN("/立方厘米·天", "pcsCount,volume,inventoryAgeDay", UnitTypeEnum.VOLUME),
    CUBIC_CENTIMETER_CN("/立方厘米", "volume", UnitTypeEnum.BOX_VOLUME),
    CUBIC_CENTIMETER_DAY_EN("/cm³·天", "pcsCount,volume,inventoryAgeDay", UnitTypeEnum.VOLUME),
    CUBIC_CENTIMETER_EN("/cm³", "volume", UnitTypeEnum.BOX_VOLUME),

    // ========== 库龄单位 - 体积类（按月计费） ==========
    CUBIC_METER_MONTH_CN("/立方米·月", "pcsCount,volume,inventoryAgeMonth", UnitTypeEnum.VOLUME),
    CUBIC_METER_MONTH_EN("/m³·月", "pcsCount,volume,inventoryAgeMonth", UnitTypeEnum.VOLUME),
    CUBIC_FOOT_MONTH_CN("/立方英尺·月", "pcsCount,volume,inventoryAgeMonth", UnitTypeEnum.VOLUME),
    CUBIC_FOOT_MONTH_EN("/inch³·月", "pcsCount,volume,inventoryAgeMonth", UnitTypeEnum.VOLUME),
    CUBIC_DECIMETER_MONTH_CN("/立方分米·月", "pcsCount,volume,inventoryAgeMonth", UnitTypeEnum.VOLUME),
    CUBIC_DECIMETER_MONTH_EN("/dm³·月", "pcsCount,volume,inventoryAgeMonth", UnitTypeEnum.VOLUME),
    CUBIC_CENTIMETER_MONTH_CN("/立方厘米·月", "pcsCount,volume,inventoryAgeMonth", UnitTypeEnum.VOLUME),
    CUBIC_CENTIMETER_MONTH_EN("/cm³·月", "pcsCount,volume,inventoryAgeMonth", UnitTypeEnum.VOLUME),

    // ========== 库龄单位 - 托数类 ==========
    PALLET_DAY("/托·天", "palletCount,inventoryAgeDay", UnitTypeEnum.PALLET),
    PALLET_MONTH("/托·月", "palletCount,inventoryAgeMonth", UnitTypeEnum.PALLET);

    // ========== 常量定义，用于消除字符串字面量重复 ==========
    public static final String PARAM_PCS_COUNT = "pcsCount";
    public static final String PARAM_WEIGHT = "weight";
    public static final String PARAM_PALLET_COUNT = "palletCount";
    public static final String PARAM_CONTAINER_COUNT = "containerCount";
    public static final String PARAM_BOX_COUNT = "boxCount";
    public static final String PARAM_SKU_KINDS = "skuKinds";
    public static final String PARAM_SHEET_COUNT = "sheetCount";
    public static final String PARAM_VOLUME_AGE_DAY = "pcsCount,volume,inventoryAgeDay";
    public static final String PARAM_VOLUME_AGE_MONTH = "pcsCount,volume,inventoryAgeMonth";
    public static final String PARAM_PALLET_AGE_DAY = "palletCount,inventoryAgeDay";
    public static final String PARAM_PALLET_AGE_MONTH = "palletCount,inventoryAgeMonth";

    /**
     * 单位字符串
     */
    private final String unit;

    /**
     * 参数名称（可能是多个参数，用逗号分隔）
     */
    private final String params;

    /**
     * 单位类型
     */
    private final UnitTypeEnum type;

    BillingUnitEnum(String unit, String params, UnitTypeEnum type) {
        this.unit = unit;
        this.params = params;
        this.type = type;
    }

    /**
     * 根据单位字符串获取枚举
     */
    public static BillingUnitEnum fromUnit(String unit) {
        for (BillingUnitEnum billingUnit : values()) {
            if (billingUnit.getUnit().equalsIgnoreCase(unit)) {
                return billingUnit;
            }
        }
        return null;
    }

    /**
     * 获取参数名（用于普通表达式）
     */
    public String getParameterName() {
        if (type == UnitTypeEnum.VOLUME || type == UnitTypeEnum.PALLET) {
            // 对于库龄类型，返回第一个参数
            return params.split(",")[0];
        }
        return params;
    }

    /**
     * 检查是否为体积类单位
     */
    public boolean isVolumeType() {
        return type == UnitTypeEnum.VOLUME;
    }

    /**
     * 检查是否为体积类单位
     */
    public boolean isBoxVolumeType() {
        return type == UnitTypeEnum.BOX_VOLUME;
    }

    /**
     * 检查是否为托数类单位
     */
    public boolean isPalletType() {
        return type == UnitTypeEnum.PALLET;
    }

    /**
     * 检查是否为库龄类单位
     */
    public boolean isStorageAgeType() {
        return type == UnitTypeEnum.VOLUME || type == UnitTypeEnum.PALLET;
    }
}