package org.bsq.tms.fee.modules.base.controller;

import com.alibaba.fastjson.JSON;
import com.baomidou.mybatisplus.core.metadata.IPage;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.common.service.ICommonTaskInfoService;
import org.bsq.tms.common.task.vo.TaskCreateVO;
import org.bsq.tms.fee.common.constants.task.FeeCommonTaskEnum;
import org.bsq.tms.fee.modules.base.domain.dto.OrderPriceAnalysisQueryRequest;
import org.bsq.tms.fee.modules.base.domain.vo.OrderPriceAnalysisVO;
import org.bsq.tms.fee.modules.base.service.IOrderAnalysisService;
import org.bsq.tms.fee.modules.base.service.IOrderPriceAnalysisService;
import org.jeecg.common.api.vo.Result;
import org.springframework.web.bind.annotation.*;

/**
 * 订单分析查询 Controller
 */
@Slf4j
@RestController
@RequestMapping("/orderAnalysis")
@Tag(name = "订单分析查询", description = "订单总表和明细费用查询接口")
public class OrderAnalysisController {

    @Resource
    private IOrderAnalysisService orderAnalysisService;

    @Resource
    private IOrderPriceAnalysisService orderPriceAnalysisService;

    @Resource
    private ICommonTaskInfoService commonTaskInfoService;
    
    /**
     * 分页查询订单价格分析
     */
    @PutMapping("/querySummary")
    @Operation(operationId = "order_price_analysis_query", summary = "分页查询订单价格分析", description = "根据审核时间范围分页查询订单价格分析信息")
    public Result<IPage<OrderPriceAnalysisVO>> queryPriceAnalysisPage(
            @Valid @RequestBody OrderPriceAnalysisQueryRequest request) {
        
        log.info("查询订单价格分析，审核开始时间: {}, 审核结束时间: {}, 页码: {}, 每页条数: {}", 
                request.getVerifyStartDate(), request.getVerifyEndDate(),
                request.getPageNo(), request.getPageSize());
        
        IPage<OrderPriceAnalysisVO> result = orderPriceAnalysisService.queryOrderPriceAnalysisPage(request);
        
        log.info("查询订单价格分析完成，共查询到 {} 条记录", result.getTotal());
        
        return Result.OK(result);
    }

    /**
     * 导出订单价格分析
     */
    @PostMapping("/exportSummary")
    @Operation(operationId = "order_price_analysis_export", summary = "导出订单价格分析", description = "根据审核时间范围导出订单价格分析数据，生成异步任务")
    public Result<Long> exportPriceAnalysis(
            @Parameter(description = "导出参数", required = true)
            @Valid @RequestBody OrderPriceAnalysisQueryRequest request) {
        
        log.info("接收到订单价格分析导出请求，审核开始时间: {}, 审核结束时间: {}", 
                request.getVerifyStartDate(), request.getVerifyEndDate());
        
        try {
            // 构建TaskCreateVO
            TaskCreateVO taskCreateVO = new TaskCreateVO();
            taskCreateVO.setTaskDefinition(FeeCommonTaskEnum.ORDER_PRICE_ANALYSIS_EXPORT.build());
            // 导出任务不需要源文件
            taskCreateVO.setOriginPath("");
            taskCreateVO.setOriginName("");
            taskCreateVO.setParamJson(JSON.toJSONString(request));
            
            // 调用tms-common的createTask服务
            Long taskId = commonTaskInfoService.createTask(taskCreateVO);
            log.info("订单价格分析导出任务创建成功, taskId: {}", taskId);
            
            return Result.OK(taskId);
        } catch (Exception e) {
            log.error("创建订单价格分析导出任务失败", e);
            return Result.error("创建导出任务失败: " + e.getMessage());
        }
    }
}

