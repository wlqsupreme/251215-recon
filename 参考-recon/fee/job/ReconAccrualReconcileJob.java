package org.bsq.tms.fee.job;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson.JSON;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xxl.job.core.biz.model.ReturnT;
import com.xxl.job.core.handler.annotation.XxlJob;
import com.xxl.job.core.log.XxlJobLogger;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.bsq.tms.fee.integration.consumer.MQConstants;
import org.bsq.tms.fee.job.dto.JobConditionParam;
import org.bsq.tms.fee.modules.accrual.domain.entity.FeeAccrualDetail;
import org.bsq.tms.fee.modules.accrual.domain.entity.FeeAccrualSnapshot;
import org.bsq.tms.fee.modules.accrual.mapper.FeeAccrualDetailMapper;
import org.bsq.tms.fee.modules.accrual.mapper.FeeAccrualSnapshotMapper;
import org.bsq.tms.fee.modules.reconciliation.domain.dto.ReconTaskMessage;
import org.jeecg.bestqi.UserContext;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Date;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 计提对账兜底定时任务
 * <p>
 * 扫描 fee_accrual_snapshot 表中待对账的记录（reconciled_flag=0），
 * 分批发送MQ消息触发对账
 *
 * @author TMS Team
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ReconAccrualReconcileJob {

    private final FeeAccrualSnapshotMapper feeAccrualSnapshotMapper;
    private final FeeAccrualDetailMapper feeAccrualDetailMapper;
    private final RabbitTemplate rabbitTemplate;

    /**
     * 批次大小：每批处理的记录数
     */
    private static final int BATCH_SIZE = 100;

    /**
     * 计提对账兜底任务
     * <p>
     * 分批扫描待对账记录，分批发送MQ消息
     *
     * @param param 任务参数（可选，支持JSON格式的条件参数）
     * @return 执行结果
     */
    @XxlJob("reconAccrualReconcileJob")
    public ReturnT<String> execute(String param) {
        XxlJobLogger.log("开始执行计提对账兜底任务，参数：{}", param);
        UserContext.setCurrentUserId(UserContext.SYSTEM);

        try {
            // 解析参数条件
            JobConditionParam conditionParam = parseConditionParam(param);
            
            int batchCount = processAccrualBatches(conditionParam);
            XxlJobLogger.log("计提对账处理完成 | 批次数量: {}", batchCount);

            if (batchCount == 0) {
                XxlJobLogger.log("无待对账记录，无需发送MQ消息");
            }

            return ReturnT.SUCCESS;
        } catch (Exception e) {
            log.error("计提对账兜底任务执行失败", e);
            XxlJobLogger.log("计提对账兜底任务执行失败: {}", e.getMessage());
            return ReturnT.FAIL;
        } finally {
            UserContext.clear();
        }
    }

    /**
     * 解析参数条件对象
     *
     * @param json 参数字符串（JSON格式）
     * @return 参数条件对象，如果解析失败或为空则返回null
     */
    private JobConditionParam parseConditionParam(String json) {
        if (StrUtil.isBlank(json)) {
            return null;
        }
        
        try {
            // 尝试解析为JSON对象
            JobConditionParam param = JSON.parseObject(json, JobConditionParam.class);
            if (param != null && hasAnyCondition(param)) {
                return param;
            }
        } catch (Exception e) {
            // 如果不是JSON格式，返回null
            log.debug("参数不是JSON格式: {}", json);
        }
        
        return null;
    }

    /**
     * 检查参数对象是否有任何条件
     */
    private boolean hasAnyCondition(JobConditionParam param) {
        return param.getIds() != null || 
               CollUtil.isNotEmpty(param.getSnapshotIds()) ||
               StringUtils.isNotBlank(param.getStartTime()) || 
               StringUtils.isNotBlank(param.getEndTime()) ||
               CollUtil.isNotEmpty(param.getBusinessCode()) ||
               StringUtils.isNotBlank(param.getBillingDateStart()) ||
               StringUtils.isNotBlank(param.getBillingDateEnd()) ||
               StringUtils.isNotBlank(param.getServiceProvider()) ||
               StringUtils.isNotBlank(param.getWarehouseCode()) ||
               CollUtil.isNotEmpty(param.getOverseasOrderNos()) ||
               CollUtil.isNotEmpty(param.getPlatformOrderNos());
    }

    /**
     * 分批处理计提快照记录
     *
     * @param conditionParam 条件参数（可选）
     * @return 处理的批次数量
     */
    private int processAccrualBatches(JobConditionParam conditionParam) {
        // 如果条件中包含 FeeAccrualDetail 的条件，先查询符合条件的 snapshotId 列表
        Set<Long> detailFilteredSnapshotIds = null;
        if (conditionParam != null && hasDetailConditions(conditionParam)) {
            detailFilteredSnapshotIds = querySnapshotIdsByDetailConditions(conditionParam);
            if (CollUtil.isEmpty(detailFilteredSnapshotIds)) {
                XxlJobLogger.log("根据明细条件未查询到符合条件的快照记录");
                return 0;
            }
            XxlJobLogger.log("根据明细条件查询到 {} 个快照ID", detailFilteredSnapshotIds.size());
        }

        int batchCount = 0;
        int offset = 0;

        while (true) {
            // 分批查询快照ID列表
            LambdaQueryWrapper<FeeAccrualSnapshot> accrualWrapper = new LambdaQueryWrapper<>();
            accrualWrapper.eq(FeeAccrualSnapshot::getReconciledFlag, 0)
                    .eq(FeeAccrualSnapshot::getArchiveStatus, 0)
                    .select(FeeAccrualSnapshot::getId)
                    .orderByAsc(FeeAccrualSnapshot::getId);

            // 应用条件参数
            if (conditionParam != null) {
                // IDs条件：合并 ids 和 snapshotIds
                if (CollUtil.isNotEmpty(conditionParam.getIds()) || CollUtil.isNotEmpty(conditionParam.getSnapshotIds())) {
                    List<Long> allSnapshotIds = CollUtil.newArrayList();
                    if (CollUtil.isNotEmpty(conditionParam.getIds())) {
                        allSnapshotIds.addAll(conditionParam.getIds());
                    }
                    if (CollUtil.isNotEmpty(conditionParam.getSnapshotIds())) {
                        allSnapshotIds.addAll(conditionParam.getSnapshotIds());
                    }
                    // 去重
                    allSnapshotIds = allSnapshotIds.stream().distinct().collect(Collectors.toList());
                    accrualWrapper.in(FeeAccrualSnapshot::getId, allSnapshotIds);
                }
                
                // 时间区间条件（按创建时间）
                if (StringUtils.isNotBlank(conditionParam.getStartTime())) {
                    try {
                        Date startDate = parseDate(conditionParam.getStartTime());
                        accrualWrapper.ge(FeeAccrualSnapshot::getCreatedTime, startDate);
                    } catch (Exception e) {
                        log.warn("解析开始时间失败: {}", conditionParam.getStartTime(), e);
                    }
                }
                if (StringUtils.isNotBlank(conditionParam.getEndTime())) {
                    try {
                        Date endDate = parseDate(conditionParam.getEndTime());
                        accrualWrapper.le(FeeAccrualSnapshot::getCreatedTime, endDate);
                    } catch (Exception e) {
                        log.warn("解析结束时间失败: {}", conditionParam.getEndTime(), e);
                    }
                }
                
                // 业务单号条件
                if (CollUtil.isNotEmpty(conditionParam.getBusinessCode())) {
                    accrualWrapper.in(FeeAccrualSnapshot::getBusinessCode, conditionParam.getBusinessCode());
                }
            }

            // 如果有明细条件过滤的 snapshotId 列表，应用该过滤
            if (detailFilteredSnapshotIds != null) {
                accrualWrapper.in(FeeAccrualSnapshot::getId, detailFilteredSnapshotIds);
            }

            accrualWrapper.last("LIMIT " + BATCH_SIZE + " OFFSET " + offset);
            
            List<FeeAccrualSnapshot> snapshots = feeAccrualSnapshotMapper.selectList(accrualWrapper);
            
            if (CollUtil.isEmpty(snapshots)) {
                break;
            }

            // 提取快照ID列表
            List<Long> snapshotIds = snapshots.stream()
                    .map(FeeAccrualSnapshot::getId)
                    .collect(Collectors.toList());

            // 发送MQ消息
            sendReconMessage(snapshotIds, conditionParam);
            batchCount++;
            XxlJobLogger.log("已发送计提对账MQ消息 | 批次: {}, 记录数: {}", batchCount, snapshotIds.size());

            // 如果查询结果少于批次大小，说明已经是最后一批
            if (snapshots.size() < BATCH_SIZE) {
                break;
            }

            offset += BATCH_SIZE;
        }

        return batchCount;
    }

    /**
     * 检查是否有 FeeAccrualDetail 相关的条件
     */
    private boolean hasDetailConditions(JobConditionParam conditionParam) {
        return StringUtils.isNotBlank(conditionParam.getBillingDateStart()) ||
               StringUtils.isNotBlank(conditionParam.getBillingDateEnd()) ||
               StringUtils.isNotBlank(conditionParam.getServiceProvider()) ||
               StringUtils.isNotBlank(conditionParam.getWarehouseCode()) ||
               CollUtil.isNotEmpty(conditionParam.getOverseasOrderNos()) ||
               CollUtil.isNotEmpty(conditionParam.getPlatformOrderNos());
    }

    /**
     * 根据 FeeAccrualDetail 的条件查询符合条件的 snapshotId 列表
     */
    private Set<Long> querySnapshotIdsByDetailConditions(JobConditionParam conditionParam) {
        LambdaQueryWrapper<FeeAccrualDetail> detailWrapper = new LambdaQueryWrapper<>();
        detailWrapper.select(FeeAccrualDetail::getSnapshotId);

        // billingDate 区间条件
        if (StringUtils.isNotBlank(conditionParam.getBillingDateStart())) {
            try {
                LocalDate startDate = parseLocalDate(conditionParam.getBillingDateStart());
                detailWrapper.ge(FeeAccrualDetail::getBillingDate, startDate);
            } catch (Exception e) {
                log.warn("解析计费开始日期失败: {}", conditionParam.getBillingDateStart(), e);
            }
        }
        if (StringUtils.isNotBlank(conditionParam.getBillingDateEnd())) {
            try {
                LocalDate endDate = parseLocalDate(conditionParam.getBillingDateEnd());
                detailWrapper.le(FeeAccrualDetail::getBillingDate, endDate);
            } catch (Exception e) {
                log.warn("解析计费结束日期失败: {}", conditionParam.getBillingDateEnd(), e);
            }
        }

        // serviceProvider 条件
        if (StringUtils.isNotBlank(conditionParam.getServiceProvider())) {
            detailWrapper.eq(FeeAccrualDetail::getServiceProvider, conditionParam.getServiceProvider());
        }

        // warehouseCode 条件
        if (StringUtils.isNotBlank(conditionParam.getWarehouseCode())) {
            detailWrapper.eq(FeeAccrualDetail::getWarehouseCode, conditionParam.getWarehouseCode());
        }

        // overseasOrderNo 列表条件
        if (CollUtil.isNotEmpty(conditionParam.getOverseasOrderNos())) {
            detailWrapper.in(FeeAccrualDetail::getOverseasOrderNo, conditionParam.getOverseasOrderNos());
        }

        // platformOrderNo 列表条件
        if (CollUtil.isNotEmpty(conditionParam.getPlatformOrderNos())) {
            detailWrapper.in(FeeAccrualDetail::getPlatformOrderNo, conditionParam.getPlatformOrderNos());
        }

        // 查询明细，获取去重后的 snapshotId 列表
        List<FeeAccrualDetail> details = feeAccrualDetailMapper.selectList(detailWrapper);
        return details.stream()
                .map(FeeAccrualDetail::getSnapshotId)
                .filter(id -> id != null)
                .collect(Collectors.toSet());
    }

    /**
     * 解析 LocalDate 字符串
     *
     * @param dateStr 日期字符串，格式：yyyy-MM-dd
     * @return LocalDate对象
     */
    private LocalDate parseLocalDate(String dateStr) throws DateTimeParseException {
        if (StrUtil.isBlank(dateStr)) {
            return null;
        }
        return LocalDate.parse(dateStr, DateTimeFormatter.ISO_LOCAL_DATE);
    }

    /**
     * 解析日期字符串
     *
     * @param dateStr 日期字符串，支持格式：yyyy-MM-dd 或 yyyy-MM-dd HH:mm:ss
     * @return Date对象
     */
    private Date parseDate(String dateStr) throws Exception {
        if (StrUtil.isBlank(dateStr)) {
            return null;
        }
        
        String[] patterns = {"yyyy-MM-dd HH:mm:ss", "yyyy-MM-dd", "yyyy/MM/dd HH:mm:ss", "yyyy/MM/dd"};
        for (String pattern : patterns) {
            try {
                SimpleDateFormat sdf = new SimpleDateFormat(pattern);
                return sdf.parse(dateStr);
            } catch (Exception e) {
                // 继续尝试下一个格式
            }
        }
        
        throw new Exception("无法解析日期格式: " + dateStr);
    }

    /**
     * 发送计提对账任务MQ消息
     *
     * @param snapshotIds 快照ID列表
     * @param conditionParam 条件参数（可选），如果有参数条件则强制刷新对账
     */
    private void sendReconMessage(List<Long> snapshotIds, JobConditionParam conditionParam) {
        try {
            // 如果有参数条件，则强制刷新对账；否则默认也强制刷新（计提触发时默认强制刷新对账）
            boolean forceRefresh = conditionParam != null && hasAnyCondition(conditionParam) 
                    ? true 
                    : true; // 计提触发时默认强制刷新对账
            ReconTaskMessage message = ReconTaskMessage.builder()
                    .snapshotIds(snapshotIds)
                    .forceRefresh(forceRefresh)
                    .billTriggered(false) // 明确标识为计提触发（定时任务）
                    .build();
            rabbitTemplate.convertAndSend(MQConstants.EXCHANGE, MQConstants.RECON_ACCRUAL_TRIGGER_ROUTING_KEY, message);
            log.info("计提对账任务MQ消息发送成功 | snapshotIds={}, forceRefresh={}", snapshotIds.size(), forceRefresh);
        } catch (Exception ex) {
            log.error("计提对账任务MQ消息发送失败 | snapshotIds={}", snapshotIds, ex);
            throw ex;
        }
    }
}

