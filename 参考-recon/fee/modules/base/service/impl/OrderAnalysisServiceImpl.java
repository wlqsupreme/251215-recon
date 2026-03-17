package org.bsq.tms.fee.modules.base.service.impl;

import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.fee.modules.base.domain.dto.OrderAnalysisQueryRequest;
import org.bsq.tms.fee.modules.base.domain.vo.OrderAnalysisSummaryVO;
import org.bsq.tms.fee.modules.base.domain.vo.OrderFeeDetailVO;
import org.bsq.tms.fee.modules.base.mapper.OrderAnalysisMapper;
import org.bsq.tms.fee.modules.base.service.IOrderAnalysisService;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 订单分析查询 Service 实现类
 */
@Service
@Slf4j
public class OrderAnalysisServiceImpl implements IOrderAnalysisService {

    @Resource
    private OrderAnalysisMapper orderAnalysisMapper;

    @Override
    public List<OrderAnalysisSummaryVO> querySummary(OrderAnalysisQueryRequest request) {
        log.info("执行订单总表查询，开始时间: {}, 结束时间: {}", 
                request.getVerifyStartDate(), request.getVerifyEndDate());
        
        return orderAnalysisMapper.querySummary(request);
    }

    @Override
    public List<OrderFeeDetailVO> queryFeeDetail(OrderAnalysisQueryRequest request) {
        log.info("执行订单明细费用查询，开始时间: {}, 结束时间: {}", 
                request.getVerifyStartDate(), request.getVerifyEndDate());
        
        return orderAnalysisMapper.queryFeeDetail(request);
    }
}

