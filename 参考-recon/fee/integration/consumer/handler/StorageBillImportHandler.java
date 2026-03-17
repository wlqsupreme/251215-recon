package org.bsq.tms.fee.integration.consumer.handler;

import com.alibaba.fastjson.JSON;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.common.constants.TaskStatusEnum;
import org.bsq.tms.common.service.ICustomerCommonService;
import org.bsq.tms.common.task.entity.CommonTaskInfo;
import org.bsq.tms.common.task.vo.TaskResultVO;
import org.bsq.tms.fee.common.enums.StorageBillImportEnums;
import org.bsq.tms.fee.modules.accrual.domain.dto.StorageBillImportUploadRequest;
import org.bsq.tms.fee.modules.storage.domain.entity.StorageBillImportRecord;
import org.bsq.tms.fee.modules.accrual.service.StorageBillImportProcessService;
import org.bsq.tms.fee.modules.storage.service.StorageBillImportRecordService;
import org.bsq.tms.fee.modules.storage.processor.StorageImportProcessor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * 仓租/账单导入处理器
 * <p>
 * 负责异步处理Excel文件导入，包括：
 * 1. 根据taskId查找导入记录
 * 2. 更新状态为处理中（原子性操作）
 * 3. 调用StorageImportProcessor处理导入
 * 4. 更新任务状态（成功/失败）
 *
 * @author TMS Team
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class StorageBillImportHandler implements ICustomerCommonService {

    private final StorageBillImportRecordService recordService;
    private final StorageBillImportProcessService processService;
    private final StorageImportProcessor importProcessor;

    @Override
    public TaskResultVO invoke(CommonTaskInfo task) {
        TaskResultVO.TaskResultVOBuilder builder = TaskResultVO.builder();
        Long taskId = task.getId();

        try {
            log.info("开始处理仓租/账单导入任务, taskId: {}", taskId);

            // 设置系统用户上下文
//            UserContext.setCurrentUserId(UserContext.SYSTEM);

            // 1. 解析参数，获取导入记录ID或相关信息
            StorageBillImportUploadRequest request = parseRequest(task);
            if (request == null) {
                throw new IllegalArgumentException("任务参数解析失败，paramJson为空或格式错误");
            }

            // 2. 根据taskId查找导入记录
            StorageBillImportRecord record = findRecordByTaskId(taskId);
            if (record == null) {
                throw new IllegalArgumentException("导入记录不存在，taskId: " + taskId);
            }

            // 3. 原子性更新状态为处理中（待实现分布式锁）
            if (!StorageBillImportEnums.ProcessStatus.PENDING.getCode().equals(record.getProcessStatus())) {
                log.warn("已被其他任务处理，跳过执行。recordId: {}, taskId: {}",
                        record.getId(), taskId);
            } else {
                // 4. 重新加载最新状态的记录
                StorageBillImportRecord currentRecord = recordService.getById(record.getId());
                if (currentRecord == null) {
                    throw new IllegalArgumentException("导入记录不存在，recordId: " + record.getId());
                }

                // 5. 调用处理器执行导入
                log.info("开始执行导入处理, recordId: {}, importType: {}",
                        currentRecord.getId(), currentRecord.getImportType());
                importProcessor.process(currentRecord);

                // 6. 如果process方法正常返回，说明处理成功
                // StorageImportProcessor内部已经更新了记录状态和任务状态
                builder.taskStatusEnum(TaskStatusEnum.COMPLETED);
                log.info("仓租/账单导入任务处理成功, taskId: {}, recordId: {}", taskId, currentRecord.getId());
            }
        } catch (Exception e) {
            log.error("仓租/账单导入任务处理失败, taskId: {}", taskId, e);
            String message = e.getMessage() != null ? e.getMessage() : "导入失败";
            message = message.length() > 500 ? message.substring(0, 500) : message;
            builder.taskStatusEnum(TaskStatusEnum.FAILED);
            builder.reason(message);

            // 尝试更新记录状态为失败
            try {
                StorageBillImportRecord record = findRecordByTaskId(taskId);
                if (record != null) {
                    processService.updateProcessStatus(record.getId(), 
                            StorageBillImportEnums.ProcessStatus.FAILED);
                }
            } catch (Exception ex) {
                log.error("更新导入记录状态为失败时发生异常, taskId: {}", taskId, ex);
            }
        } finally {
//            UserContext.clear();
        }

        return builder.build();
    }

    /**
     * 解析任务参数
     */
    private StorageBillImportUploadRequest parseRequest(CommonTaskInfo task) {
        String paramJson = task.getParamJson();
        if (paramJson == null || paramJson.trim().isEmpty()) {
            log.warn("任务参数为空, taskId: {}", task.getId());
            return null;
        }

        try {
            return JSON.parseObject(paramJson, StorageBillImportUploadRequest.class);
        } catch (Exception e) {
            log.error("解析任务参数失败, taskId: {}, paramJson: {}", task.getId(), paramJson, e);
            return null;
        }
    }

    /**
     * 根据taskId查找导入记录
     */
    private StorageBillImportRecord findRecordByTaskId(Long taskId) {
        if (taskId == null) {
            return null;
        }

        try {
            return recordService.lambdaQuery()
                    .eq(StorageBillImportRecord::getTaskId, taskId)
                    .eq(StorageBillImportRecord::getIsDeleted, 0)
                    .one();
        } catch (Exception e) {
            log.error("查找导入记录失败, taskId: {}", taskId, e);
            return null;
        }
    }
}

