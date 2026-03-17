package org.bsq.tms.fee.modules.accrual.core.mq;

import com.rabbitmq.client.Channel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.fee.modules.accrual.core.lock.LockManager;
import org.bsq.tms.fee.modules.accrual.schedule.AccrualOrchestrator;
import org.bsq.tms.fee.modules.accrual.domain.dto.AccrualTaskContext;
import org.jeecg.bestqi.UserContext;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.Exchange;
import org.springframework.amqp.rabbit.annotation.Queue;
import org.springframework.amqp.rabbit.annotation.QueueBinding;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.support.AmqpHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * 计提任务Worker
 * 消费消息队列中的计提任务并执行
 * 
 * <p>核心功能：
 * <ul>
 *   <li>监听计提任务队列</li>
 *   <li>获取分布式锁（防止重复执行）</li>
 *   <li>调用编排器执行计提流程</li>
 *   <li>手动确认/拒绝消息</li>
 *   <li>支持消息重试与死信</li>
 * </ul>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AccrualWorker {

    private final AccrualOrchestrator orchestrator;
    private final LockManager lockManager;

    /**
     * 监听计提任务队列
     *
     * @param context      任务上下文
     * @param channel      RabbitMQ通道
     * @param message      消息对象
     * @param deliveryTag  消息投递标签
     */
    @RabbitListener(bindings = @QueueBinding(
            value = @Queue(value = MQConstants.ACCRUAL_TASK_QUEUE, durable = "true"),
            exchange = @Exchange(value = MQConstants.ACCRUAL_EXCHANGE),
            key = MQConstants.ACCRUAL_TASK_ROUTING_KEY
    ), concurrency = "1")
    public void onMessage(@Payload AccrualTaskContext context,
                          Channel channel,
                          Message message,
                          @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag) {
        UserContext.setCurrentUserId(UserContext.SYSTEM);
        String taskId = context.getTaskId();
        log.info("收到计提任务消息: taskId={}, sourceType={}, traceId={}",
                taskId, context.getSourceType().getCode(), context.getTraceId());

        String lockToken = null;
        boolean success = false;

        try {
            // 1. 尝试获取分布式锁
            String lockKey = LockManager.buildTaskLockKey(
                    context.getSourceType().getCode(),
                    context.getBillingDateStart().toString(),
                    context.getWarehouseCode(), "running"
            );
            
            lockToken = lockManager.tryLock(lockKey, 600); // 10分钟超时
            if (lockToken == null) {
                log.warn("获取锁失败，任务可能正在执行中: taskId={}, lockKey={}", taskId, lockKey);
                // 拒绝消息，不重新入队（避免重复执行）
                channel.basicNack(deliveryTag, false, false);
                return;
            }

            // 2. 执行计提任务
            log.info("开始执行计提任务: taskId={}", taskId);
            orchestrator.executeTask(context);
            success = true;
            
            log.info("计提任务执行成功: taskId={}", taskId);

            // 3. 手动确认消息

        } catch (Exception e) {
            log.error("计提任务执行失败: taskId={}", taskId, e);
            throw new RuntimeException("计提任务执行失败" + e.getMessage(), e);
        } finally {
            try {
                channel.basicAck(deliveryTag, false);
            } catch (IOException e) {
                e.printStackTrace();
            }
            // 4. 释放分布式锁
            UserContext.clear();
            if (lockToken != null) {
                String lockKey = LockManager.buildTaskLockKey(
                        context.getSourceType().getCode(),
                        context.getBillingDateStart().toString(),
                        context.getWarehouseCode(),
                        "running"
                );
                lockManager.releaseLock(lockKey, lockToken);
                log.debug("释放锁成功: taskId={}", taskId);
            }
        }
    }

    /**
     * 获取消息的重试次数
     *
     * @param message 消息对象
     * @return 重试次数
     */
    private int getRetryCount(Message message) {
        // 从消息头中获取死信次数（x-death）
        Object xDeath = message.getMessageProperties().getHeaders().get("x-death");
        if (xDeath != null) {
            // x-death是一个List，包含死信记录
            // 这里简化处理，实际应解析List获取count
            return 1;
        }
        return 0;
    }

    /**
     * 监听死信队列
     * 用于记录和处理最终失败的任务
     *
     * @param context 任务上下文
     * @param channel RabbitMQ通道
     * @param deliveryTag 消息投递标签
     */
    /*@RabbitListener(queues = MQConstants.ACCRUAL_DLX_QUEUE)
    public void onDlxMessage(@Payload AccrualTaskContext context,
                             Channel channel,
                             @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag) {
        
        log.error("收到死信消息: taskId={}, sourceType={}, 任务最终失败",
                context.getTaskId(), context.getSourceType().getCode());

        try {
            // TODO: 记录到失败任务表，通知运营人员
            // TODO: 可以实现告警通知（邮件、钉钉等）
            
            // 确认死信消息
            channel.basicAck(deliveryTag, false);
            
        } catch (Exception e) {
            log.error("处理死信消息失败: taskId={}", context.getTaskId(), e);
        }
    }*/
}

