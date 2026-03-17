package org.bsq.tms.fee.modules.accrual.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 费用补录导入请求
 */
@Data
@Schema(description = "费用补录导入请求")
public class ManualEntryImportRequest implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @NotBlank
    @Schema(description = "上传文件的 OSS Key 或 URL", example = "oss://bucket/path/file.xlsx")
    private String ossFilePath;

    @Schema(description = "原始文件名", example = "费用补录导入.xlsx")
    private String originFileName;
}

