package org.bsq.tms.fee.common.enums;

import lombok.Getter;

/**
 * 对账单号类型枚举
 * 对应账单表中的字段名
 */
@Getter
public enum ReconBillNoType {
    /**
     * 海外仓单号
     */
    OVERSEAS_WAREHOUSE_ORDER_ID("overseas_warehouse_order_id", "海外仓单号"),
    
    /**
     * 参考单号
     */
    REFERENCE_ORDER_ID("reference_order_id", "参考单号"),
    
    /**
     * 出库单号
     */
    OUTBOUND_ORDER_ID("outbound_order_id", "出库单号"),
    
    /**
     * 平台订单号
     */
    PLATFORM_ORDER_ID("platform_order_id", "平台订单号"),
    
    /**
     * ISA产品状态
     */
    ISA_PRODUCT_STATUS("isa_product_status", "ISA产品状态"),
    
    /**
     * 跟踪号
     */
    TRACKING_NUMBER("tracking_number", "跟踪号"),
    
    /**
     * 规则缺失（错误类型）
     */
    RULE_MISSING("rule_missing", "规则缺失"),
    
    /**
     * 对账单号匹配缺失（错误类型）
     */
    BILL_NO_MATCH_MISSING("bill_no_match_missing", "对账单号匹配缺失"),
    
    /**
     * 仓租匹配无需对账单号（特殊场景）
     */
    WAREHOUSE_RENT_NO_NEED("warehouse_rent_no_need", "仓租匹配无需对账单号");
    
    /**
     * 字段代码（数据库存储值）
     */
    private final String code;
    
    /**
     * 显示名称
     */
    private final String displayName;
    
    ReconBillNoType(String code, String displayName) {
        this.code = code;
        this.displayName = displayName;
    }
    
    /**
     * 根据代码获取枚举
     *
     * @param code 字段代码
     * @return 枚举值，未找到返回null
     */
    public static ReconBillNoType fromCode(String code) {
        if (code == null) {
            return null;
        }
        for (ReconBillNoType type : values()) {
            if (type.getCode().equals(code)) {
                return type;
            }
        }
        return null;
    }
    
    /**
     * 判断是否为有效的字段类型（非错误类型）
     *
     * @return true=有效字段类型, false=错误类型
     */
    public boolean isValidFieldType() {
        return this != RULE_MISSING 
                && this != BILL_NO_MATCH_MISSING 
                && this != WAREHOUSE_RENT_NO_NEED;
    }
}
