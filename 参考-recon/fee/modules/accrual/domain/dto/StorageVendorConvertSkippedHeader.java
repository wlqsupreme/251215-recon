package org.bsq.tms.fee.modules.accrual.domain.dto;

import java.io.Serial;
import java.io.Serializable;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 未匹配的表头编码
 */
@Data
@Schema(description = "未匹配的表头编码信息")
public class StorageVendorConvertSkippedHeader implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @Schema(description = "表头原编码（易仓）")
    private String headerCode;

    @Schema(description = "原因")
    private String reason;
}


