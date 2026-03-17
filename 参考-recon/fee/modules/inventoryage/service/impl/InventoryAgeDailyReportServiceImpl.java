package org.bsq.tms.fee.modules.inventoryage.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.fee.modules.inventoryage.service.IInventoryAgeDailyReportService;
import org.bsq.tms.fee.modules.inventoryage.domain.entity.InventoryAgeDailyReport;
import org.bsq.tms.fee.modules.inventoryage.mapper.InventoryAgeDailyReportMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 库龄日报表Service实现类
 */
@Service
@Slf4j
public class InventoryAgeDailyReportServiceImpl extends ServiceImpl<InventoryAgeDailyReportMapper, InventoryAgeDailyReport> implements IInventoryAgeDailyReportService {

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean saveOrUpdateBatchByUniqueKey(List<InventoryAgeDailyReport> reportList) {
        if (reportList == null || reportList.isEmpty()) {
            return true;
        }
        Lists.partition(reportList, 500).forEach(list -> {
            int affectedRows = baseMapper.insertOrUpdateBatch(reportList);
            log.info("批量保存或更新库龄数据完成，处理记录数：{}，影响行数：{}", reportList.size(), affectedRows);
        });
        return true;
    }
}