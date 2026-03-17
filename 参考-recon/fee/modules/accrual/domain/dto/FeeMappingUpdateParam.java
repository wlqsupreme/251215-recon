package org.bsq.tms.fee.modules.accrual.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import org.bsq.tms.fee.common.constants.FeeMappingConstants;

import java.io.Serializable;

/**
 * 费用映射编辑参数
 *
 * @author tms
 * @since 2025-11-18
 */
@Data
@Schema(description = "费用映射编辑参数")
public class FeeMappingUpdateParam implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 费用映射ID
     */
    @NotNull(message = "费用映射ID不能为空")
    @Schema(description = "费用映射ID", required = true)
    private Long id;

    /**
     * 收费项目
     */
    @NotBlank(message = "收费项目不能为空")
    @Size(max = FeeMappingConstants.FIELD_MAX_LENGTH, message = "收费项目长度不能超过100个字符")
    @Schema(description = "收费项目", required = true)
    private String chargeItem;

    /**
     * 费用类型
     */
    @NotBlank(message = "费用类型不能为空")
    @Size(max = FeeMappingConstants.FIELD_MAX_LENGTH, message = "费用类型长度不能超过100个字符")
    @Schema(description = "费用类型", required = true)
    private String feeType;

    /**
     * 费用名称
     */
    @NotBlank(message = "费用名称不能为空")
    @Size(max = FeeMappingConstants.FIELD_MAX_LENGTH, message = "费用名称长度不能超过100个字符")
    @Schema(description = "费用名称", required = true)
    private String feeName;

    /**
     * 计费单位
     */
    @NotBlank(message = "计费单位不能为空")
    @Size(max = FeeMappingConstants.FIELD_MAX_LENGTH, message = "计费单位长度不能超过100个字符")
    @Schema(description = "计费单位", required = true)
    private String unit;

    /**
     * BSQ费用计提最小维度编码
     */
    @NotBlank(message = "BSQ费用计提最小维度编码不能为空")
    @Schema(description = "BSQ费用计提最小维度编码（费用分类级联最小维度code）", required = true)
    private String bsqFeeCode;

    /**
     * BSQ财务分类最小维度编码
     */
    @NotBlank(message = "BSQ财务分类最小维度编码不能为空")
    @Schema(description = "BSQ财务分类最小维度编码（财务分类级联最小维度code）", required = true)
    private String financeCategoryCode;
}

