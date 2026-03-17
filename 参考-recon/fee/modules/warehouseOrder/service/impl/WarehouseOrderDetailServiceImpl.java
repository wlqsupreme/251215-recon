package org.bsq.tms.fee.modules.warehouseOrder.service.impl;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.fee.modules.warehouseOrder.entity.WarehouseOrderDetail;
import org.bsq.tms.fee.modules.warehouseOrder.mapper.WarehouseOrderDetailMapper;
import org.bsq.tms.fee.modules.warehouseOrder.service.IWarehouseOrderDetailService;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 仓库单据明细表 Service 实现类
 */
@Service
@Slf4j
@Primary
public class WarehouseOrderDetailServiceImpl extends ServiceImpl<WarehouseOrderDetailMapper, WarehouseOrderDetail> implements IWarehouseOrderDetailService {

    @Override
    public boolean saveOrUpdateBatchByUniqueKey(List<WarehouseOrderDetail> detailList) {
        if (CollUtil.isEmpty(detailList)) {
            return true;
        }

        try {
            int affectedRows = baseMapper.insertOrUpdateBatch(detailList);
            log.info("批量保存或更新仓库单据明细完成，处理记录数：{}，影响行数：{}", detailList.size(), affectedRows);
            return affectedRows > 0;
        } catch (Exception e) {
            log.error("批量保存或更新仓库单据明细失败，数据量：{}", detailList.size(), e);
            throw e;
        }
    }
}