package org.bsq.tms.fee.job.dto;

import lombok.Data;

import java.util.List;

/**
 * Job参数条件对象
 * 用于支持按条件过滤处理的数据
 *
 * @author TMS Team
 */
@Data
public class JobConditionParam {

    /**
     * ID列表（可选）
     * 对于计提任务：是计提快照ID
     * 对于账单对账任务：是账单ID
     */
    private List<Long> ids;

    /**
     * 快照ID列表（可选）
     * 用于计提对账任务，指定要处理的快照ID列表
     * 如果同时提供了 ids 和 snapshotIds，会合并两者
     */
    private List<Long> snapshotIds;

    /**
     * 时间区间开始时间（可选）
     * 格式：yyyy-MM-dd 或 yyyy-MM-dd HH:mm:ss
     * 用于按创建时间过滤
     */
    private String startTime;

    /**
     * 时间区间结束时间（可选）
     * 格式：yyyy-MM-dd 或 yyyy-MM-dd HH:mm:ss
     * 用于按创建时间过滤
     */
    private String endTime;

    /**
     * 发票号列表（可选）账单使用的
     */
    private List<String> invoiceNos;

    /**
     * 业务单号列表（可选）
     * 用于按 FeeAccrualSnapshot 的 businessCode 过滤
     */
    private List<String> businessCode;

    /**
     * 计费日期开始时间（可选）
     * 格式：yyyy-MM-dd
     * 用于按 FeeAccrualDetail 的 billingDate 过滤
     */
    private String billingDateStart;

    /**
     * 计费日期结束时间（可选）
     * 格式：yyyy-MM-dd
     * 用于按 FeeAccrualDetail 的 billingDate 过滤
     */
    private String billingDateEnd;

    /**
     * 服务商（可选）
     * 用于按 FeeAccrualDetail 的 serviceProvider 过滤
     */
    private String serviceProvider;

    /**
     * 仓库编码（可选）
     * 用于按 FeeAccrualDetail 的 warehouseCode 过滤
     */
    private String warehouseCode;

    /**
     * 海外仓订单号列表（可选）
     * 用于按 FeeAccrualDetail 的 overseasOrderNo 过滤
     */
    private List<String> overseasOrderNos;

    /**
     * 平台订单号列表（可选）
     * 用于按 FeeAccrualDetail 的 platformOrderNo 过滤
     */
    private List<String> platformOrderNos;
}

