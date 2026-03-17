package org.bsq.tms.fee.modules.accrual.domain.dto;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 被跳过的配置记录
 */
@Data
@Schema(description = "跳过的配置记录明细")
public class StorageVendorConvertSkippedConfig implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @Schema(description = "配置ID")
    private Long configId;

    @Schema(description = "配置类型")
    private String configType;

    @Schema(description = "Sheet名称")
    private String sheetName;

    @Schema(description = "原服务商编码")
    private String vendorCode;

    @Schema(description = "原服务商名称")
    private String vendorName;

    @Schema(description = "跳过原因")
    private String reason;

    @Schema(description = "未匹配的表头编码")
    private List<StorageVendorConvertSkippedHeader> unmatchedHeaders = new ArrayList<>();
}


