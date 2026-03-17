package org.bsq.tms.fee.integration.consumer;

import com.alibaba.fastjson.JSONObject;
import com.rabbitmq.client.Channel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.fee.modules.reconciliation.domain.dto.ReconTaskMessage;
import org.bsq.tms.fee.modules.reconciliation.processor.ReconExecutorProcessor;
import org.jeecg.bestqi.UserContext;
import org.springframework.amqp.rabbit.annotation.Exchange;
import org.springframework.amqp.rabbit.annotation.Queue;
import org.springframework.amqp.rabbit.annotation.QueueBinding;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.support.AmqpHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

/**
 * 计提对账任务MQ消费者
 * <p>
 * 负责消费计提对账任务消息，通过ReconExecutorProcessor进行任务处理
 *
 * @author TMS Team
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ReconAccrualTaskConsumer {

    private final ReconExecutorProcessor reconExecutorProcessor;

    /**
     * 监听计提对账任务消息
     * <p>
     * 注意：exchange和routingKey必须与发送端设置的一致
     *
     * @param message     对账任务消息
     * @param channel     RabbitMQ channel
     * @param deliveryTag deliveryTag
     */
    @RabbitListener(bindings = @QueueBinding(
            value = @Queue(value = MQConstants.RECON_ACCRUAL_TRIGGER_QUEUE, durable = "true"),
            exchange = @Exchange(value = MQConstants.EXCHANGE),
            key = MQConstants.RECON_ACCRUAL_TRIGGER_ROUTING_KEY
    ))
    public void onMessage(@Payload ReconTaskMessage message,
                          Channel channel,
                          @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag) {
        try {
            UserContext.setCurrentUserId(UserContext.SYSTEM);
            log.info("计提对账任务消息接收 param={}", JSONObject.toJSONString(message));
            
            if (message == null) {
                log.error("计提对账消费者收到空消息，拒绝处理");
                channel.basicNack(deliveryTag, false, false);
                return;
            }
            
            reconExecutorProcessor.processAccrual(message);
            channel.basicAck(deliveryTag, false);
            log.info("计提对账任务消息处理成功");
        } catch (Exception ex) {
            log.error("计提对账任务消息处理失败, message={}", message, ex);
            // 失败记录状态，人工处理；无DLQ重试
            try {
                channel.basicNack(deliveryTag, false, false);
            } catch (Exception nackEx) {
                log.error("计提对账任务消息Nack失败", nackEx);
            }
        } finally {
            UserContext.clear();
        }
    }
}

