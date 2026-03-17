package org.bsq.tms.fee.modules.warehouseOrder.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.bsq.tms.fee.modules.accrual.domain.vo.ManualEntryBizInfoVO;
import org.bsq.tms.fee.modules.warehouseOrder.entity.WarehouseOrderDetail;
import org.bsq.tms.fee.modules.warehouseOrder.vo.WarehouseOrderDetailInfoVO;

import java.util.List;

/**
 * 仓库单据明细表 Mapper 接口
 */
@Mapper
public interface WarehouseOrderDetailMapper extends BaseMapper<WarehouseOrderDetail> {

    /**
     * 根据系统业务单号查询业务信息
     * @param businessCode 系统业务单号
     * @return 业务信息列表
     */
    ManualEntryBizInfoVO queryBizInfoByBusinessCode(@Param("businessCode") String businessCode);

    /**
     * 批量插入或更新仓库单据明细（使用 ON DUPLICATE KEY UPDATE）
     * @param detailList 仓库单据明细列表
     * @return 影响行数
     */
    int insertOrUpdateBatch(@Param("detailList") List<WarehouseOrderDetail> detailList);

    /**
     * 根据ISA查询仓库单据信息
     * @param isa ISA
     * @return 仓库单据信息列表
     */
    List<WarehouseOrderDetailInfoVO> queryWarehouseOrderByIsa(@Param("isa") String isa);
}