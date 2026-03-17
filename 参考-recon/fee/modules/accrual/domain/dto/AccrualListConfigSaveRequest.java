package org.bsq.tms.fee.modules.accrual.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import java.io.Serial;
import java.io.Serializable;
import java.util.List;
import lombok.Data;

/**
 * 费用计提列表字段配置保存请求
 */
@Data
@Schema(description = "费用计提列表字段配置保存请求")
public class AccrualListConfigSaveRequest implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @Schema(description = "配置ID，存在则更新", example = "1001")
    private Long configId;

    @NotBlank(message = "模版名称不能为空")
    @Size(max = 128, message = "模版名称长度不能超过128")
    @Schema(description = "模版名称", example = "默认模版")
    private String templateName;

    @NotEmpty(message = "字段配置不能为空")
    @Schema(description = "列表展示字段JSON, 原样返回")
    private String columnsJson;

}


