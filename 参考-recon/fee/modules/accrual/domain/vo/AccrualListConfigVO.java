package org.bsq.tms.fee.modules.accrual.domain.vo;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import java.io.Serial;
import java.io.Serializable;
import java.util.Collections;
import java.util.List;
import lombok.Builder;
import lombok.Data;

/**
 * 费用计提列表字段配置 VO
 */
@Data
@Builder
@Schema(description = "费用计提列表字段配置")
public class AccrualListConfigVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @Schema(description = "配置ID", example = "1001")
    private Long configId;

    @Schema(description = "模版名称", example = "默认模版")
    private String templateName;

    @Schema(description = "字段列表，保持顺序")
    private String columnsJson;

    @Schema(description = "是否默认模版 0-否 1-是", example = "1")
    private Integer defaultFlag;

}


