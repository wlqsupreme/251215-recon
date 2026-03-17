package org.bsq.tms.fee.modules.accrual.core.mq;

/**
 * 消息队列常量
 * 定义计提系统使用的MQ交换机、队列、路由键
 */
public class MQConstants {

    /**
     * 交换机名称
     */
    public static final String ACCRUAL_EXCHANGE = "accrual.exchangeGavin1";

    /**
     * 计提任务队列
     */
    public static final String ACCRUAL_TASK_QUEUE = "accrual.task.queueGavin1";

    /**
     * 计提任务路由键
     */
    public static final String ACCRUAL_TASK_ROUTING_KEY = "accrual.taskGavin1";

    /**
     * 死信交换机
     */
    public static final String ACCRUAL_DLX_EXCHANGE = "accrual.dlx.exchange";

    /**
     * 死信队列
     */
    public static final String ACCRUAL_DLX_QUEUE = "accrual.dlx.queue";

    /**
     * 死信路由键
     */
    public static final String ACCRUAL_DLX_ROUTING_KEY = "accrual.dlx";

    /**
     * 消息TTL（毫秒）- 消息在队列中的最大存活时间
     */
    public static final long MESSAGE_TTL = 7 * 24 * 60 * 60 * 1000L; // 7天

    /**
     * 最大重试次数
     */
    public static final int MAX_RETRY_COUNT = 3;
}

