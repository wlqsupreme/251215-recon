package org.bsq.tms.fee.modules.storage.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.bsq.tms.fee.modules.storage.domain.entity.StorageBillRentWide;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * @author linyinghao
 * @description 针对表【storage_bill_rent_wide(仓储租金宽表)】的数据库操作Mapper
 * @createDate 2025-10-10 17:41:44
 * @Entity org.bsq.tms.modules.storage.domain.entity.StorageBillRentWide
 */
@Mapper
public interface StorageBillRentWideMapper extends BaseMapper<StorageBillRentWide> {

    /**
     * 查询仓租计提数据（场景1&2：自营仓和配件）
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
     * 查询仓租主表数据（不关联其他表）
     * 
     * @param startDate 开始日期
     * @param endDate 结束日期
     * @param warehouseCode 仓库代码（可选）
     * @return 仓租主表数据
     */
    List<StorageBillRentWide> queryMainData(@Param("startDate") LocalDate startDate,
                                            @Param("endDate") LocalDate endDate,
                                            @Param("warehouseCode") String warehouseCode);
}




