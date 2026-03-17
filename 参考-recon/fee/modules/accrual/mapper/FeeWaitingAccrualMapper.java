package org.bsq.tms.fee.modules.accrual.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.bsq.tms.fee.modules.accrual.domain.dto.FeeWaitingAccrualExportDTO;
import org.bsq.tms.fee.modules.accrual.domain.dto.FeeWaitingAccrualExportQueryRequest;
import org.bsq.tms.fee.modules.accrual.domain.entity.FeeWaitingAccrualDetail;


import java.util.List;

/**
 * 费用待计提 Mapper
 *
 * @author tms
 * @since 2025-12-10
 */
@Mapper
public interface FeeWaitingAccrualMapper extends BaseMapper<FeeWaitingAccrualDetail> {

    /**
     * 查询费用待计提/IMS原始数据导出列表
     * 关联: fee_waiting_accrual_detail -> fee_waiting_accrual_snapshot -> warehouse_order -> warehouse_order_detail
     *
     * @param request 查询参数
     * @return 导出数据列表
     */
    List<FeeWaitingAccrualExportDTO> queryExportData(@Param("request") FeeWaitingAccrualExportQueryRequest request);

    /**
     * 查询费用待计提/IMS原始数据导出列表（游标分页）
     * 直接从 warehouse_order 和 warehouse_order_detail 查询
     *
     * @param request 查询参数（包含游标lastId和分页大小pageSize）
     * @return 导出数据列表
     */
    List<FeeWaitingAccrualExportDTO> queryExportDataWithCursor(@Param("request") FeeWaitingAccrualExportQueryRequest request);
}
