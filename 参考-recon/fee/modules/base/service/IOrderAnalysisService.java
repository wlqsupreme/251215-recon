package org.bsq.tms.fee.modules.base.service;

import org.bsq.tms.fee.modules.base.domain.dto.OrderAnalysisQueryRequest;
import org.bsq.tms.fee.modules.base.domain.vo.OrderAnalysisSummaryVO;
import org.bsq.tms.fee.modules.base.domain.vo.OrderFeeDetailVO;

import java.util.List;

/**
 * 订单分析查询 Service
 */
public interface IOrderAnalysisService {

    /**
     * 查询订单总表
     * 
     * @param request 查询请求参数
     * @return 订单总表列表
     */
    List<OrderAnalysisSummaryVO> querySummary(OrderAnalysisQueryRequest request);

    /**
     * 查询订单明细费用
     * 
     * @param request 查询请求参数
     * @return 订单明细费用列表
     */
    List<OrderFeeDetailVO> queryFeeDetail(OrderAnalysisQueryRequest request);
}

