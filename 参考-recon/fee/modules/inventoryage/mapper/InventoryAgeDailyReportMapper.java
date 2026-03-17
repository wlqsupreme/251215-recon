package org.bsq.tms.fee.modules.inventoryage.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.bsq.tms.fee.modules.inventoryage.domain.entity.InventoryAgeDailyReport;

import java.time.LocalDate;
import java.util.List;

/**
 * 库龄日报表Mapper接口
 */
@Mapper
public interface InventoryAgeDailyReportMapper extends BaseMapper<InventoryAgeDailyReport> {

    /**
     * 批量插入或更新库龄数据（使用 ON DUPLICATE KEY UPDATE）
     * @param reportList 库龄数据列表
     * @return 影响行数
     */
    int insertOrUpdateBatch(@Param("reportList") List<InventoryAgeDailyReport> reportList);

    /**
     * 根据条件批量查询库龄日报数据
     * 
     * @param snapshotDate 快照日期
     * @param warehouseNames 仓库名称列表
     * @param items Item列表
     * @return 库龄日报列表
     */
    List<InventoryAgeDailyReport> selectByConditions(@Param("snapshotDate") LocalDate snapshotDate,
                                                     @Param("warehouseNames") List<String> warehouseNames,
                                                     @Param("items") List<String> items);
}