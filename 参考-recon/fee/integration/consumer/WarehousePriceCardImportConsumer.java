package org.bsq.tms.fee.integration.consumer;

import com.rabbitmq.client.Channel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.common.service.ICommonTaskInfoService;
import org.bsq.tms.common.task.entity.CommonTaskInfo;
import org.bsq.tms.fee.integration.consumer.handler.WarehousePriceCardImportHandler;
import org.springframework.amqp.rabbit.annotation.Exchange;
import org.springframework.amqp.rabbit.annotation.Queue;
import org.springframework.amqp.rabbit.annotation.QueueBinding;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.support.AmqpHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

/**
 * 渠道承运商映射导入MQ消费者
 * <p>
 * 负责异步处理Excel文件导入，包括：
 * 1. 预加载渠道和承运商数据到内存
 * 2. 读取并去重Excel数据
 * 3. 校验数据（支持承运商为空、多行重复、多承运商检测）
 * 4. 批量更新数据库（500行一批）
 * 5. 生成错误文件（如有失败数据）
 * 6. 更新任务状态（全部成功/部分成功/全部失败）
 *
 * @author TMS Team
 * @since 2025-10-17
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class WarehousePriceCardImportConsumer {

    private final ICommonTaskInfoService commonTaskInfoService;

    private final WarehousePriceCardImportHandler handler;

    /**
     * 监听批量导入仓库价卡费用项消息
     * <p>
     * 注意：exchange和routingKey必须与Controller中设置的一致
     *
     * @param task        MQ消息内容
     * @param channel     RabbitMQ channel
     * @param deliveryTag deliveryTag
     */
    @RabbitListener(bindings = @QueueBinding(
            value = @Queue(value = MQConstants.WAREHOUSE_PRICE_CARD_IMPORT_QUEUE, durable = "true"),
            exchange = @Exchange(value = MQConstants.EXCHANGE),
            key = MQConstants.WAREHOUSE_PRICE_CARD_ROUTING_KEY
    ))
    public void onMessage(@Payload CommonTaskInfo task,
                          Channel channel,
                          @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag) {
        log.info("接收到批量导入仓库价卡费用项消息: {}", task);
        commonTaskInfoService.invoke(channel, deliveryTag, task, handler);
    }


}

