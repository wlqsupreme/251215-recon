package org.bsq.tms.fee.modules.pricecard.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.io.Serializable;

/**
 * 批量导入仓库价卡费用项请求VO
 *
 * @author TMS Team
 * @since 2025-10-17
 */
@Data
@Schema(description = "批量导入仓库价卡费用项请求VO")
public class WarehousePriceCardImportParam implements Serializable {
    
    private static final long serialVersionUID = 1L;
    
    @Schema(description = "OSS文件路径", required = true, example = "oss://bucket-name/import/channel-carrier/20251017/file-xxx.xlsx")
    @NotBlank(message = "OSS文件路径不能为空")
    private String ossFilePath;
    
    @Schema(description = "原始文件名", required = true, example = "channel-carrier-mapping.xlsx")
    @NotBlank(message = "原始文件名不能为空")
    private String originFileName;

    @Schema(description = "价卡ID")
    private Long priceCardId;

}

