package org.bsq.tms.fee.integration.consumer;

import com.rabbitmq.client.Channel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.common.service.ICommonTaskInfoService;
import org.bsq.tms.common.task.entity.CommonTaskInfo;
import org.bsq.tms.fee.integration.consumer.handler.OrderPriceAnalysisExportHandler;
import org.springframework.amqp.rabbit.annotation.Exchange;
import org.springframework.amqp.rabbit.annotation.Queue;
import org.springframework.amqp.rabbit.annotation.QueueBinding;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.support.AmqpHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

/**
 * 订单价格分析导出消费者
 *
 * @author tms
 * @since 2025-11-19
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OrderPriceAnalysisExportConsumer {

    private final ICommonTaskInfoService commonTaskInfoService;
    private final OrderPriceAnalysisExportHandler handler;

    /**
     * 监听订单价格分析导出消息
     *
     * @param task        MQ消息内容
     * @param channel     RabbitMQ channel
     * @param deliveryTag deliveryTag
     */
    @RabbitListener(bindings = @QueueBinding(
            value = @Queue(value = MQConstants.ORDER_PRICE_ANALYSIS_EXPORT_QUEUE, durable = "true"),
            exchange = @Exchange(value = MQConstants.EXCHANGE),
            key = MQConstants.ORDER_PRICE_ANALYSIS_EXPORT_ROUTING_KEY
    ))
    public void onMessage(@Payload CommonTaskInfo task,
                          Channel channel,
                          @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag) {
        log.info("接收到订单价格分析导出消息: taskId={}", task.getId());
        commonTaskInfoService.invoke(channel, deliveryTag, task, handler);
    }
}

