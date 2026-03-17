package org.bsq.tms.fee.modules.base.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import org.bsq.tms.fee.modules.base.domain.dto.OrderPriceAnalysisExportDTO;
import org.bsq.tms.fee.modules.base.domain.dto.OrderPriceAnalysisQueryRequest;
import org.bsq.tms.fee.modules.base.domain.entity.OrderPriceAnalysis;
import org.bsq.tms.fee.modules.base.domain.vo.OrderPriceAnalysisVO;

import java.util.List;

/**
 * 订单价格分析Service
 *
 * @author tms
 * @since 2025-11-19
 */
public interface IOrderPriceAnalysisService extends IService<OrderPriceAnalysis> {

    /**
     * 分页查询订单价格分析
     *
     * @param request 查询参数
     * @return 分页结果
     */
    IPage<OrderPriceAnalysisVO> queryOrderPriceAnalysisPage(OrderPriceAnalysisQueryRequest request);

    /**
     * 查询导出数据
     *
     * @param request 查询参数
     * @return 导出数据列表
     */
    List<OrderPriceAnalysisExportDTO> queryExportData(OrderPriceAnalysisQueryRequest request);
}

