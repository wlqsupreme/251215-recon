package org.bsq.tms.fee.integration.consumer;

import com.rabbitmq.client.Channel;
import jakarta.annotation.Resource;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.common.service.ICommonTaskInfoService;
import org.bsq.tms.common.task.entity.CommonTaskInfo;
import org.bsq.tms.fee.integration.consumer.handler.TobPriceCardCalculateExportHandler;
import org.bsq.tms.fee.integration.consumer.handler.TobPriceCardExportHandler;
import org.bsq.tms.fee.integration.consumer.handler.WarehousePriceCardExportHandler;
import org.springframework.amqp.core.ExchangeTypes;
import org.springframework.amqp.rabbit.annotation.Exchange;
import org.springframework.amqp.rabbit.annotation.Queue;
import org.springframework.amqp.rabbit.annotation.QueueBinding;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.support.AmqpHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

/**
 * 价卡导出MQ消费者
 * <p>
 * 负责异步处理价卡导出任务，包括：
 * 1. 仓库价卡详情导出
 * 2. ToB尾程价卡详情导出
 * 3. 生成Excel文件并上传到OSS
 * 4. 更新任务状态
 *
 * @author TMS Team
 * @since 2025-10-21
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PriceCardExportConsumer {
    @Resource
    private WarehousePriceCardExportHandler warehousePriceCardExportHandler;
    @Resource
    private TobPriceCardExportHandler tobPriceCardExportHandler;
    @Resource
    private ICommonTaskInfoService commonTaskInfoService;
    @Resource
    private TobPriceCardCalculateExportHandler tobPriceCardCalculateExportHandler;

    /**
     * 监听仓库价卡导出消息
     * <p>
     * 注意：exchange和routingKey必须与Controller中设置的一致
     *
     * @param task        MQ消息内容
     * @param channel     RabbitMQ channel
     * @param deliveryTag deliveryTag
     */
    @RabbitListener(bindings = @QueueBinding(
            value = @Queue(value = MQConstants.WAREHOUSE_PRICE_CARD_EXPORT_QUEUE, durable = "true"),
            exchange = @Exchange(value = MQConstants.EXCHANGE, type = ExchangeTypes.DIRECT),
            key = MQConstants.WAREHOUSE_PRICE_CARD_EXPORT_ROUTING_KEY
    ))
    public void onWarehouseExportMessage(@Payload CommonTaskInfo task,
                                        Channel channel,
                                        @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag) {
        commonTaskInfoService.invoke(channel, deliveryTag, task, warehousePriceCardExportHandler);
    }

    /**
     * 监听ToB尾程价卡导出消息
     * <p>
     * 注意：exchange和routingKey必须与Controller中设置的一致
     *
     * @param task        MQ消息内容
     * @param channel     RabbitMQ channel
     * @param deliveryTag deliveryTag
     */
    @RabbitListener(bindings = @QueueBinding(
            value = @Queue(value = MQConstants.TOB_PRICE_CARD_EXPORT_QUEUE, durable = "true"),
            exchange = @Exchange(value = MQConstants.EXCHANGE, type = ExchangeTypes.DIRECT),
            key = MQConstants.TOB_PRICE_CARD_EXPORT_ROUTING_KEY
    ))
    public void onTobExportMessage(@Payload CommonTaskInfo task,
                                  Channel channel,
                                  @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag) {
        commonTaskInfoService.invoke(channel, deliveryTag, task, tobPriceCardExportHandler);
    }

    /**
     * 监听ToB尾程价卡试算结果导出消息
     * <p>
     * 注意：exchange和routingKey必须与Controller中设置的一致
     *
     * @param task        MQ消息内容
     * @param channel     RabbitMQ channel
     * @param deliveryTag deliveryTag
     */
    @RabbitListener(bindings = @QueueBinding(
            value = @Queue(value = MQConstants.TOB_PRICE_CARD_CALCULATE_EXPORT_QUEUE, durable = "true"),
            exchange = @Exchange(value = MQConstants.EXCHANGE, type = ExchangeTypes.DIRECT),
            key = MQConstants.TOB_PRICE_CARD_EXPORT_CALCULATE_ROUTING_KEY
    ))
    public void onTobCalculateExportMessage(@Payload CommonTaskInfo task,
                                   Channel channel,
                                   @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag) {
        commonTaskInfoService.invoke(channel, deliveryTag, task, tobPriceCardCalculateExportHandler);
    }
}
