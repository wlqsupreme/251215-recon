package org.bsq.tms.fee.modules.reconciliation.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 重新对账请求参数
 */
@Data
@Schema(description = "重新对账请求参数")
public class ReconReconcileRequest implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 服务商编码（必填）
     */
    @NotBlank(message = "服务商编码不能为空")
    @Schema(description = "服务商编码", example = "VENDOR001", required = true)
    private String vendorCode;

    /**
     * 发票号（必填）
     */
    @NotBlank(message = "发票号不能为空")
    @Schema(description = "发票号", example = "INV001", required = true)
    private String invoiceNo;

    /**
     * Sheet名称列表（多选非必填）
     */
    @Schema(description = "Sheet名称列表（多选非必填）", example = "[\"Sheet1\", \"Sheet2\"]")
    private List<String> sheetNames;
}
