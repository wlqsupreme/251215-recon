package org.bsq.tms.fee.modules.base.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.bsq.tms.fee.modules.accrual.domain.dto.OrderFeeDetailMatchDTO;
import org.bsq.tms.fee.modules.accrual.domain.dto.OrderFeeQueryKey;
import org.bsq.tms.fee.modules.base.domain.entity.OrderPriceAnalysis;
import org.bsq.tms.fee.modules.base.domain.dto.OrderPriceAnalysisExportDTO;
import org.bsq.tms.fee.modules.base.domain.dto.OrderPriceAnalysisQueryRequest;
import org.bsq.tms.fee.modules.base.domain.vo.OrderPriceAnalysisVO;

import java.util.List;

/**
 * 订单价格分析Mapper
 *
 * @author tms
 * @since 2025-11-19
 */
@Mapper
public interface OrderPriceAnalysisMapper extends BaseMapper<OrderPriceAnalysis> {

    /**
     * 分页查询订单价格分析
     *
     * @param page    分页参数
     * @param request 查询参数
     * @return 分页结果
     */
    IPage<OrderPriceAnalysisVO> queryOrderPriceAnalysisPage(Page<OrderPriceAnalysisVO> page,
                                                             @Param("request") OrderPriceAnalysisQueryRequest request);

    /**
     * 查询导出数据
     *
     * @param request 查询参数
     * @return 导出数据列表
     */
    List<OrderPriceAnalysisExportDTO> queryExportData(@Param("request") OrderPriceAnalysisQueryRequest request);

    /**
     * 批量查询订单费用明细（三表关联）
     * 关联: order_price_analysis -> order_price_analysis_detail -> order_price_fee_detail
     *
     * @param queryKeys 查询键列表（业务单号 + 商品编码）
     * @return 费用明细匹配结果列表
     */
    List<OrderFeeDetailMatchDTO> batchQueryOrderFeeDetails(@Param("queryKeys") List<OrderFeeQueryKey> queryKeys);
}

