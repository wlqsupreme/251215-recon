package org.bsq.tms.fee.modules.accrual.service;

import java.util.Map;
import java.util.Set;

/**
 * 费用补录导入数据服务接口
 * 
 * @author tms
 * @since 2025-11-19
 */
public interface ManualEntryImportDataService {

    /**
     * 获取国家映射（country_cn -> country_en, country_en -> country_en）
     */
    Map<String, String> getCountryMapping();

    /**
     * 获取仓库映射（warehouse_desc -> warehouse_code）
     */
    Map<String, String> getWarehouseMapping();

    /**
     * 获取销售渠道映射（channel_name -> channel_code）
     */
    Map<String, String> getChannelMapping();

    /**
     * 获取店铺映射（shop_name -> shop_code）
     */
    Map<String, String> getShopMapping();

    /**
     * 获取有效币种列表
     */
    Set<String> getValidCurrencies();

    /**
     * 获取有效单位列表
     */
    Set<String> getValidUnits();

    /**
     * 获取海外仓SKU和item的映射关系（overseas_sku -> Set<item>）
     */
    Map<String, Set<String>> getSkuItemMapping();

    /**
     * 根据海外仓SKU和item获取model
     */
    String getModelBySkuAndItem(String overseasSku, String item);
}
