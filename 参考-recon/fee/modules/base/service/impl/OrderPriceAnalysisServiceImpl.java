package org.bsq.tms.fee.modules.base.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.fee.modules.base.domain.dto.OrderPriceAnalysisExportDTO;
import org.bsq.tms.fee.modules.base.domain.dto.OrderPriceAnalysisQueryRequest;
import org.bsq.tms.fee.modules.base.domain.entity.OrderPriceAnalysis;
import org.bsq.tms.fee.modules.base.domain.vo.OrderPriceAnalysisVO;
import org.bsq.tms.fee.modules.base.mapper.OrderPriceAnalysisMapper;
import org.bsq.tms.fee.modules.base.service.IOrderPriceAnalysisService;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 订单价格分析Service实现类
 *
 * @author tms
 * @since 2025-11-19
 */
@Service
@Slf4j
public class OrderPriceAnalysisServiceImpl extends ServiceImpl<OrderPriceAnalysisMapper, OrderPriceAnalysis>
        implements IOrderPriceAnalysisService {

    @Resource
    private OrderPriceAnalysisMapper orderPriceAnalysisMapper;

    @Override
    public IPage<OrderPriceAnalysisVO> queryOrderPriceAnalysisPage(OrderPriceAnalysisQueryRequest request) {
        log.info("执行订单价格分析分页查询，审核开始时间: {}, 审核结束时间: {}, 页码: {}, 每页条数: {}",
                request.getVerifyStartDate(), request.getVerifyEndDate(),
                request.getPageNo(), request.getPageSize());

        Page<OrderPriceAnalysisVO> page = new Page<>(request.getPageNo(), request.getPageSize());
        IPage<OrderPriceAnalysisVO> result = orderPriceAnalysisMapper.queryOrderPriceAnalysisPage(page, request);

        log.info("订单价格分析分页查询完成，共查询到 {} 条记录", result.getTotal());

        return result;
    }

    @Override
    public List<OrderPriceAnalysisExportDTO> queryExportData(OrderPriceAnalysisQueryRequest request) {
        log.info("执行订单价格分析导出数据查询，审核开始时间: {}, 审核结束时间: {}",
                request.getVerifyStartDate(), request.getVerifyEndDate());

        List<OrderPriceAnalysisExportDTO> result = orderPriceAnalysisMapper.queryExportData(request);

        log.info("订单价格分析导出数据查询完成，共查询到 {} 条记录", result.size());

        return result;
    }
}

