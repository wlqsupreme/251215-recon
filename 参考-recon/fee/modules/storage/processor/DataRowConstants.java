package org.bsq.tms.fee.modules.storage.processor;

/**
 * 数据行常量定义
 * <p>
 * 用于标识数据行中的元数据字段，避免硬编码字符串
 */
public final class DataRowConstants {

    private DataRowConstants() {
        // 工具类，禁止实例化
    }

    /**
     * Sheet名称字段Key
     * <p>
     * 用于标识数据行来自哪个Sheet
     * Value类型: String
     */
    public static final String SHEET_NAME_KEY = "__sheet_name__";

    /**
     * 行号字段Key
     * <p>
     * 用于标识数据行在Excel中的原始行号
     * Value类型: Integer
     */
    public static final String ROW_NUMBER_KEY = "__row_number__";

    /**
     * 字段与Excel表头映射的Key
     * <p>
     * Value类型: Map<String, String> (dbField -> Excel表头)
     */
    public static final String FIELD_HEADER_MAP_KEY = "__field_header_map__";
}

