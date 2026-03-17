package org.bsq.tms.fee.modules.pricecard.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * ToB价卡导入参数
 */
@Data
public class TobPriceCardImportParam {

    /**
     * 价卡ID
     */
    private Long priceCardId;

    @Schema(description = "OSS文件路径", required = true, example = "oss://bucket-name/import/channel-carrier/20251017/file-xxx.xlsx")
    @NotBlank(message = "OSS文件路径不能为空")
    private String ossFilePath;

    @Schema(description = "原始文件名", required = true, example = "channel-carrier-mapping.xlsx")
    @NotBlank(message = "原始文件名不能为空")
    private String originFileName;
}

