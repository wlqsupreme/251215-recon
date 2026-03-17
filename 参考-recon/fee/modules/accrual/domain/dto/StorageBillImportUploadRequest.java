package org.bsq.tms.fee.modules.accrual.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;

import lombok.Data;
import org.bsq.tms.fee.common.enums.StorageBillImportEnums;

/**
 * 仓租/账单导入请求
 */
@Data
@Schema(description = "仓租/账单导入请求")
public class StorageBillImportUploadRequest implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @NotNull(message = "导入类型不能为空")
    @Schema(description = "导入类型：BILL/RENT", requiredMode = Schema.RequiredMode.REQUIRED)
    private StorageBillImportEnums.Type importType;

    @NotBlank(message = "服务商编码不能为空")
    @Schema(description = "服务商编码", requiredMode = Schema.RequiredMode.REQUIRED)
    private String vendorCode;

    @NotBlank(message = "服务商名称不能为空")
    @Schema(description = "服务商名称", requiredMode = Schema.RequiredMode.REQUIRED)
    private String vendorName;

    @NotBlank(message = "发票号不能为空")
    @Schema(description = "发票号", requiredMode = Schema.RequiredMode.REQUIRED)
    private String invoiceNo;

    @NotBlank(message = "国家不能为空")
    @Schema(description = "国家代码", requiredMode = Schema.RequiredMode.REQUIRED)
    private String countryCode;

    @NotBlank(message = "文件key不能为空")
    @Schema(description = "上传文件的 OSS Key", requiredMode = Schema.RequiredMode.REQUIRED)
    private String fileKey;

    @Schema(description = "上传文件名", requiredMode = Schema.RequiredMode.REQUIRED)
    private String fileName;

    @Schema(description = "年月份", requiredMode = Schema.RequiredMode.REQUIRED)
    private String importYearMonth;

}

