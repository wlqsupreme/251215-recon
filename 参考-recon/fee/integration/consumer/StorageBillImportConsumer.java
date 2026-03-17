package org.bsq.tms.fee.integration.consumer;

import com.rabbitmq.client.Channel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.common.service.ICommonTaskInfoService;
import org.bsq.tms.common.task.entity.CommonTaskInfo;
import org.bsq.tms.fee.integration.consumer.handler.StorageBillImportHandler;
import org.springframework.amqp.rabbit.annotation.Exchange;
import org.springframework.amqp.rabbit.annotation.Queue;
import org.springframework.amqp.rabbit.annotation.QueueBinding;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.support.AmqpHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

/**
 * 仓租/账单导入MQ消费者（账单）
 * <p>
 * 负责异步处理账单Excel文件导入，包括：
 * 1. 读取并解析Excel数据
 * 2. 校验数据
 * 3. 批量保存数据到数据库
 * 4. 生成错误文件（如有失败数据）
 * 5. 更新任务状态（全部成功/部分成功/全部失败）
 *
 * @author TMS Team
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class StorageBillImportConsumer {

    private final ICommonTaskInfoService commonTaskInfoService;
    private final StorageBillImportHandler storageBillImportHandler;

    /**
     * 监听账单导入消息
     * <p>
     * 注意：exchange和routingKey必须与Controller中设置的一致
     *
     * @param task        MQ消息内容
     * @param channel     RabbitMQ channel
     * @param deliveryTag deliveryTag
     */
    @RabbitListener(bindings = @QueueBinding(
            value = @Queue(value = MQConstants.STORAGE_BILL_IMPORT_QUEUE, durable = "true"),
            exchange = @Exchange(value = MQConstants.EXCHANGE),
            key = MQConstants.STORAGE_BILL_IMPORT_ROUTING_KEY
    ))
    public void onMessage(@Payload CommonTaskInfo task,
                          Channel channel,
                          @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag) {
        commonTaskInfoService.invoke(channel, deliveryTag, task, storageBillImportHandler);
    }
}

