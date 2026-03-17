package org.bsq.tms.fee.modules.storage.processor;

import lombok.Builder;
import lombok.Data;

/**
 * Sheet解析上下文
 * <p>
 * 包含解析一个Sheet所需的所有配置
 * </p>
 * <p>
 * 注意：用户配置项（StorageBillImportUserConfigItemSaveRequest）不存储在此处，
 * 而是通过 ConfigLoader.getUserConfigItems(sheetName) 获取
 * </p>
 *
 * @author linyinghao
 * @since 2025-10-12
 */
@Data
@Builder
public class SheetParseContext {

    /**
     * Sheet名称描述
     */
    private String sheetName;


    /**
     * 表头行索引
     */
    private Integer headerRowIndex;

    /**
     * 数据起始行索引
     */
    private Integer dataStartRowIndex;

    /**
     * 最大解析行数
     */
    private Integer maxRows;

    /**
     * 跳过空行
     */
    private Boolean skipEmptyRows;

    /**
     * 表头变化告警
     */
    private Boolean headerChangeAlert;
}

