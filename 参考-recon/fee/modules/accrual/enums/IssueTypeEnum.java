package org.bsq.tms.fee.modules.accrual.enums;

import lombok.Getter;

/**
 * 质量异常类型枚举
 */
@Getter
public enum IssueTypeEnum {
    
    /**
     * 数据不完整
     */
    DATA_INCOMPLETE("DATA_INCOMPLETE", "数据不完整", "托盘数、运输方式、长宽高、渠道库存等价卡必填参数缺失"),
    
    /**
     * 价格缺失
     */
    PRICE_MISSING("PRICE_MISSING", "价格缺失", "价卡/尾程接口未返回单价或报错"),
    
    /**
     * 尾程异常
     */
    TAIL_EXCEPTION("TAIL_EXCEPTION", "尾程异常", "IMS与易仓尾程结果不一致"),
    
    /**
     * ITEM缺失
     */
    ITEM_MISSING("ITEM_MISSING", "ITEM缺失", "仓租明细无法匹配ITEM"),
    
    /**
     * 补录失败
     */
    MANUAL_FAILURE("MANUAL_FAILURE", "补录失败", "补录执行失败或返回错误码"),
    
    /**
     * 重复范围
     */
    DUPLICATE_SCOPE("DUPLICATE_SCOPE", "重复范围", "同范围任务被重复触发"),
    
    /**
     * 重试失败
     */
    RETRY_FAILED("RETRY_FAILED", "重试失败", "重跑后异常仍未清除");

    private final String code;
    private final String name;
    private final String description;

    IssueTypeEnum(String code, String name, String description) {
        this.code = code;
        this.name = name;
        this.description = description;
    }

    public static IssueTypeEnum fromCode(String code) {
        for (IssueTypeEnum type : values()) {
            if (type.getCode().equals(code)) {
                return type;
            }
        }
        throw new IllegalArgumentException("未知的异常类型: " + code);
    }
}

