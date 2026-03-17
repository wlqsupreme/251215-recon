package org.bsq.tms.fee.modules.reconciliation.processor;

import cn.hutool.core.util.StrUtil;
import org.apache.commons.lang3.StringUtils;
import org.bsq.tms.fee.modules.accrual.domain.entity.FeeAccrualDetail;
import org.bsq.tms.fee.modules.storage.domain.entity.StorageBillWide;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.ZoneId;
import java.util.Date;

/**
 * 对账字段映射工具类
 * <p>
 * 提取公共字段映射逻辑，减少重复代码
 */
public class ReconFieldMapper {

    /**
     * 单位类型常量（数据库存储格式）
     */
    public static class UnitType {
        public static final String CM = "cm";
        public static final String INCH = "inch";
        public static final String CM3 = "cm3";
        public static final String INCH3 = "inch3";
        public static final String KG = "kg";
        public static final String LBS = "lbs";
    }

    /**
     * 解析计费日期
     */
    public static Date parseBillingDate(String billingDate) {
        if (StrUtil.isBlank(billingDate)) {
            return null;
        }
        try {
            return java.sql.Date.valueOf(billingDate);
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * 获取账单长度（统一单位cm）
     */
    public static BigDecimal getLengthBill(StorageBillWide bill) {
        if (bill.getLengthCm() != null && bill.getLengthCm().compareTo(BigDecimal.ZERO) > 0) {
            return bill.getLengthCm();
        } else if (bill.getLengthIn() != null && bill.getLengthIn().compareTo(BigDecimal.ZERO) > 0) {
            return bill.getLengthIn().multiply(BigDecimal.valueOf(2.54));
        }
        return null;
    }

    /**
     * 获取账单长度单位
     */
    public static String getLengthUnit(StorageBillWide bill) {
        if (bill.getLengthCm() != null && bill.getLengthCm().compareTo(BigDecimal.ZERO) > 0) {
            return UnitType.CM;
        } else if (bill.getLengthIn() != null && bill.getLengthIn().compareTo(BigDecimal.ZERO) > 0) {
            return UnitType.INCH;
        }
        return null;
    }

    /**
     * 获取账单宽度（统一单位cm）
     */
    public static BigDecimal getWidthBill(StorageBillWide bill) {
        if (bill.getWidthCm() != null && bill.getWidthCm().compareTo(BigDecimal.ZERO) > 0) {
            return bill.getWidthCm();
        } else if (bill.getWidthIn() != null && bill.getWidthIn().compareTo(BigDecimal.ZERO) > 0) {
            return bill.getWidthIn().multiply(BigDecimal.valueOf(2.54));
        }
        return null;
    }

    /**
     * 获取账单宽度单位
     */
    public static String getWidthUnit(StorageBillWide bill) {
        if (bill.getWidthCm() != null && bill.getWidthCm().compareTo(BigDecimal.ZERO) > 0) {
            return UnitType.CM;
        } else if (bill.getWidthIn() != null && bill.getWidthIn().compareTo(BigDecimal.ZERO) > 0) {
            return UnitType.INCH;
        }
        return null;
    }

    /**
     * 获取账单高度（统一单位cm）
     */
    public static BigDecimal getHeightBill(StorageBillWide bill) {
        if (bill.getHeightCm() != null && bill.getHeightCm().compareTo(BigDecimal.ZERO) > 0) {
            return bill.getHeightCm();
        } else if (bill.getHeightIn() != null && bill.getHeightIn().compareTo(BigDecimal.ZERO) > 0) {
            return bill.getHeightIn().multiply(BigDecimal.valueOf(2.54));
        }
        return null;
    }

    /**
     * 获取账单高度单位
     */
    public static String getHeightUnit(StorageBillWide bill) {
        if (bill.getHeightCm() != null && bill.getHeightCm().compareTo(BigDecimal.ZERO) > 0) {
            return UnitType.CM;
        } else if (bill.getHeightIn() != null && bill.getHeightIn().compareTo(BigDecimal.ZERO) > 0) {
            return UnitType.INCH;
        }
        return null;
    }

    /**
     * 获取账单体积
     */
    public static BigDecimal getVolumeBill(StorageBillWide bill) {
        if (bill.getVolumeCm3() != null) {
            return bill.getVolumeCm3();
        } else {
            return bill.getVolumeIn3();
        }
    }

    /**
     * 获取账单体积单位
     */
    public static String getVolumeUnit(StorageBillWide bill) {
        if (bill.getVolumeCm3() != null) {
            return UnitType.CM3;
        } else {
            return UnitType.INCH3;
        }
    }


    /**
     * 获取账单重量
     */
    public static BigDecimal getWeightBill(StorageBillWide bill) {
        if (bill.getWeightKg() != null) {
            return bill.getWeightKg();
        } else {
            return bill.getWeightLbs();
        }
    }

    /**
     * 获取账单重量单位
     */
    public static String getWeightUnit(StorageBillWide bill) {
        if (bill.getWeightKg() != null) {
            return UnitType.KG;
        } else {
            return UnitType.LBS;
        }
    }

    /**
     * 计算差异值：first - second
     */
    public static BigDecimal calcDiff(BigDecimal first, BigDecimal second) {
        if (first != null && second != null) {
            return first.subtract(second);
        } else if (first != null) {
            return first;
        } else if (second != null) {
            return second.negate();
        }
        return null;
    }

    public static Long safeToLong(String val) {
        if (StringUtils.isBlank(val)) {
            return null;
        }
        try {
            return Long.valueOf(val.trim());
        } catch (Exception e) {
        }
        return null;
    }

    /**
     * 安全转换为 BigDecimal
     * 支持 String、BigDecimal、Number 等类型
     * 转换失败返回 null
     */
    public static BigDecimal safeToBigDecimal(Object val) {
        if (val == null) {
            return null;
        }
        // 如果已经是 BigDecimal，直接返回
        if (val instanceof BigDecimal) {
            return (BigDecimal) val;
        }
        // 如果是 Number 类型，转换为 BigDecimal
        if (val instanceof Number) {
            try {
                return BigDecimal.valueOf(((Number) val).doubleValue());
            } catch (Exception e) {
                return null;
            }
        }
        // 如果是 String，尝试解析
        if (val instanceof String) {
            String str = ((String) val).trim();
            if (StringUtils.isBlank(str)) {
                return null;
            }
            try {
                return new BigDecimal(str);
            } catch (Exception e) {
                return null;
            }
        }
        return null;
    }

    /**
     * 计提视角：优先取计提值，否则取账单值
     */
    public static <T> T accrualFirst(T accrualValue, T billValue) {
        return accrualValue != null ? accrualValue : billValue;
    }

    /**
     * 转换体积到 m³
     */
    public static BigDecimal convertVolumeToM3(BigDecimal volume, String unitType) {
        if (volume == null) {
            return BigDecimal.ZERO;
        }
        if (UnitType.CM3.equals(unitType)) {
            return volume.divide(BigDecimal.valueOf(1000000), 6, RoundingMode.HALF_UP);
        } else if (UnitType.INCH3.equals(unitType)) {
            return volume.divide(BigDecimal.valueOf(61023.7), 6, RoundingMode.HALF_UP);
        }
        return volume;
    }
}

