package org.bsq.tms.fee.modules.accrual.domain.dto;

import java.io.Serial;
import java.io.Serializable;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 服务商映射关系（易仓 -> 倍思奇）
 */
@Data
@Schema(description = "服务商映射关系")
public class VendorMappingDTO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @Schema(description = "绑定关系ID")
    private Long bindId;

    @Schema(description = "易仓服务商ID")
    private Long ecSupplierId;

    @Schema(description = "倍思奇服务商ID")
    private Long bestqiSupplierId;

    @Schema(description = "易仓服务商编码")
    private String ecVendorCode;

    @Schema(description = "易仓服务商名称")
    private String ecVendorName;

    @Schema(description = "倍思奇服务商编码")
    private String bestqiVendorCode;

    @Schema(description = "倍思奇服务商名称")
    private String bestqiVendorName;
}


