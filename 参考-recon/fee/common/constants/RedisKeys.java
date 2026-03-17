package org.bsq.tms.fee.common.constants;

public interface RedisKeys {

    String MODULE_NAME = "tms-fee-biz";

    String ADD_DICT_ITEM = MODULE_NAME + ":addDictItem:";

    String REDIS_KEY_DICT = MODULE_NAME + ":accrual:enrich:dict";
    String REDIS_KEY_GOODS = MODULE_NAME + ":accrual:enrich:goods";
    String REDIS_KEY_SHOP = MODULE_NAME + ":accrual:enrich:shop";
    String REDIS_KEY_SUPPLIER = MODULE_NAME + ":accrual:enrich:supplier";
    String REDIS_KEY_CHANNEL = MODULE_NAME + ":accrual:enrich:channel";
    String REDIS_KEY_CATEGORY = MODULE_NAME + ":accrual:enrich:category";
    String REDIS_KEY_TRANSPORT_MODE = MODULE_NAME + ":accrual:enrich:transportMode";
    String REDIS_KEY_FEE_MAPPING = MODULE_NAME + ":accrual:enrich:feeMapping";
    String REDIS_KEY_SHIP_METHOD = MODULE_NAME + ":accrual:enrich:shipMethod";
    String REDIS_KEY_WAREHOUSE = MODULE_NAME + ":accrual:enrich:warehouse";

    /**
     * 重新对账防重复提交key
     * 格式: tms-fee-biz:recon:reconcile:{vendorCode}:{invoiceNo}:{sheetNamesHash}
     */
    String RECON_RECONCILE_LOCK = MODULE_NAME + ":recon:reconcile:";

}
