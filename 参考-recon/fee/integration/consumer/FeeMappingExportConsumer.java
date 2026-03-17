package org.bsq.tms.fee.integration.consumer;

import com.rabbitmq.client.Channel;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.common.service.ICommonTaskInfoService;
import org.bsq.tms.common.task.entity.CommonTaskInfo;
import org.bsq.tms.fee.integration.consumer.handler.FeeMappingExportHandler;
import org.springframework.amqp.rabbit.annotation.Exchange;
import org.springframework.amqp.rabbit.annotation.Queue;
import org.springframework.amqp.rabbit.annotation.QueueBinding;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.support.AmqpHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

/**
 * 费用映射导出消费者
 */
@Slf4j
@Component
//@RequiredArgsConstructor
public class FeeMappingExportConsumer {

//    private final ICommonTaskInfoService commonTaskInfoService;
//    private final FeeMappingExportHandler feeMappingExportHandler;

    @Resource
    private ICommonTaskInfoService commonTaskInfoService;
    @Resource
    private FeeMappingExportHandler feeMappingExportHandler;

    @RabbitListener(bindings = @QueueBinding(
            value = @Queue(value = MQConstants.FEE_MAPPING_EXPORT_QUEUE, durable = "true"),
            exchange = @Exchange(value = MQConstants.EXCHANGE),
            key = MQConstants.FEE_MAPPING_EXPORT_ROUTING_KEY
    ))
    public void onMessage(@Payload CommonTaskInfo task,
                          Channel channel,
                          @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag) {
        commonTaskInfoService.invoke(channel, deliveryTag, task, feeMappingExportHandler);
    }
}

