package org.bsq.tms.fee.modules.accrual.domain.dto;

import lombok.Data;
import org.bsq.tms.fee.modules.accrual.enums.SourceTypeEnum;
import org.bsq.tms.fee.modules.accrual.enums.TriggerModeEnum;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

/**
 * 计提任务上下文
 * 贯穿整个计提流程的核心数据对象
 */
@Data
public class AccrualTaskContext implements Serializable {

    /**
     * 任务ID
     */
    private String taskId;

    /**
     * 触发模式
     */
    private TriggerModeEnum triggerMode;

    /**
     * 数据来源类型
     */
    private SourceTypeEnum sourceType;

    /**
     * 计费日期（开始）
     */
    private LocalDate billingDateStart;

    /**
     * 计费日期（结束）
     */
    private LocalDate billingDateEnd;

    /**
     * 仓库编码（可选，用于单仓库计提）
     */
    private String warehouseCode;

    private String businessCodes;

    /**
     * 服务商编码（可选）
     */
    private String serviceProvider;

    /**
     * 操作人（手动触发时）
     */
    private String operator;

    /**
     * 业务单号列表（用于补录或重跑指定单号）
     */
    private java.util.List<String> bizDocNos;

    /**
     * 是否重跑任务
     */
    private Boolean isRetry;

    /**
     * 原任务ID（重跑时关联）
     */
    private String originTaskId;

    /**
     * 扩展参数
     */
    private Map<String, Object> extParams = new HashMap<>();

    /**
     * 任务开始时间
     */
    private java.time.LocalDateTime startedAt;

    /**
     * 追踪ID（用于日志追踪）
     */
    private String traceId;
}

