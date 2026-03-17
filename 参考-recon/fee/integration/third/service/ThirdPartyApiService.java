package org.bsq.tms.fee.integration.third.service;


import org.bsq.tms.fee.common.enums.BillType;
import org.bsq.tms.fee.common.enums.WarehouseType;

public interface ThirdPartyApiService {

    /**
     * 同步指定海外仓的指定类型账单明细
     *
     * @param warehouseType 海外仓类型
     * @param billType 账单类型
     * @return 同步结果
     */
    String syncBillDetails(WarehouseType warehouseType, BillType billType, String param);
}
