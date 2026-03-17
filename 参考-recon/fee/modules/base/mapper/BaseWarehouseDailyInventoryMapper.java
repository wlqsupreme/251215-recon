package org.bsq.tms.fee.modules.base.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.bsq.tms.fee.modules.base.domain.entity.BaseWarehouseDailyInventory;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * WMS仓库日库存数据表 Mapper
 */
@Mapper
public interface BaseWarehouseDailyInventoryMapper extends BaseMapper<BaseWarehouseDailyInventory> {

    /**
     * 查询仓租计提数据（场景3：非自营仓AUSLAX01）
     * 
     * @param startDate 开始日期
     * @param endDate 结束日期
     * @param warehouseCode 仓库代码（可选）
     * @return 仓租计提原始数据
     */
    List<Map<String, Object>> queryRentAccrualData(@Param("startDate") LocalDate startDate,
                                                   @Param("endDate") LocalDate endDate,
                                                   @Param("warehouseCode") String warehouseCode);

    /**
     * 查询WMS库存主表数据（不关联其他表）
     * 
     * @param startDate 开始日期
     * @param endDate 结束日期
     * @param warehouseCode 仓库代码（可选）
     * @return 主表数据
     */
    List<BaseWarehouseDailyInventory> queryMainData(@Param("startDate") LocalDate startDate,
                                                    @Param("endDate") LocalDate endDate,
                                                    @Param("warehouseCode") String warehouseCode);
}
