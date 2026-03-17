package org.bsq.tms.fee.modules.accrual.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import java.io.Serial;
import java.io.Serializable;
import java.util.List;
import lombok.Data;

/**
 * 仓租/账单导入记录删除请求
 */
@Data
@Schema(description = "仓租/账单导入记录删除请求")
public class StorageBillImportDeleteRequest implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @NotEmpty(message = "记录ID不能为空")
    @Schema(description = "待删除的导入记录ID列表", requiredMode = Schema.RequiredMode.REQUIRED)
    private List<Long> recordIds;
}

