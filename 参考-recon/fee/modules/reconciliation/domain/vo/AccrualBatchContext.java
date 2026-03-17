package org.bsq.tms.fee.modules.reconciliation.domain.vo;

import org.bsq.tms.fee.modules.accrual.domain.dto.CarrierInfoDTO;
import org.bsq.tms.fee.modules.base.domain.entity.BaseChannelShop;
import org.bsq.tms.fee.modules.base.domain.entity.BaseImsWarehouse;
import org.bsq.tms.fee.modules.base.domain.entity.BaseSystemGoods;
import org.bsq.tms.fee.modules.base.domain.entity.BaseWarehouse;

import java.util.Collections;
import java.util.Map;

/**
 * 计提批次级别上下文：仓库/服务商批量结果 + 批量查询的缓存
 */
public class AccrualBatchContext {
    public final Map<String, BaseImsWarehouse> imsWarehouseMap;
    public final Map<String, BaseWarehouse> warehouseMap;
    public final Map<String, CarrierInfoDTO> carrierInfoMap;
    public final Map<String, String> orderPostalCodeCache;
    public final Map<String, BaseSystemGoods> goodsCache;
    public final Map<String, BaseChannelShop> shopCache;

    public AccrualBatchContext(Map<String, BaseImsWarehouse> imsWarehouseMap, Map<String, BaseWarehouse> warehouseMap, Map<String, CarrierInfoDTO> carrierInfoMap, Map<String, String> orderPostalCodeCache, Map<String, BaseSystemGoods> goodsCache, Map<String, BaseChannelShop> shopCache) {
        this.imsWarehouseMap = imsWarehouseMap != null ? imsWarehouseMap : Collections.emptyMap();
        this.warehouseMap = warehouseMap != null ? warehouseMap : Collections.emptyMap();
        this.carrierInfoMap = carrierInfoMap != null ? carrierInfoMap : Collections.emptyMap();
        this.orderPostalCodeCache = orderPostalCodeCache != null ? orderPostalCodeCache : Collections.emptyMap();
        this.goodsCache = goodsCache != null ? goodsCache : Collections.emptyMap();
        this.shopCache = shopCache != null ? shopCache : Collections.emptyMap();
    }
}

