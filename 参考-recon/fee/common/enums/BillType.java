package org.bsq.tms.fee.common.enums;

/**
 * 账单类型枚举
 * 
 * 
 * 
 */
public enum BillType {
    
    OPERATION_FEE("作业费", "operation"),
    STORAGE_FEE("仓储费", "storage"),
    BILL_DETAIL("账单明细", "bill_detail");
    
    private final String displayName;
    private final String code;
    
    BillType(String displayName, String code) {
        this.displayName = displayName;
        this.code = code;
    }
    
    public String getDisplayName() {
        return displayName;
    }
    
    public String getCode() {
        return code;
    }
    
    public static BillType fromCode(String code) {
        for (BillType type : values()) {
            if (type.getCode().equals(code)) {
                return type;
            }
        }
        throw new IllegalArgumentException("Unknown bill type code: " + code);
    }
} 