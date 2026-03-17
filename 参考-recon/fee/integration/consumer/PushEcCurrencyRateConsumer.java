package org.bsq.tms.fee.integration.consumer;

import com.rabbitmq.client.Channel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.common.service.IPushDataRecordService;
import org.bsq.tms.fee.integration.consumer.handler.EcPushCurrencyRateHandler;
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
public class PushEcCurrencyRateConsumer {


    private final IPushDataRecordService pushDataRecordService;

    private final EcPushCurrencyRateHandler pushCurrencyRateHandler;

    /**
     *
     * <p>
     * 注意：exchange和routingKey必须与Controller中设置的一致
     *
     * @param id MQ消息内容
     * @param channel RabbitMQ channel
     * @param deliveryTag deliveryTag
     */
    @RabbitListener(bindings = @QueueBinding(
            value = @Queue(value = MQConstants.PUSH_EC_CURRENCY_RATE_QUEUE, durable = "true"),
            exchange = @Exchange(value = MQConstants.EXCHANGE),
            key = MQConstants.PUSH_EC_CURRENCY_RATE_ROUTING_KEY
    ))
    public void onMessage(@Payload Long id,
                          Channel channel,
                          @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag) {
        pushDataRecordService.invoke(channel, deliveryTag, id, pushCurrencyRateHandler);
    }
}
