package org.bsq.tms.fee.modules.base.domain.dto;

import java.io.Serializable;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 运输方式保存参数
 *
 * @author tms
 * @since 2025-11-10
 */
@Data
@Schema(description = "运输方式保存参数")
public class BaseTransportModeSaveParam implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 运输方式ID（编辑时必填）
     */
    @Schema(description = "运输方式ID（编辑时必填）")
    private Long transportId;

    /**
     * 运输方式名称
     */
    @NotBlank(message = "运输方式名称不能为空")
    @Schema(description = "运输方式名称")
    private String transportName;

    /**
     * 归属大类
     */
    @Schema(description = "归属大类下拉框,取字典表字段")
    @NotBlank(message = "归属大类不能为空")
    private String transportCategory;

    /**
     * 运输方式编码
     */
    @Schema(description = "运输方式编码")
    @NotBlank(message = "运输方式编码不能为空")
    private String transportCode;

    /**
     * 是否自提
     */
    @Schema(description = "1自提,0非自提")
    private Integer selfDelivery;

    /**
     * 是否打托
     */
    @Schema(description = "是否打托 1-打托,0-非打托")
    private Integer isPallet;

}
