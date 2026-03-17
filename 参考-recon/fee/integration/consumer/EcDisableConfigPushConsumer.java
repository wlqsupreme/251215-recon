package org.bsq.tms.fee.integration.consumer;

import com.rabbitmq.client.Channel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.common.service.IPushDataRecordService;
import org.bsq.tms.fee.integration.consumer.handler.EcPushPrcDisableConfigHandler;
import org.springframework.amqp.rabbit.annotation.Exchange;
import org.springframework.amqp.rabbit.annotation.Queue;
import org.springframework.amqp.rabbit.annotation.QueueBinding;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.support.AmqpHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class EcDisableConfigPushConsumer {


    private final IPushDataRecordService pushDataRecordService;

    private final EcPushPrcDisableConfigHandler ecPushPrcDisableConfigHandler;

    /**
     * 监听渠道承运商导入消息
     * <p>
     * 注意：exchange和routingKey必须与Controller中设置的一致
     *
     * @param id MQ消息内容
     * @param channel RabbitMQ channel
     * @param deliveryTag deliveryTag
     */
    @RabbitListener(bindings = @QueueBinding(
            value = @Queue(value = MQConstants.PUSH_EC_DISABLE_CONFIG_PUSH_QUEUE, durable = "true"),
            exchange = @Exchange(value = MQConstants.EXCHANGE),
            key = MQConstants.PUSH_EC_DISABLE_CONFIG_PUSH_ROUTING_KEY
    ))
    public void onMessage(@Payload Long id,
                          Channel channel,
                          @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag) {
        pushDataRecordService.invoke(channel, deliveryTag, id, ecPushPrcDisableConfigHandler);
    }
}
