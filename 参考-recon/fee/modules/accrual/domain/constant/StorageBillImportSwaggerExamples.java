package org.bsq.tms.fee.modules.accrual.domain.constant;

import lombok.experimental.UtilityClass;

/**
 * Swagger 示例常量
 */
@UtilityClass
public class StorageBillImportSwaggerExamples {

    public static final String CONFIG_ITEM_EXAMPLE =
            "{\"dbField\":\"storage_amount\",\"displayName\":\"仓租金额\",\"vendorHeaderList\":[\"金额\"],"
                    + "\"mappingMode\":\"MAPPING\",\"content\":\"\",\"valueType\":\"DECIMAL\",\"required\":true}";

    public static final String CONFIG_ITEMS_EXAMPLE =
            "[" + CONFIG_ITEM_EXAMPLE
                    + ",{\"dbField\":\"currency\",\"displayName\":\"币种\",\"vendorHeaderList\":[\"Currency\"],"
                    + "\"mappingMode\":\"FIXED\",\"content\":\"CNY\",\"valueType\":\"STRING\",\"required\":false}]";

    public static final String CONFIG_DETAIL_EXAMPLE =
            "{\"defaultConfig\":{\"configType\":\"BILL\",\"vendorCode\":\"DEFAULT\",\"vendorName\":null,"
                    + "\"sheetName\":\"Template\",\"configItems\":" + CONFIG_ITEMS_EXAMPLE
                    + ",\"fromDefault\":true},"
                    + "\"userConfigs\":[{\"configType\":\"BILL\",\"vendorCode\":\"VEN001\",\"vendorName\":\"优质服务商\","
                    + "\"sheetName\":\"仓租账单\",\"configItems\":" + CONFIG_ITEMS_EXAMPLE
                    + ",\"fromDefault\":false}]}";

    public static final String CONFIG_SAVE_REQUEST_EXAMPLE =
            "{\"configType\":\"BILL\",\"vendorCode\":\"VEN001\",\"vendorName\":\"优质服务商\",\"sheetName\":\"仓租账单\","
                    + "\"configItems\":" + CONFIG_ITEMS_EXAMPLE + "}";
}

