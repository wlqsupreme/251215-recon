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
import org.bsq.tms.fee.job.dto.JobConditionParam;
import org.bsq.tms.fee.integration.consumer.MQConstants;
import org.bsq.tms.fee.modules.reconciliation.domain.dto.ReconTaskMessage;
import org.bsq.tms.fee.modules.storage.domain.entity.StorageBillWide;
import org.bsq.tms.fee.modules.storage.mapper.StorageBillWideMapper;
import org.jeecg.bestqi.UserContext;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 账单对账兜底定时任务
 * <p>
 * 扫描 storage_bill_wide 表中待对账的记录（reconciled_flag=0），
 * 分批发送MQ消息触发对账
 *
 * @author TMS Team
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ReconBillReconcileJob {

    private final StorageBillWideMapper storageBillWideMapper;
    private final RabbitTemplate rabbitTemplate;

    /**
     * 批次大小：每批处理的记录数
     */
    private static final int BATCH_SIZE = 100;

    /**
     * 账单对账兜底任务
     * <p>
     * 分批扫描待对账记录，分批发送MQ消息
     *
     * @param param 任务参数（可选，支持JSON格式的条件参数）
     * @return 执行结果
     */
    @XxlJob("reconBillReconcileJob")
    public ReturnT<String> execute(String param) {
        XxlJobLogger.log("开始执行账单对账兜底任务，参数：{}", param);
        UserContext.setCurrentUserId(UserContext.SYSTEM);

        try {
            // 解析参数条件
            JobConditionParam conditionParam = parseConditionParam(param);
            
            int batchCount = processBillBatches(conditionParam);
            XxlJobLogger.log("账单对账处理完成 | 批次数量: {}", batchCount);

            if (batchCount == 0) {
                XxlJobLogger.log("无待对账记录，无需发送MQ消息");
            }

            return ReturnT.SUCCESS;
        } catch (Exception e) {
            log.error("账单对账兜底任务执行失败", e);
            XxlJobLogger.log("账单对账兜底任务执行失败: {}", e.getMessage());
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
            if (param != null && (param.getIds() != null || param.getStartTime() != null || 
                param.getInvoiceNos() != null)) {
                return param;
            }
        } catch (Exception e) {
            // 如果不是JSON格式，返回null
            log.debug("参数不是JSON格式: {}", json);
        }
        
        return null;
    }

    /**
     * 分批处理账单记录
     *
     * @param conditionParam 条件参数（可选）
     * @return 处理的批次数量
     */
    private int processBillBatches(JobConditionParam conditionParam) {
        int batchCount = 0;
        int offset = 0;

        while (true) {
            // 分批查询账单ID列表
            LambdaQueryWrapper<StorageBillWide> billWrapper = new LambdaQueryWrapper<>();
            billWrapper.eq(StorageBillWide::getReconciledFlag, 0)
                    .eq(StorageBillWide::getArchiveStatus, 0)
                    .select(StorageBillWide::getId)
                    .orderByAsc(StorageBillWide::getId);

            // 应用条件参数
            if (conditionParam != null) {
                // IDs条件
                if (CollUtil.isNotEmpty(conditionParam.getIds())) {
                    billWrapper.in(StorageBillWide::getId, conditionParam.getIds());
                }
                
                // 时间区间条件（按创建时间）
                if (StringUtils.isNotBlank(conditionParam.getStartTime())) {
                    try {
                        Date startDate = parseDate(conditionParam.getStartTime());
                        billWrapper.ge(StorageBillWide::getCreatedTime, startDate);
                    } catch (Exception e) {
                        log.warn("解析开始时间失败: {}", conditionParam.getStartTime(), e);
                    }
                }
                if (StringUtils.isNotBlank(conditionParam.getEndTime())) {
                    try {
                        Date endDate = parseDate(conditionParam.getEndTime());
                        // 结束时间需要包含当天，所以加一天
                        billWrapper.le(StorageBillWide::getCreatedTime, endDate);
                    } catch (Exception e) {
                        log.warn("解析结束时间失败: {}", conditionParam.getEndTime(), e);
                    }
                }
                
                // 发票号条件
                if (CollUtil.isNotEmpty(conditionParam.getInvoiceNos())) {
                    billWrapper.in(StorageBillWide::getInvoiceNo, conditionParam.getInvoiceNos());
                }
            }

            billWrapper.last("LIMIT " + BATCH_SIZE + " OFFSET " + offset);
            
            List<StorageBillWide> bills = storageBillWideMapper.selectList(billWrapper);
            
            if (CollUtil.isEmpty(bills)) {
                break;
            }

            // 提取账单ID列表
            List<Long> billIds = bills.stream()
                    .map(StorageBillWide::getId)
                    .collect(Collectors.toList());

            // 发送MQ消息
            sendReconMessage(billIds, conditionParam);
            batchCount++;
            XxlJobLogger.log("已发送账单对账MQ消息 | 批次: {}, 记录数: {}", batchCount, billIds.size());

            // 如果查询结果少于批次大小，说明已经是最后一批
            if (bills.size() < BATCH_SIZE) {
                break;
            }

            offset += BATCH_SIZE;
        }

        return batchCount;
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
     * 发送账单对账任务MQ消息
     *
     * @param billIds 账单ID列表
     * @param conditionParam 条件参数（可选），如果有参数条件则强制刷新对账
     */
    private void sendReconMessage(List<Long> billIds, JobConditionParam conditionParam) {
        try {
            // 如果有参数条件，则强制刷新对账
            boolean forceRefresh = hasAnyCondition(conditionParam);
            ReconTaskMessage message = ReconTaskMessage.builder()
                    .billIds(billIds)
                    .forceRefresh(forceRefresh)
                    .build();
            rabbitTemplate.convertAndSend(MQConstants.EXCHANGE, MQConstants.RECON_BILL_TRIGGER_ROUTING_KEY, message);
            log.info("账单对账任务MQ消息发送成功 | billIds={}, forceRefresh={}", billIds.size(), forceRefresh);
        } catch (Exception ex) {
            log.error("账单对账任务MQ消息发送失败 | billIds={}", billIds, ex);
            throw ex;
        }
    }
    
    /**
     * 检查参数对象是否有任何条件
     *
     * @param conditionParam 条件参数
     * @return 如果有任何条件返回true，否则返回false
     */
    private boolean hasAnyCondition(JobConditionParam conditionParam) {
        if (conditionParam == null) {
            return false;
        }
        return CollUtil.isNotEmpty(conditionParam.getIds()) ||
               StringUtils.isNotBlank(conditionParam.getStartTime()) ||
               StringUtils.isNotBlank(conditionParam.getEndTime()) ||
               CollUtil.isNotEmpty(conditionParam.getInvoiceNos());
    }
}

