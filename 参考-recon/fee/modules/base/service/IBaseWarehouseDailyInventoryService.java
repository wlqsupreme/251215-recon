package org.bsq.tms.fee.modules.base.service;

import com.baomidou.mybatisplus.extension.service.IService;
import org.bsq.tms.fee.modules.base.domain.entity.BaseWarehouseDailyInventory;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * WMS仓库日库存数据表 服务类
 */
public interface IBaseWarehouseDailyInventoryService extends IService<BaseWarehouseDailyInventory> {

    /**
     * 查询仓租计提数据（场景3：非自营仓AUSLAX01）
     * 
     * @param startDate 开始日期
     * @param endDate 结束日期
     * @param warehouseCode 仓库代码（可选）
     * @return 仓租计提原始数据
     */
    List<Map<String, Object>> queryRentAccrualData(LocalDate startDate, LocalDate endDate, String warehouseCode);
}
