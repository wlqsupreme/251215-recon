package org.bsq.tms.fee.modules.accrual.domain.dto;

import java.io.Serial;
import java.io.Serializable;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 被跳过的导入记录
 */
@Data
@Schema(description = "跳过的导入记录明细")
public class StorageVendorConvertSkippedRecord implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @Schema(description = "记录ID")
    private Long recordId;

    @Schema(description = "原服务商编码")
    private String vendorCode;

    @Schema(description = "原服务商名称")
    private String vendorName;

    @Schema(description = "跳过原因")
    private String reason;
}


