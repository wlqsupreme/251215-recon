package org.bsq.tms.fee.modules.accrual.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;
import java.util.List;
import lombok.Data;
import org.bsq.tms.fee.common.enums.StorageBillImportEnums;
import org.bsq.tms.fee.modules.accrual.domain.constant.StorageBillImportSwaggerExamples;

/**
 * 用户自定义映射保存请求
 */
@Data
@Schema(description = "仓租/账单导入用户配置保存请求", example = StorageBillImportSwaggerExamples.CONFIG_SAVE_REQUEST_EXAMPLE)
public class StorageBillImportUserConfigSaveRequest implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @Schema(description = "配置ID（更新时必填，新增时为空）")
    private Long id;

    @NotNull(message = "配置类型不能为空")
    @Schema(description = "配置类型：BILL/RENT", requiredMode = Schema.RequiredMode.REQUIRED)
    private StorageBillImportEnums.Type configType;

    @NotBlank(message = "服务商编码不能为空")
    @Schema(description = "服务商编码", requiredMode = Schema.RequiredMode.REQUIRED)
    private String vendorCode;

    @NotBlank(message = "服务商名称不能为空")
    @Schema(description = "服务商名称", requiredMode = Schema.RequiredMode.REQUIRED)
    private String vendorName;

    @NotBlank(message = "Sheet 名称不能为空")
    @Schema(description = "Sheet名称/配置分组", requiredMode = Schema.RequiredMode.REQUIRED)
    private String sheetName;

    @NotEmpty(message = "配置内容不能为空")
    @Schema(description = "配置项列表(JSON结构)", requiredMode = Schema.RequiredMode.REQUIRED,
            example = StorageBillImportSwaggerExamples.CONFIG_ITEMS_EXAMPLE)
    private List<StorageBillImportUserConfigItemSaveRequest> configItems;
}

