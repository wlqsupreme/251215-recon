package org.bsq.tms.fee.integration.third.adapter;


import org.bsq.tms.fee.common.enums.BillType;
import org.bsq.tms.fee.common.enums.WarehouseType;

import java.util.List;
import java.util.Map;

/**
 * 数据适配器接口
 * 用于将不同海外仓的API响应数据转换为统一的实体格式
 */
public interface IDataAdapter {
    
    /**
     * 获取支持的海外仓类型
     * 
     * @return 海外仓类型
     */
    WarehouseType getWarehouseType();
    

    void saveBillDetail(List<Map<String, Object>> pageData, BillType billType);
} 