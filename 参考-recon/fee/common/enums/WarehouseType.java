package org.bsq.tms.fee.common.enums;

/**
 * 海外仓类型枚举
 * 
 * 
 * 
 */
public enum WarehouseType {
    
    HENGJIAN("恒健", "hengjian"),
    XIYOU("西邮", "xiyou"),
    XINOUDA("新欧达", "xinouda"),
    PINCHENG("品晟", "pincheng");
    
    private final String displayName;
    private final String code;
    
    WarehouseType(String displayName, String code) {
        this.displayName = displayName;
        this.code = code;
    }
    
    public String getDisplayName() {
        return displayName;
    }
    
    public String getCode() {
        return code;
    }
    
    public static WarehouseType fromCode(String code) {
        for (WarehouseType type : values()) {
            if (type.getCode().equals(code)) {
                return type;
            }
        }
        throw new IllegalArgumentException("Unknown warehouse code: " + code);
    }
} 