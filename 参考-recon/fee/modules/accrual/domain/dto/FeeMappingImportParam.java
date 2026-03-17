package org.bsq.tms.fee.modules.accrual.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.io.Serializable;

/**
 * 批量导入费用映射请求参数
 *
 * @author tms
 * @since 2025-11-18
 */
@Data
@Schema(description = "批量导入费用映射请求参数")
public class FeeMappingImportParam implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "OSS文件路径", required = true, example = "oss://bucket-name/import/fee-mapping/20251118/file-xxx.xlsx")
    @NotBlank(message = "OSS文件路径不能为空")
    private String ossFilePath;

    @Schema(description = "原始文件名", required = true, example = "fee-mapping-import.xlsx")
    @NotBlank(message = "原始文件名不能为空")
    private String originFileName;
}

