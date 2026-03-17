package org.bsq.tms.fee.common.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 文件类型枚举
 *
 * @author system
 * @since 2025-10-20
 */
@Getter
@AllArgsConstructor
public enum FileTypeEnum {

    /**
     * Excel OLE2格式 (.xls)
     */
    EXCEL_XLS("EXCEL_XLS", "Excel OLE2格式(.xls)"),

    /**
     * Excel OOXML格式 (.xlsx/.xlsm)
     */
    EXCEL_XLSX("EXCEL_XLSX", "Excel OOXML格式(.xlsx/.xlsm)"),

    /**
     * CSV文件格式
     */
    CSV("CSV", "CSV文件");

    /**
     * 编码
     */
    private final String code;

    /**
     * 描述
     */
    private final String description;

    /**
     * 根据编码获取枚举
     *
     * @param code 编码
     * @return 枚举对象
     * @throws IllegalArgumentException 当编码无效时抛出
     */
    public static FileTypeEnum fromCode(String code) {
        if (code == null) {
            throw new IllegalArgumentException("文件类型编码不能为空");
        }
        for (FileTypeEnum value : values()) {
            if (code.equals(value.getCode())) {
                return value;
            }
        }
        throw new IllegalArgumentException("未知的文件类型: " + code);
    }

    /**
     * 判断编码是否有效
     *
     * @param code 编码
     * @return true-有效，false-无效
     */
    public static boolean isValid(String code) {
        if (code == null) {
            return false;
        }
        for (FileTypeEnum value : values()) {
            if (code.equals(value.getCode())) {
                return true;
            }
        }
        return false;
    }
}

