package org.bsq.tms.fee.integration.consumer.handler;

import com.alibaba.fastjson.JSON;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.bsq.tms.common.constants.TaskStatusEnum;
import org.bsq.tms.common.handler.ExcelHandler;
import org.bsq.tms.common.service.ICustomerCommonService;
import org.bsq.tms.common.task.entity.CommonTaskInfo;
import org.bsq.tms.common.task.vo.TaskResultVO;
import org.bsq.tms.fee.common.constants.task.FeeCommonTaskEnum;
import org.bsq.tms.fee.modules.base.domain.dto.OrderAnalysisQueryRequest;
import org.bsq.tms.fee.modules.base.domain.vo.OrderFeeDetailVO;
import org.bsq.tms.fee.modules.base.mapper.OrderAnalysisMapper;
import org.springframework.stereotype.Service;
import java.io.File;
import java.util.List;

/**
 * 订单明细费用导出处理器
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class OrderFeeDetailExportHandler implements ICustomerCommonService {

    private final OrderAnalysisMapper orderAnalysisMapper;
    private final ExcelHandler excelHandler;

    @Override
    public TaskResultVO invoke(CommonTaskInfo task) {
        TaskResultVO.TaskResultVOBuilder builder = TaskResultVO.builder();
        try {
            log.info("开始导出订单明细费用, taskId: {}", task.getId());

            // 1. 解析参数
            OrderAnalysisQueryRequest request = JSON.parseObject(task.getParamJson(), OrderAnalysisQueryRequest.class);

            // 2. 查询数据
            List<OrderFeeDetailVO> dataList = orderAnalysisMapper.queryFeeDetail(request);
            log.info("查询到 {} 条订单明细费用数据", dataList.size());
            String ossUrl = excelHandler.generateAndUploadFile(dataList, OrderFeeDetailVO.class, "订单明细费用", FeeCommonTaskEnum.ORDER_FEE_DETAIL_EXPORT.getOssModule());
            builder.targetPath(ossUrl);
            builder.taskStatusEnum(TaskStatusEnum.COMPLETED);
            builder.targetFileName(ossUrl.substring(ossUrl.lastIndexOf(File.separator) + 1));
        } catch (Exception e) {
            log.error("导出订单明细费用失败, taskId: " + task.getId(), e);
            String message = StringUtils.isNotBlank(e.getMessage()) ? e.getMessage() : "导出失败";
            message = message.length() > 500 ? message.substring(0, 500) : message;
            builder.reason(message);
            builder.taskStatusEnum(TaskStatusEnum.FAILED);
        }
        TaskResultVO result = builder.build();
        log.info("返回任务结果 - taskId: {}, status: {}", task.getId(), result.getTaskStatusEnum());
        return result;
    }
}

