package org.bsq.tms.fee.modules.accrual.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;
import lombok.Data;
import org.bsq.tms.fee.common.enums.StorageBillImportEnums;

/**
 * 配置下载请求
 */
@Data
@Schema(description = "仓租/账单导入配置下载请求")
public class StorageBillImportConfigDownloadRequest implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @NotNull(message = "配置类型不能为空")
    @Schema(description = "配置类型：BILL/RENT", requiredMode = Schema.RequiredMode.REQUIRED)
    private StorageBillImportEnums.Type configType;

    @NotBlank(message = "服务商编码不能为空")
    @Schema(description = "服务商编码", requiredMode = Schema.RequiredMode.REQUIRED)
    private String vendorCode;

    @Schema(description = "服务商名称")
    private String vendorName;

    @NotBlank(message = "Sheet 名称不能为空")
    @Schema(description = "Sheet名称/配置分组", requiredMode = Schema.RequiredMode.REQUIRED)
    private String sheetName;
}

