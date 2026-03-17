package org.bsq.tms.fee.modules.base.service;


import com.baomidou.mybatisplus.extension.service.IService;
import org.bsq.tms.fee.modules.base.domain.entity.BaseWarehouse;

import java.util.List;

/**
 * 仓库Service接口
 *
 * @author tms
 * @since 2024-10-09
 */
public interface IBaseWarehouseService extends IService<BaseWarehouse> {

    /**
     * 获取启用状态的仓库代码列表
     *
     * @return 仓库代码列表
     */
    List<String> getActiveWarehouseCodes();

    BaseWarehouse getByWarehouseCode(String warehouseCode);
}


