package org.bsq.tms.fee.modules.base.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.fee.modules.base.domain.entity.BaseWarehouseDailyInventory;
import org.bsq.tms.fee.modules.base.mapper.BaseWarehouseDailyInventoryMapper;
import org.bsq.tms.fee.modules.base.service.IBaseWarehouseDailyInventoryService;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * WMS仓库日库存数据表 服务实现类
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BaseWarehouseDailyInventoryServiceImpl 
    extends ServiceImpl<BaseWarehouseDailyInventoryMapper, BaseWarehouseDailyInventory> 
    implements IBaseWarehouseDailyInventoryService {

    private final BaseWarehouseDailyInventoryMapper baseWarehouseDailyInventoryMapper;

    @Override
    public List<Map<String, Object>> queryRentAccrualData(LocalDate startDate, LocalDate endDate, String warehouseCode) {
        log.info("查询仓租计提数据: startDate={}, endDate={}, warehouseCode={}", 
                startDate, endDate, warehouseCode);
        
        List<Map<String, Object>> result = baseWarehouseDailyInventoryMapper.queryRentAccrualData(
                startDate, endDate, warehouseCode);
        
        log.info("查询仓租计提数据完成: recordCount={}", result.size());
        return result;
    }
}
