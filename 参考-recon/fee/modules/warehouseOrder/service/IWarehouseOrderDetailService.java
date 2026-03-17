package org.bsq.tms.fee.modules.warehouseOrder.service;

import com.baomidou.mybatisplus.extension.service.IService;
import org.bsq.tms.fee.modules.warehouseOrder.entity.WarehouseOrderDetail;

import java.util.List;

/**
 * 仓库单据明细表 Service 接口
 */
public interface IWarehouseOrderDetailService extends IService<WarehouseOrderDetail> {

    /**
     * 批量插入或更新仓库单据明细（处理唯一键冲突）
     * @param detailList 仓库单据明细列表
     * @return 是否操作成功
     */
    boolean saveOrUpdateBatchByUniqueKey(List<WarehouseOrderDetail> detailList);
}