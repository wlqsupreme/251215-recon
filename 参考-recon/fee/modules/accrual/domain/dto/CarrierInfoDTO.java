package org.bsq.tms.fee.modules.accrual.domain.dto;

import lombok.Data;

@Data
public class CarrierInfoDTO {

    private Long supplierId;

    /**
     * 仓库代码（store_code），用于批量查询时标识
     */
    private String warehouseCode;

    private String supplierName;

    private String payCompanyName;

    private Long priceCardId;

    /**
     * 对应 base_supplier.sp_code（EC/易仓服务商编码）
     */
    private String supplierCode;

}
