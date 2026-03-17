package org.bsq.tms.fee.common.enums;

import lombok.Getter;

/**
 * 费项分类枚举
 *
 * @author system
 * @date 2024
 */
@Getter
public enum FeeCategoryEnum {
    
    /**
     * 入库费
     */
    INBOUND("inbound_fee", "入库费"),
    
    /**
     * 仓租费
     */
    STORAGE("storage_fee", "仓租费"),

    /**
     * 出库费
     */
    OUTBOUND("outbound_fee", "出库费"),

    /**
     * 增值服务费
     */
    VAS_FEE("vas_fee", "增值服务费");
    
    /**
     * 代码（数据库存储值）
     */
    private final String code;
    
    /**
     * 中文名称
     */
    private final String name;
    
    FeeCategoryEnum(String code, String name) {
        this.code = code;
        this.name = name;
    }
    
    /**
     * 根据代码获取枚举
     *
     * @param code 费项分类代码
     * @return 枚举值，未找到返回null
     */
    public static FeeCategoryEnum fromCode(String code) {
        for (FeeCategoryEnum e : values()) {
            if (e.getCode().equals(code)) {
                return e;
            }
        }
        return null;
    }
    
    /**
     * 根据中文名称获取枚举
     *
     * @param name 中文名称
     * @return 枚举值，未找到返回null
     */
    public static FeeCategoryEnum fromName(String name) {
        for (FeeCategoryEnum e : values()) {
            if (e.getName().equals(name)) {
                return e;
            }
        }
        return null;
    }
    
    /**
     * 判断是否为有效代码
     *
     * @param code 代码
     * @return true=有效, false=无效
     */
    public static boolean isValidCode(String code) {
        return fromCode(code) != null;
    }
    
    /**
     * 判断是否为有效中文名称
     *
     * @param name 中文名称
     * @return true=有效, false=无效
     */
    public static boolean isValidName(String name) {
        return fromName(name) != null;
    }
}

