package org.bsq.tms.fee.integration.consumer.handler;

import cn.hutool.core.collection.CollUtil;
import com.alibaba.fastjson.JSON;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.common.constants.TaskStatusEnum;
import org.bsq.tms.common.handler.ExcelHandler;
import org.bsq.tms.common.service.ICustomerCommonService;
import org.bsq.tms.common.task.entity.CommonTaskInfo;
import org.bsq.tms.common.task.vo.TaskResultVO;
import org.bsq.tms.fee.common.constants.task.FeeCommonTaskEnum;
import org.bsq.tms.fee.modules.accrual.domain.dto.FeeWaitingAccrualExportDTO;
import org.bsq.tms.fee.modules.accrual.domain.dto.FeeWaitingAccrualExportQueryRequest;
import org.bsq.tms.fee.modules.accrual.mapper.FeeWaitingAccrualMapper;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;

/**
 * 费用待计提导出处理器
 *
 * @author tms
 * @since 2025-12-10
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class FeeWaitingAccrualExportHandler implements ICustomerCommonService {
    
    private static final int BATCH_SIZE = 2000; // 每批查询2000条数据
    private static final int MAX_PAGE = 1000; // 最大页数限制
    
    private final FeeWaitingAccrualMapper feeWaitingAccrualMapper;
    private final ExcelHandler excelHandler;

    @Override
    public TaskResultVO invoke(CommonTaskInfo task) {
        TaskResultVO.TaskResultVOBuilder builder = TaskResultVO.builder();
        
        try {
            log.info("开始执行费用待计提导出任务, taskId={}", task.getId());
            
            // 1. 还原查询条件
            FeeWaitingAccrualExportQueryRequest request =
                    JSON.parseObject(task.getParamJson(), FeeWaitingAccrualExportQueryRequest.class);
            
            // 设置分页大小
            if (request.getPageSize() == null || request.getPageSize() <= 0) {
                request.setPageSize(BATCH_SIZE);
            }

            // 2. 构造游标分页查询函数
            AtomicInteger pageNo = new AtomicInteger(1);
            Function<FeeWaitingAccrualExportQueryRequest, List<FeeWaitingAccrualExportDTO>> pageQueryFunction = qr -> {
                int currentPage = pageNo.getAndIncrement();
                if (currentPage > MAX_PAGE) {
                    log.warn("分页查询超过最大页数限制({}), 终止导出", MAX_PAGE);
                    return new ArrayList<>();
                }
                
                // 查询数据
                List<FeeWaitingAccrualExportDTO> records = feeWaitingAccrualMapper.queryExportDataWithCursor(qr);
                
                if (CollUtil.isEmpty(records)) {
                    return new ArrayList<>();
                }
                
                // 更新游标：按id升序，取最后一条的detailId（即wod.id）
                Long lastId = records.get(records.size() - 1).getDetailId();
                qr.setLastId(lastId);
                
                log.info("游标分页第{}批，查询到{}条数据，lastId={}", currentPage, records.size(), lastId);
                return records;
            };

            // 3. 流式写入并上传
            String fileName = "费用待计提导出.xlsx";
            String uploadedPath = excelHandler.generateAndUploadFileByPage(
                    pageQueryFunction,
                    request,
                    FeeWaitingAccrualExportDTO.class,
                    null, // selectedFields，如果需要字段选择功能可以后续添加
                    fileName,
                    FeeCommonTaskEnum.FEE_WAITING_ACCRUAL_EXPORT.getOssModule()
            );
            
            builder.taskStatusEnum(TaskStatusEnum.COMPLETED)
                    .targetFileName(fileName)
                    .targetPath(uploadedPath);

        } catch (Exception e) {
            log.error("费用待计提导出任务执行失败: taskId={}, param={}", task.getId(), task.getParamJson(), e);
            String errorMessage = "系统异常: " + (e.getMessage() != null ? e.getMessage() : "未知错误");
            // 截断错误信息，防止数据库字段溢出
            if (errorMessage.length() > 500) {
                errorMessage = errorMessage.substring(0, 500);
            }
            builder.taskStatusEnum(TaskStatusEnum.FAILED)
                    .reason(errorMessage);
        }
        return builder.build();
    }
}
