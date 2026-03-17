package org.bsq.tms.fee.modules.accrual.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;
import java.util.List;
import lombok.Data;
import org.bsq.tms.fee.common.enums.StorageBillImportEnums;

/**
 * 配置详情列表查询参数
 */
@Data
@Schema(description = "仓租/账单导入配置详情列表查询参数")
public class StorageBillImportConfigDetailListParam implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @NotNull(message = "配置类型不能为空")
    @Schema(description = "配置类型：BILL/RENT", requiredMode = Schema.RequiredMode.REQUIRED)
    private StorageBillImportEnums.Type configType;

    @Schema(description = "服务商编码列表")
    private List<String> vendorCodes;

    @Schema(description = "Sheet名称列表")
    private List<String> sheetNames;
}

