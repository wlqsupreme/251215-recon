package org.bsq.tms.fee.modules.accrual.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 费用映射列表VO
 *
 * @author tms
 * @since 2025-11-18
 */
@Data
@Schema(description = "费用映射列表VO")
public class FeeMappingListVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 费用映射ID
     */
    @Schema(description = "费用映射ID")
    private Long id;

    /**
     * 服务商编码
     */
    @Schema(description = "服务商编码")
    private String spCode;

    /**
     * 服务商名称
     */
    @Schema(description = "服务商名称")
    private String spName;

    /**
     * 收费项目
     */
    @Schema(description = "收费项目")
    private String chargeItem;

    /**
     * 费用类型
     */
    @Schema(description = "费用类型")
    private String feeType;

    /**
     * 费用名称
     */
    @Schema(description = "费用名称")
    private String feeName;

    /**
     * 计费单位
     */
    @Schema(description = "计费单位")
    private String unit;

    /**
     * BSQ费用计提最小维度编码
     */
    @Schema(description = "BSQ费用计提最小维度编码")
    private String bsqFeeCode;

    /**
     * BSQ一级费用名称
     */
    @Schema(description = "BSQ一级费用名称")
    private String bsqFeeLevel1Name;

    /**
     * BSQ二级费用名称
     */
    @Schema(description = "BSQ二级费用名称")
    private String bsqFeeLevel2Name;

    /**
     * BSQ费用计提最小维度名称
     */
    @Schema(description = "BSQ费用计提最小维度名称")
    private String bsqFeeMinDimensionName;

    /**
     * BSQ一级费用编码（对应fee_accrual_detail.fee_type_level1）
     */
    @Schema(description = "BSQ一级费用编码")
    private String bsqFeeLevel1Code;

    /**
     * BSQ二级费用编码（对应fee_accrual_detail.fee_type_level2）
     */
    @Schema(description = "BSQ二级费用编码")
    private String bsqFeeLevel2Code;

    /**
     * BSQ财务分类最小维度编码
     */
    @Schema(description = "BSQ财务分类最小维度编码")
    private String financeCategoryCode;

    /**
     * BSQ财务分类名称
     */
    @Schema(description = "BSQ财务分类名称")
    private String financeCategoryName;

    /**
     * 启用状态 0禁用 1启用
     */
    @Schema(description = "启用状态 0禁用 1启用")
    private Integer status;

    /**
     * 修改时间
     */
    @Schema(description = "修改时间")
    private LocalDateTime updatedTime;
}
