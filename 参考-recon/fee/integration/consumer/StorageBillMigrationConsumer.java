package org.bsq.tms.fee.integration.consumer;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.common.constants.TaskStatusEnum;
import org.bsq.tms.fee.common.enums.StorageBillImportEnums;
import org.bsq.tms.fee.modules.storage.domain.dto.StorageBillMigrationMessage;
import org.bsq.tms.fee.modules.storage.processor.StorageBillMigrationService;
import org.jeecg.bestqi.UserContext;
import org.springframework.amqp.rabbit.annotation.Exchange;
import org.springframework.amqp.rabbit.annotation.Queue;
import org.springframework.amqp.rabbit.annotation.QueueBinding;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/**
 * 宽表迁移消费者：处理全量同步的归档状态数据迁移
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class StorageBillMigrationConsumer {

    private final StorageBillMigrationService migrationService;

    @RabbitListener(bindings = @QueueBinding(
            value = @Queue(value = MQConstants.STORAGE_BILL_MIGRATION_QUEUE, durable = "true"),
            exchange = @Exchange(value = MQConstants.EXCHANGE),
            key = MQConstants.STORAGE_BILL_MIGRATION_ROUTING_KEY
    ))
    public void onBillMigration(StorageBillMigrationMessage message) {
        handleMigration(message);
    }

    @RabbitListener(bindings = @QueueBinding(
            value = @Queue(value = MQConstants.STORAGE_RENT_MIGRATION_QUEUE, durable = "true"),
            exchange = @Exchange(value = MQConstants.EXCHANGE),
            key = MQConstants.STORAGE_RENT_MIGRATION_ROUTING_KEY
    ))
    public void onRentMigration(StorageBillMigrationMessage message) {
        handleMigration(message);
    }

    private void handleMigration(StorageBillMigrationMessage message) {
        if (message == null || message.getRecordId() == null) {
            log.warn("迁移消息为空或recordId缺失，跳过处理");
            return;
        }
        UserContext.setCurrentUserId(UserContext.SYSTEM);
        try {
            StorageBillImportEnums.Type importType = StorageBillImportEnums.Type.fromCode(message.getImportType());
            boolean success = TaskStatusEnum.COMPLETED.name().equalsIgnoreCase(message.getResult());
            migrationService.execute(message.getRecordId(), importType, success);
        } catch (Exception e) {
            log.error("迁移执行失败 | recordId={}, importType={}", message.getRecordId(), message.getImportType(), e);
        } finally {
            UserContext.clear();
        }
    }
}
