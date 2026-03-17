package org.bsq.tms.fee.common.enums;

import lombok.Getter;

/**
 * 对账单号计提侧字段类型枚举
 * 对应计提明细表中的字段名
 */
@Getter
public enum ReconBillNoAccrualField {
    /**
     * 海外仓单号
     */
    OVERSEAS_ORDER_NO("overseas_order_no", "海外仓单号"),
    
    /**
     * 平台订单号
     */
    PLATFORM_ORDER_NO("platform_order_no", "平台订单号"),
    
    /**
     * 业务编码
     */
    BUSINESS_CODE("business_code", "业务编码"),
    
    /**
     * 跟踪号
     */
    TRACKING_NO("tracking_no", "跟踪号"),
    
    /**
     * ISA
     */
    ISA("isa", "ISA");
    
    /**
     * 字段代码（数据库存储值）
     */
    private final String code;
    
    /**
     * 显示名称
     */
    private final String displayName;
    
    ReconBillNoAccrualField(String code, String displayName) {
        this.code = code;
        this.displayName = displayName;
    }
    
    /**
     * 根据代码获取枚举
     *
     * @param code 字段代码
     * @return 枚举值，未找到返回null
     */
    public static ReconBillNoAccrualField fromCode(String code) {
        if (code == null) {
            return null;
        }
        for (ReconBillNoAccrualField field : values()) {
            if (field.getCode().equals(code)) {
                return field;
            }
        }
        return null;
    }
}
