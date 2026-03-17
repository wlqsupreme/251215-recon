package org.bsq.tms.fee.modules.base.domain.dto;

import java.io.Serializable;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 计费单位保存参数
 *
 * @author tms
 * @since 2025-11-10
 */
@Data
@Schema(description = "计费单位保存参数")
public class BaseUnitSaveParam implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 单位ID（编辑时必填）
     */
    @Schema(description = "单位ID（编辑时必填）")
    private Long unitId;

    /**
     * 单位名称
     */
    @NotBlank(message = "单位名称不能为空")
    @Schema(description = "单位名称", required = true)
    private String unitName;

    /**
     * 单位类型
     */
    @Schema(description = "单位类型")
    private String unitType;

    /**
     * 备注
     */
    @Schema(description = "备注")
    private String remark;

    /**
     * 状态
     */
    // @Schema(description = "状态(1启用中,0不可用)")
    // private Integer status;
}
