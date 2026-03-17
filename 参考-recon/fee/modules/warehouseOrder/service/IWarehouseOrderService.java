package org.bsq.tms.fee.modules.warehouseOrder.service;

import com.baomidou.mybatisplus.extension.service.IService;
import org.bsq.tms.fee.modules.warehouseOrder.entity.WarehouseOrder;

import java.util.List;

/**
 * 仓库单据主表 Service 接口
 */
public interface IWarehouseOrderService extends IService<WarehouseOrder> {

    /**
     * 批量插入或更新仓库单据（处理唯一键冲突）
     * @param orderList 仓库单据列表
     * @return 是否操作成功
     */
    boolean saveOrUpdateBatchByUniqueKey(List<WarehouseOrder> orderList);
}