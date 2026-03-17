package org.bsq.tms.fee.modules.base.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.bsq.tms.fee.modules.base.domain.dto.OrderAnalysisQueryRequest;
import org.bsq.tms.fee.modules.base.domain.vo.OrderAnalysisSummaryVO;
import org.bsq.tms.fee.modules.base.domain.vo.OrderFeeDetailVO;

import java.util.List;

/**
 * 订单分析查询 Mapper
 */
@Mapper
public interface OrderAnalysisMapper {

    /**
     * 查询订单总表
     * 
     * @param request 查询请求参数
     * @return 订单总表列表
     */
    List<OrderAnalysisSummaryVO> querySummary(@Param("request") OrderAnalysisQueryRequest request);

    /**
     * 查询订单明细费用
     * 
     * @param request 查询请求参数
     * @return 订单明细费用列表
     */
    List<OrderFeeDetailVO> queryFeeDetail(@Param("request") OrderAnalysisQueryRequest request);
}

