package org.bsq.tms.fee.modules.storage.processor;

import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.common.constants.TaskStatusEnum;
import org.bsq.tms.fee.common.enums.StorageBillImportEnums;
import org.bsq.tms.fee.integration.consumer.MQConstants;
import org.bsq.tms.fee.modules.storage.domain.entity.StorageBillImportRecord;
import org.bsq.tms.fee.modules.storage.domain.dto.StorageBillMigrationMessage;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

/**
 * 迁移消息发送器（默认即时发送）
 */
@Slf4j
@Component
public class StorageBillMigrationDispatcher {

    private final RabbitTemplate rabbitTemplate;

    public StorageBillMigrationDispatcher(ObjectProvider<RabbitTemplate> rabbitTemplateProvider) {
        this.rabbitTemplate = rabbitTemplateProvider.getIfAvailable();
    }

    public boolean isAvailable() {
        return rabbitTemplate != null;
    }

    public void dispatch(StorageBillImportRecord record, String result) {
        if (record == null || record.getId() == null) {
            return;
        }
        if (!isAvailable()) {
            log.warn("[ETL][recordId:{}] RabbitTemplate未配置，无法发送迁移消息", record.getId());
            return;
        }

        try {
            StorageBillMigrationMessage message = new StorageBillMigrationMessage();
            message.setRecordId(record.getId());
            message.setImportType(record.getImportType());
            message.setResult(result != null ? result : TaskStatusEnum.COMPLETED.name());

            String routingKey = StorageBillImportEnums.Type.RENT.name().equalsIgnoreCase(record.getImportType())
                    ? MQConstants.STORAGE_RENT_MIGRATION_ROUTING_KEY
                    : MQConstants.STORAGE_BILL_MIGRATION_ROUTING_KEY;

            rabbitTemplate.convertAndSend(MQConstants.EXCHANGE, routingKey, message);
            log.info("[ETL][recordId:{}] 已发送迁移MQ | routingKey={}", record.getId(), routingKey);
        } catch (Exception ex) {
            log.error("[ETL][recordId:{}] 发送迁移消息失败: {}", record.getId(), ex.getMessage(), ex);
            throw ex;
        }
    }
}

