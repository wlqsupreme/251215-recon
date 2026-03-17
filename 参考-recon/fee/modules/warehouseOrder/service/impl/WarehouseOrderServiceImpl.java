package org.bsq.tms.fee.modules.warehouseOrder.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.fee.modules.warehouseOrder.entity.WarehouseOrder;
import org.bsq.tms.fee.modules.warehouseOrder.mapper.WarehouseOrderMapper;
import org.bsq.tms.fee.modules.warehouseOrder.service.IWarehouseOrderService;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 仓库单据主表 Service 实现类
 */
@Service
@Slf4j
@Primary
public class WarehouseOrderServiceImpl extends ServiceImpl<WarehouseOrderMapper, WarehouseOrder> implements IWarehouseOrderService {

    @Override
    public boolean saveOrUpdateBatchByUniqueKey(List<WarehouseOrder> orderList) {
        if (orderList == null || orderList.isEmpty()) {
            return true;
        }

        try {
            int affectedRows = baseMapper.insertOrUpdateBatch(orderList);
            log.info("批量保存或更新仓库单据完成，处理记录数：{}，影响行数：{}", orderList.size(), affectedRows);
            return affectedRows > 0;
        } catch (Exception e) {
            log.error("批量保存或更新仓库单据失败，数据量：{}", orderList.size(), e);
            throw e;
        }
    }
}