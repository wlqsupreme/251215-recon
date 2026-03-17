package org.bsq.tms.fee.modules.reconciliation.domain.dto;

/**
 * 供应商编码绑定（倍思奇/易仓）
 */
public record VendorBindDTO(
        String bsqVendorCode,
        String ecmVendorCode
) {
}


