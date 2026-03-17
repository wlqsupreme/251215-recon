package org.bsq.tms.fee.modules.accrual.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 费用类型枚举
 * 根据计提流程图定义的费用大类
 */
@Getter
@AllArgsConstructor
public enum FeeTypeEnum {

    /**
     * 出库费
     */
    OUTBOUND("OUTBOUND", "出库费"),
    
    /**
     * 入库费
     */
    INBOUND("INBOUND", "入库费"),
    
    /**
     * 仓租费
     */
    STORAGE_RENT("STORAGE_RENT", "仓租费"),
    
    /**
     * 增值服务费
     */
    VALUE_ADDED_SERVICE("VALUE_ADDED_SERVICE", "增值服务费"),
    
    /**
     * 其他费用
     */
    OTHER("OTHER", "其他费用");

    private final String code;
    private final String name;

    /**
     * 根据代码获取枚举
     *
     * @param code 代码
     * @return 枚举值
     */
    public static FeeTypeEnum fromCode(String code) {
        for (FeeTypeEnum type : values()) {
            if (type.getCode().equals(code)) {
                return type;
            }
        }
        return OTHER;
    }
}
