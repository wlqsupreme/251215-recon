package org.bsq.tms.fee.common.enums;

/**
 * 导入错误类型枚举
 *
 * @author tms
 * @since 2025-12-03
 */
public enum AccrualErrorTypeEnum {
    
    /** 数据不完全 */
    DATA_INCOMPLETE("1", "数据不完全"),
    
    /** 找不到价格 */
    PRICE_NOT_FOUND("2", "找不到价格"),

    /** 等待计提 */
    WAITING_FOR_ACCRUAL("3", "等待计提"),
    
    /** C端尾程计提异常 */
    C_END_TAIL_PROCESSING_EXCEPTION("4", "C端尾程计提异常"),
    
    /** IMS无源单 */
    IMS_NO_SOURCE_ORDER("5", "IMS无源单"),
    PRICE_FAILED("999", "价卡计算失败");
    
    /**
     * 错误码
     */
    private final String code;
    
    /**
     * 错误描述
     */
    private final String desc;
    
    /**
     * 私有构造函数
     *
     * @param code 错误码
     * @param desc 错误描述
     */
    AccrualErrorTypeEnum(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }
    
    /**
     * 获取错误码
     *
     * @return 错误码
     */
    public String getCode() {
        return code;
    }
    
    /**
     * 获取错误描述
     *
     * @return 错误描述
     */
    public String getDesc() {
        return desc;
    }
    
    /**
     * 根据错误码获取枚举值
     *
     * @param code 错误码
     * @return 枚举值
     */
    public static AccrualErrorTypeEnum fromCode(String code) {
        for (AccrualErrorTypeEnum type : values()) {
            if (type.getCode().equals(code)) {
                return type;
            }
        }
        throw new IllegalArgumentException("未知的错误码: " + code);
    }
}
