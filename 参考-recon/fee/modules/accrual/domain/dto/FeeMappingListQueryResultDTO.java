package org.bsq.tms.fee.modules.accrual.domain.dto;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 费用映射列表查询结果DTO（用于接收原生SQL查询结果）
 *
 * @author tms
 * @since 2025-11-18
 */
@Data
public class FeeMappingListQueryResultDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 费用映射ID
     */
    private Long id;

    /**
     * 服务商编码
     */
    private String spCode;

    /**
     * 服务商名称
     */
    private String spName;

    /**
     * 收费项目
     */
    private String chargeItem;

    /**
     * 费用类型
     */
    private String feeType;

    /**
     * 费用名称
     */
    private String feeName;

    /**
     * 计费单位
     */
    private String unit;

    /**
     * BSQ费用计提最小维度编码
     */
    private String bsqFeeCode;

    /**
     * BSQ财务分类最小维度编码
     */
    private String financeCategoryCode;

    /**
     * 启用状态 0禁用 1启用
     */
    private Integer status;

    /**
     * 修改时间
     */
    private LocalDateTime updatedTime;

    /**
     * BSQ费用分类路径（level1/level2/level3）
     */
    private String bsqCategoryPath;

    /**
     * 财务分类名称
     */
    private String financeCategoryName;
}

