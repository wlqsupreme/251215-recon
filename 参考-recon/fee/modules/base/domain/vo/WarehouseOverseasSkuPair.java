package org.bsq.tms.fee.modules.base.domain.vo;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * @author: William
 * @description:
 * @date: 2025/12/23
 */

@Data
@AllArgsConstructor
public class WarehouseOverseasSkuPair {
    /**
     * 仓库代码和海外仓SKU的组合参数类
     */
    private String warehouseCode;
    private String overseasSku;
}
