package org.bsq.tms.fee.modules.inventoryage.service;

import com.baomidou.mybatisplus.extension.service.IService;
import org.bsq.tms.fee.modules.inventoryage.domain.entity.InventoryAgeDailyReport;

import java.util.List;

/**
 * 库龄日报表Service接口
 */
public interface IInventoryAgeDailyReportService extends IService<InventoryAgeDailyReport> {

    /**
     * 批量保存或更新库龄数据（处理唯一键冲突）
     * @param reportList 库龄数据列表
     * @return 是否操作成功
     */
    boolean saveOrUpdateBatchByUniqueKey(List<InventoryAgeDailyReport> reportList);
}