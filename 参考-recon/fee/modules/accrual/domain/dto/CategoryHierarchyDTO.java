package org.bsq.tms.fee.modules.accrual.domain.dto;

import lombok.Data;

import java.io.Serializable;

/**
 * 分类层级信息DTO（最多3级）
 *
 * @author tms
 * @since 2025-11-18
 */
@Data
public class CategoryHierarchyDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 一级编码
     */
    private String level1Code;

    /**
     * 一级名称
     */
    private String level1Name;

    /**
     * 二级编码
     */
    private String level2Code;

    /**
     * 二级名称
     */
    private String level2Name;

    /**
     * 三级编码（最小维度）
     */
    private String level3Code;

    /**
     * 三级名称（最小维度）
     */
    private String level3Name;
}

