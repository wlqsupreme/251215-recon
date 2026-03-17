package org.bsq.tms.fee.integration.consumer;

import com.rabbitmq.client.Channel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.common.service.ICommonTaskInfoService;
import org.bsq.tms.common.task.entity.CommonTaskInfo;
import org.bsq.tms.fee.integration.consumer.handler.TobPriceCardImportHandler;
import org.springframework.amqp.rabbit.annotation.Exchange;
import org.springframework.amqp.rabbit.annotation.Queue;
import org.springframework.amqp.rabbit.annotation.QueueBinding;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.support.AmqpHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

/**
 * ToB价卡导入MQ消费者
 * <p>
 * 负责异步处理Excel文件导入，包括：
 * 1. 读取并解析Excel数据
 * 2. 校验数据（重复性、区间交叉、断层、字段校验）
 * 3. 批量保存数据到数据库
 * 4. 生成错误文件（如有失败数据）
 * 5. 更新任务状态（全部成功/部分成功/全部失败）
 *
 * @author TMS Team
 * @since 2025-10-21
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class TobPriceCardImportConsumer {

    private final TobPriceCardImportHandler tobPriceCardImportHandler;

    private final ICommonTaskInfoService commonTaskInfoService;

    /**
     * 监听批量导入ToB价卡费用项消息
     * <p>
     * 注意：exchange和routingKey必须与Controller中设置的一致
     *
     * @param task        MQ消息内容
     * @param channel     RabbitMQ channel
     * @param deliveryTag deliveryTag
     */
    @RabbitListener(bindings = @QueueBinding(
            value = @Queue(value = MQConstants.TOB_PRICE_CARD_IMPORT_QUEUE, durable = "true"),
            exchange = @Exchange(value = MQConstants.EXCHANGE),
            key = MQConstants.TOB_PRICE_CARD_ROUTING_KEY
    ))
    public void onMessage(@Payload CommonTaskInfo task,
                          Channel channel,
                          @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag) {
        commonTaskInfoService.invoke(channel, deliveryTag, task, tobPriceCardImportHandler);
    }
}

