package org.bsq.tms.fee.modules.accrual.domain.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 费用三级分类DTO
 *
 * @author tms
 * @since 2025-12-01
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FeeCategoryLevelDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 一级分类
     */
    private String level1;

    /**
     * 二级分类
     */
    private String level2;

    /**
     * 三级分类
     */
    private String level3;

    /**
     * BSQ费用编码
     */
    private String bsqFeeCode;

    /**
     * 分类路径
     */
    private String categoryPath;
}

