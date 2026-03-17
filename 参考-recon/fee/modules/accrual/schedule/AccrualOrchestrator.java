package org.bsq.tms.fee.modules.accrual.schedule;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.bsq.tms.fee.common.util.SmartStringUtil;
import org.bsq.tms.fee.modules.accrual.core.engine.UnifiedAccrualProcessingEngine;
import org.bsq.tms.fee.modules.accrual.core.mq.MQConstants;
import org.bsq.tms.fee.modules.accrual.core.normalize.DataNormalizer;
import org.bsq.tms.fee.modules.accrual.core.stage.DataStager;
import org.bsq.tms.fee.modules.accrual.domain.dto.AccrualTaskContext;
import org.bsq.tms.fee.modules.accrual.domain.dto.StandardizedRecord;
import org.bsq.tms.fee.modules.accrual.domain.entity.FeeAccrualDetail;
import org.bsq.tms.fee.modules.accrual.domain.entity.FeeAccrualQualityIssue;
import org.bsq.tms.fee.modules.accrual.domain.entity.FeeAccrualTaskLog;
import org.bsq.tms.fee.modules.accrual.domain.entity.FeeWaitingAccrualDetail;
import org.bsq.tms.fee.modules.accrual.enums.IssueTypeEnum;
import org.bsq.tms.fee.modules.accrual.enums.SourceTypeEnum;
import org.bsq.tms.fee.modules.accrual.enums.TaskStatusEnum;
import org.bsq.tms.fee.modules.accrual.mapper.FeeAccrualDetailMapper;
import org.bsq.tms.fee.modules.accrual.mapper.FeeAccrualQualityIssueMapper;
import org.bsq.tms.fee.modules.accrual.mapper.FeeWaitingAccrualDetailMapper;
import org.bsq.tms.fee.modules.accrual.processor.RentAccrualProcessor;
import org.bsq.tms.fee.modules.accrual.service.AccrualSnapshotService;
import org.bsq.tms.fee.modules.accrual.service.IFeeAccrualTaskLogService;
import org.bsq.tms.fee.modules.reconciliation.domain.dto.ReconTaskMessage;
import org.bsq.tms.fee.modules.reconciliation.processor.ReconResultWriter;
import org.bsq.tms.fee.modules.reconciliation.service.ReconTriggerAppService;
import org.bsq.tms.fee.modules.base.domain.entity.BaseCountry;
import org.bsq.tms.fee.modules.base.domain.entity.BaseSystemGoodsModelRelation;
import org.bsq.tms.fee.modules.base.domain.entity.BaseTransportMode;
import org.bsq.tms.fee.modules.base.domain.entity.BaseWarehouse;
import org.bsq.tms.fee.modules.base.mapper.BaseCountryMapper;
import org.bsq.tms.fee.modules.base.mapper.BaseSystemGoodsModelRelationMapper;
import org.bsq.tms.fee.modules.base.mapper.BaseTransportModeMapper;
import org.bsq.tms.fee.modules.base.mapper.BaseWarehouseMapper;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 计提编排器
 * 协调整个计提流程的执行
 * 
 * <p>执行流程：
 * <ol>
 *   <li>数据抽取 - DataStager</li>
 *   <li>字段标准化 - DataNormalizer</li>
 *   <li>费用计算 - CalculationEngine</li>
 *   <li>质量校验 - QualityGuard</li>
 *   <li>结果写入 - ResultWriter</li>
 *   <li>状态更新 - TaskLog</li>
 * </ol>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AccrualOrchestrator {

    private final DataStager dataStager;
    private final DataNormalizer dataNormalizer;
    private final IFeeAccrualTaskLogService taskLogService;
    private final RabbitTemplate rabbitTemplate;
    private final RentAccrualProcessor rentAccrualProcessor;
    private final UnifiedAccrualProcessingEngine unifiedAccrualProcessingEngine;
    private final AccrualSnapshotService snapshotService;
    private final FeeAccrualDetailMapper detailMapper;
    private final FeeWaitingAccrualDetailMapper waitingDetailMapper;
    private final FeeAccrualQualityIssueMapper qualityIssueMapper;
    private final BaseTransportModeMapper transportModeMapper;
    private final BaseWarehouseMapper warehouseMapper;
    private final BaseCountryMapper baseCountryMapper;
    private final BaseSystemGoodsModelRelationMapper baseSystemGoodsModelRelationMapper;
    private final ReconTriggerAppService reconTriggerAppService;
    private final ReconResultWriter reconResultWriter;

    /**
     * 分发任务到消息队列
     *
     * @param context 任务上下文
     */
    public void dispatchTask(AccrualTaskContext context) {
        log.info("分发任务到消息队列: taskId={}, sourceType={}",
                context.getTaskId(), context.getSourceType().getCode());

        try {
            // 发送到RabbitMQ消息队列
            rabbitTemplate.convertAndSend(
                    MQConstants.ACCRUAL_EXCHANGE,
                    MQConstants.ACCRUAL_TASK_ROUTING_KEY,
                    context
            );
            
            log.info("任务消息发送成功: taskId={}", context.getTaskId());
            
        } catch (Exception e) {
            log.error("任务消息发送失败: taskId={}", context.getTaskId(), e);
            throw new RuntimeException("任务消息发送失败: " + e.getMessage(), e);
        }
    }

    /**
     * 每批处理的订单数量（按 business_code + business_type 维度）
     */
    private static final int BATCH_SIZE = 500;

    /**
     * 执行计提任务（完整流程）
     * 
     * <p>优化后的处理流程：
     * <ol>
     *   <li>初始化分批抽取上下文</li>
     *   <li>循环分批处理：每批500单</li>
     *   <li>每批完成后立即存入数据库</li>
     *   <li>所有批次处理完成后更新任务状态</li>
     * </ol>
     *
     * @param context 任务上下文
     */
    public void executeTask(AccrualTaskContext context) {
        log.info("开始执行计提任务: taskId={}, sourceType={}, dateRange={}~{}",
                context.getTaskId(),
                context.getSourceType().getCode(),
                context.getBillingDateStart(),
                context.getBillingDateEnd());

        long startTime = System.currentTimeMillis();

        try {
            // 仓租场景使用专门处理器
            if (context.getSourceType() == SourceTypeEnum.RENT) {
                executeRentAccrualTask(context, startTime);
                return;
            }


            // 初始化分批抽取上下文
            DataStager.BatchExtractContext batchContext = dataStager.initBatchExtractContext(context, BATCH_SIZE);
            int totalOrders = batchContext.getTotalOrders();

            if (totalOrders == 0) {
                log.warn("未抽取到数据，任务结束: taskId={}", context.getTaskId());
                updateTaskStatus(context.getTaskId(), TaskStatusEnum.SUCCESS, "未抽取到数据", 0);
                return;
            }

            log.info("[{}] 开始分批处理，总订单数={}, 每批={}单", context.getTaskId(), totalOrders, BATCH_SIZE);
            // 预先加载基础数据（避免每批重复查询）
            List<BaseTransportMode> baseTransportModes = transportModeMapper.selectList(
                    new QueryWrapper<BaseTransportMode>().eq("status", 1));
            List<BaseWarehouse> baseWarehouses = warehouseMapper.selectList(
                    new QueryWrapper<BaseWarehouse>().eq("is_deleted", 0));
            List<BaseCountry> baseCountries = baseCountryMapper.selectList(
                    new QueryWrapper<BaseCountry>().eq("is_active", 1));
            Map<String, BaseSystemGoodsModelRelation> modelRelationMap = baseSystemGoodsModelRelationMapper.selectList(new LambdaQueryWrapper<>()).stream().collect(Collectors.toMap(e -> SmartStringUtil.getRowUnionKey(e.getSystemSku(), e.getCountry()), Function.identity(), (a, b) -> a));

            // 统计累计数据
            int totalRecordCount = 0;
            int totalSuccessCount = 0;
            int totalFailedCount = 0;
            int totalQualityIssueCount = 0;
            int batchNumber = 0;

            // 循环分批处理
            while (batchContext.isHasMore()) {
                batchNumber++;
                log.info("[{}] ========== 开始处理第 {} 批 ==========", context.getTaskId(), batchNumber);

                // 1. 数据抽取（当前批次）
                log.info("[{}] 批次{} - 步骤1/4: 数据抽取", context.getTaskId(), batchNumber);
                List<Map<String, Object>> rawData = dataStager.extractDataBatch(batchContext);

                if (rawData.isEmpty()) {
                    log.info("[{}] 批次{} - 无数据，继续下一批", context.getTaskId(), batchNumber);
                    continue;
                }

                log.info("[{}] 批次{} - 抽取到 {} 条明细记录", context.getTaskId(), batchNumber, rawData.size());

                // 2. 字段标准化
                log.info("[{}] 批次{} - 步骤2/4: 字段标准化", context.getTaskId(), batchNumber);
                List<StandardizedRecord> standardizedRecords = dataNormalizer.normalize(
                        rawData, context, baseTransportModes, baseWarehouses, modelRelationMap, baseCountries);

                // 3. 费用计算
                log.info("[{}] 批次{} - 步骤3/4: 费用计算", context.getTaskId(), batchNumber);
                List<StandardizedRecord> processedRecords = unifiedAccrualProcessingEngine.batchProcess(standardizedRecords);

                // 4. 质量校验
                List<FeeAccrualQualityIssue> qualityIssues = collectQualityIssues(processedRecords, context);

                // 5. 结果写入（立即存入数据库）
                log.info("[{}] 批次{} - 步骤4/4: 结果写入", context.getTaskId(), batchNumber);

                // 5.1 保存快照主表
                Map<String, List<StandardizedRecord>> snapshotIdToRecords =
                        snapshotService.saveSnapshots(processedRecords, context);

                // 5.2 保存明细记录
                int batchRecordCount = writeProcessedRecordsWithSnapshot(snapshotIdToRecords, context, baseWarehouses);

                // 5.3 保存质量问题
                if (!qualityIssues.isEmpty()) {
                    saveQualityIssues(qualityIssues);
                }

                // 5.4 更新归档状态：将当前批次以外的同 business_code 旧快照标记为待归档
                AccrualSnapshotService.BatchArchiveInfo archiveInfo = 
                        snapshotService.extractBatchArchiveInfo(snapshotIdToRecords);
                int archivedCount = snapshotService.markOldSnapshotsAsArchive(
                        archiveInfo.getBusinessCodes(), 
                        archiveInfo.getSnapshotIds());
                int archivedWaitingCount = snapshotService.markOldWaitingSnapshotsAsArchive(
                        archiveInfo.getWaitingBusinessCodes(),
                        archiveInfo.getWaitingSnapshotIds());
                log.info("[{}] 批次{} - 已计提归档状态更新: 标记待归档记录数={}",
                        context.getTaskId(), batchNumber, archivedCount);
                log.info("[{}] 批次{} - 待计提归档状态更新: 标记待归档记录数={}",
                        context.getTaskId(), batchNumber, archivedWaitingCount);

                // 5.5 触发对账：对新创建的SUCCESS快照触发对账
                if (!archiveInfo.getSnapshotIds().isEmpty()) {
                    try {
                        ReconTaskMessage message = ReconTaskMessage.builder()
                                .snapshotIds(archiveInfo.getSnapshotIds())
                                .forceRefresh(true) // 计提触发时强制刷新对账
                                .billTriggered(false)
                                .build();
                        reconTriggerAppService.triggerAccrualReconciliation(message);
                    } catch (Exception e) {
                        // 触发对账失败不影响主流程，继续执行
                    }
                }

                // 统计当前批次
                long batchSuccessCount = processedRecords.stream()
                        .filter(r -> r.getQualityIssues().isEmpty())
                        .count();
                long batchFailedCount = processedRecords.size() - batchSuccessCount;

                totalRecordCount += batchRecordCount;
                totalSuccessCount += batchSuccessCount;
                totalFailedCount += batchFailedCount;
                totalQualityIssueCount += qualityIssues.size();

                log.info("[{}] 批次{} - 处理完成: 成功={}, 失败={}, 质量问题={}, 写入记录={}",
                        context.getTaskId(), batchNumber, batchSuccessCount, batchFailedCount,
                        qualityIssues.size(), batchRecordCount);
            }

            // 所有批次处理完成，更新任务状态
            TaskStatusEnum finalStatus = determineFinalStatus(totalSuccessCount, totalFailedCount, totalQualityIssueCount);
            String remark = String.format("分批处理完成: 共%d批, 成功%d条, 失败%d条, 质量问题%d个, 写入记录%d条",
                    batchNumber, totalSuccessCount, totalFailedCount, totalQualityIssueCount, totalRecordCount);
            updateTaskStatus(context.getTaskId(), finalStatus, remark, totalRecordCount);

            long duration = System.currentTimeMillis() - startTime;
            log.info("计提任务执行完成: taskId={}, status={}, totalBatches={}, totalRecords={}, duration={}ms",
                    context.getTaskId(), finalStatus.getCode(), batchNumber, totalRecordCount, duration);

        } catch (Exception e) {
            log.error("计提任务执行失败: taskId={}", context.getTaskId(), e);

            String errorMsg = e.getMessage() != null ? e.getMessage() : "未知错误";
            if (errorMsg.length() > 500) {
                errorMsg = errorMsg.substring(0, 500);
            }

            updateTaskStatus(context.getTaskId(), TaskStatusEnum.FAILED, errorMsg, 0);

            // 不抛出异常，避免消息队列重试
        }
    }

    /**
     * 根据统计数据确定最终任务状态
     *
     * @param successCount 成功数量
     * @param failedCount 失败数量
     * @param qualityIssueCount 质量问题数量
     * @return 任务状态
     */
    private TaskStatusEnum determineFinalStatus(long successCount, long failedCount, int qualityIssueCount) {
        if (successCount == 0 && failedCount > 0) {
            return TaskStatusEnum.FAILED;
        }
        if (failedCount > 0 || qualityIssueCount > 0) {
            return TaskStatusEnum.PARTIAL;
        }
        return TaskStatusEnum.SUCCESS;
    }

    /**
     * 执行仓租计提任务（专门处理器）
     */
    private void executeRentAccrualTask(AccrualTaskContext context, long startTime) {
        log.info("使用仓租专门处理器: taskId={}", context.getTaskId());

        RentAccrualProcessor.RentProcessResult processResult = rentAccrualProcessor.processRentAccrual(context);

        // 更新任务状态
        updateTaskStatus(context.getTaskId(), processResult.getStatus(),
                processResult.getRemark(), processResult.getRecordCount());

        long duration = System.currentTimeMillis() - startTime;
        log.info("仓租计提任务执行完成: taskId={}, status={}, recordCount={}, duration={}ms",
                context.getTaskId(), processResult.getStatus().getCode(),
                processResult.getRecordCount(), duration);
    }

    /**
     * 从处理后的记录中收集质量问题
     *
     * @param processedRecords 处理后的标准化记录
     * @param context 任务上下文
     * @return 质量问题列表
     */
    private List<FeeAccrualQualityIssue> collectQualityIssues(List<StandardizedRecord> processedRecords,
                                                               AccrualTaskContext context) {
        List<FeeAccrualQualityIssue> qualityIssues = new ArrayList<>();

        for (StandardizedRecord record : processedRecords) {
            if (record.getQualityIssues() != null && !record.getQualityIssues().isEmpty()) {
                for (String issueDesc : record.getQualityIssues()) {
                    FeeAccrualQualityIssue issue = new FeeAccrualQualityIssue();
                    issue.setTaskId(context.getTaskId());
                    issue.setSourceType(context.getSourceType().getCode());
                    issue.setSourceDocNo(record.getSourceDocNo());
//                    issue.setSourceDetailId(record.getSourceDetailId());
                    issue.setBusinessCode(record.getBusinessCode());
                    issue.setBusinessType(record.getBusinessType());
                    issue.setWarehouseCode(record.getWarehouseCode());
                    issue.setIssueType(determineIssueType(issueDesc));
                    issue.setIssueDescription(issueDesc);
//                    issue.setProcessStatus("PENDING");
                    issue.setCreatedTime(LocalDateTime.now());
                    issue.setUpdatedTime(LocalDateTime.now());
                    
                    qualityIssues.add(issue);
                }
            }
        }

        log.info("收集到质量问题: taskId={}, issueCount={}", context.getTaskId(), qualityIssues.size());
        return qualityIssues;
    }

    /**
     * 根据问题描述确定问题类型
     *
     * @param issueDesc 问题描述
     * @return 问题类型
     */
    private String determineIssueType(String issueDesc) {
        if (issueDesc.contains("参数不完整") || issueDesc.contains("字段缺失")) {
            return IssueTypeEnum.DATA_INCOMPLETE.name();
        } else if (issueDesc.contains("价卡") || issueDesc.contains("计算失败")) {
            return IssueTypeEnum.PRICE_MISSING.name();
        } else if (issueDesc.contains("易仓") || issueDesc.contains("TOB")) {
            return IssueTypeEnum.TAIL_EXCEPTION.name();
        } else if (issueDesc.contains("业务类型")) {
            return "BUSINESS_TYPE_UNKNOWN";
        } else {
            return "OTHER";
        }
    }

    /**
     * 将处理后的记录写入数据库（关联快照ID）
     *
     * @param snapshotIdToRecords 快照ID到记录的映射
     * @param context 任务上下文
     * @return 写入成功的记录数
     */
    private int writeProcessedRecordsWithSnapshot(Map<String, List<StandardizedRecord>> snapshotIdToRecords,
                                                   AccrualTaskContext context, List<BaseWarehouse> baseWarehouses) {
        int insertedCount = 0;

        // 遍历每个快照下的记录
        for (Map.Entry<String, List<StandardizedRecord>> entry : snapshotIdToRecords.entrySet()) {
            String snapshot = entry.getKey();
            String[] split = snapshot.split("-");
            Long snapshotId = Long.parseLong(split[1]);
            List<StandardizedRecord> records = entry.getValue();

            log.debug("保存快照下的明细记录: snapshotId={}, recordCount={}", split[1], records.size());
            if (Objects.equals("finished", split[0])) {
                for (StandardizedRecord record : records) {
                    // 转换为计提记录
                    List<FeeAccrualDetail> accrualRecords = convertToAccrualRecords(record, context);

                    for (FeeAccrualDetail accrualRecord : accrualRecords) {
                        // 关联快照ID
                        baseWarehouses.stream().filter(bw -> Objects.equals(record.getWarehouseCode(), bw.getStoreCode())).findAny().ifPresent(e -> {
                            accrualRecord.setWarehouseCode(e.getWarehouseCode());
                        });
                        accrualRecord.setSnapshotId(snapshotId);

                        try {
                            detailMapper.insert(accrualRecord);
                            insertedCount++;
                        } catch (org.springframework.dao.DuplicateKeyException e) {
                            log.warn("计提记录已存在，跳过: taskId={}, sourceDetailId={}, snapshotId={}",
                                    context.getTaskId(), record.getSourceDetailId(), snapshotId);
                        }
                    }
                }
            } else {
                for (StandardizedRecord record : records) {
                    // 转换为计提记录
                    FeeWaitingAccrualDetail accrualRecord = createWaitingRecord(record, context);
                    // 关联快照ID
                    baseWarehouses.stream().filter(bw -> Objects.equals(record.getWarehouseCode(), bw.getStoreCode())).findAny().ifPresent(e -> {
                        accrualRecord.setWarehouseCode(e.getWarehouseCode());
                    });
                    accrualRecord.setAccrualId(snapshotId);

                    try {
                        waitingDetailMapper.insert(accrualRecord);
                        insertedCount++;
                    } catch (org.springframework.dao.DuplicateKeyException e) {
                        log.warn("计提记录已存在，跳过: taskId={}, sourceDetailId={}, snapshotId={}",
                                context.getTaskId(), record.getSourceDetailId(), snapshotId);
                    }
                }
            }

        }

        log.info("计提记录写入完成: taskId={}, insertedCount={}", context.getTaskId(), insertedCount);
        return insertedCount;
    }

    /**
     * 将标准化记录转换为计提记录
     *
     * @param record 标准化记录
     * @param context 任务上下文
     * @return 计提记录列表
     */
    private List<FeeAccrualDetail> convertToAccrualRecords(StandardizedRecord record, AccrualTaskContext context) {
        List<FeeAccrualDetail> details = new ArrayList<>();
        
        // 检查是否有分摊后的费用
        boolean hasAllocatedFees = false;
        
        // 检查各类分摊费用
        if (record.getExtFields().containsKey("allocatedInboundFee") ||
            record.getExtFields().containsKey("allocatedOutboundFee") ||
            record.getExtFields().containsKey("allocatedTobLogisticsFee") ||
            record.getExtFields().containsKey("allocatedEcangLogisticsFee") ||
            record.getExtFields().containsKey("allocatedEcangFulfillmentFee")) {
            hasAllocatedFees = true;
        }

        // 如果有分摊费用，创建多条计提记录
        if (hasAllocatedFees) {
            details.addAll(createMultipleFeeRecords(record, context));
        } else if (!record.getQualityIssues().isEmpty()) {
            // 如果有质量问题，仍创建记录但标记为异常
            details.add(createQualityIssueRecord(record, context));
        }

        return details;
    }

    /**
     * 创建多条费用记录（按费用类型分别创建）
     *
     * @param record 标准化记录
     * @param context 任务上下文
     * @return 计提记录列表
     */
    private List<FeeAccrualDetail> createMultipleFeeRecords(StandardizedRecord record, AccrualTaskContext context) {
        List<FeeAccrualDetail> details = new ArrayList<>();

        // 入库费
        if (record.getExtFields().containsKey("allocatedInboundFee")) {
            FeeAccrualDetail inboundRecord = createBaseFeeRecord(record, context);
            // 如果StandardizedRecord中没有分类信息，使用默认值
            if (inboundRecord.getFeeTypeLevel1() == null) {
                inboundRecord.setFeeTypeLevel1("入库费");
            }
            if (inboundRecord.getFeeTypeLevel2() == null) {
                inboundRecord.setFeeTypeLevel2("入库费");
            }
            inboundRecord.setAmount((BigDecimal) record.getExtFields().get("allocatedInboundFee"));
            inboundRecord.setUnitPrice((BigDecimal)record.getExtFields().get("unitPrice"));
            details.add(inboundRecord);
        }

        // 出库费
        if (record.getExtFields().containsKey("allocatedOutboundFee")) {
            FeeAccrualDetail outboundRecord = createBaseFeeRecord(record, context);
            // 如果StandardizedRecord中没有分类信息，使用默认值
            if (outboundRecord.getFeeTypeLevel1() == null) {
                outboundRecord.setFeeTypeLevel1("出库费");
            }
            if (outboundRecord.getFeeTypeLevel2() == null) {
                outboundRecord.setFeeTypeLevel2("出库费");
            }
            outboundRecord.setAmount((BigDecimal) record.getExtFields().get("allocatedOutboundFee"));
            outboundRecord.setUnitPrice((BigDecimal)record.getExtFields().get("unitPrice"));
            details.add(outboundRecord);
        }

        // TOB尾程费
        if (record.getExtFields().containsKey("allocatedTobLogisticsFee")) {
            FeeAccrualDetail tobRecord = createBaseFeeRecord(record, context);
            // 如果StandardizedRecord中没有分类信息，使用默认值
            if (tobRecord.getFeeTypeLevel1() == null) {
                tobRecord.setFeeTypeLevel1("尾程费");
            }
            if (tobRecord.getFeeTypeLevel2() == null) {
                tobRecord.setFeeTypeLevel2("尾程费");
            }
            tobRecord.setAmount((BigDecimal) record.getExtFields().get("allocatedTobLogisticsFee"));
            tobRecord.setUnitPrice((BigDecimal)record.getExtFields().get("unitPrice"));
            details.add(tobRecord);
        }

        // 易仓尾程费
        if (record.getExtFields().containsKey("allocatedEcangLogisticsFee")) {
            FeeAccrualDetail ecangLogisticsRecord = createBaseFeeRecord(record, context);
            // 如果StandardizedRecord中没有分类信息，使用默认值
            if (ecangLogisticsRecord.getFeeTypeLevel1() == null) {
                ecangLogisticsRecord.setFeeTypeLevel1("尾程费");
            }
            if (ecangLogisticsRecord.getFeeTypeLevel2() == null) {
                ecangLogisticsRecord.setFeeTypeLevel2("尾程费");
            }
            ecangLogisticsRecord.setAmount((BigDecimal) record.getExtFields().get("allocatedEcangLogisticsFee"));
            ecangLogisticsRecord.setUnitPrice((BigDecimal) record.getExtFields().get("unitPrice"));
            details.add(ecangLogisticsRecord);
        }

        // 易仓履约费
        if (record.getExtFields().containsKey("allocatedEcangFulfillmentFee")) {
            FeeAccrualDetail ecangFulfillmentRecord = createBaseFeeRecord(record, context);
            // 如果StandardizedRecord中没有分类信息，使用默认值
            if (ecangFulfillmentRecord.getFeeTypeLevel1() == null) {
                ecangFulfillmentRecord.setFeeTypeLevel1("易仓履约费");
            }
            if (ecangFulfillmentRecord.getFeeTypeLevel2() == null) {
                ecangFulfillmentRecord.setFeeTypeLevel2((Integer)record.getExtFields().get("feeType") == 1 ? "操作费" : "尾程费");
            }
            ecangFulfillmentRecord.setAmount((BigDecimal) record.getExtFields().get("allocatedEcangFulfillmentFee"));
            ecangFulfillmentRecord.setUnitPrice((BigDecimal)record.getExtFields().get("unitPrice"));
            details.add(ecangFulfillmentRecord);
        }

        return details;
    }

    /**
     * 创建基础费用记录
     *
     * @param record 标准化记录
     * @param context 任务上下文
     * @return 计提记录
     */
    private FeeAccrualDetail createBaseFeeRecord(StandardizedRecord record, AccrualTaskContext context) {
        FeeAccrualDetail accrualRecord = new FeeAccrualDetail();

        // 任务信息
        accrualRecord.setTaskId(context.getTaskId());
        accrualRecord.setSourceType(context.getSourceType().getCode());

        // 源数据信息
        accrualRecord.setSourceDocNo(record.getSourceDocNo());
        accrualRecord.setSourceDetailId(record.getSourceDetailId());
        accrualRecord.setBillingDate(record.getBillingDate());

        // 维度字段
        accrualRecord.setCountry(record.getCountry());
        accrualRecord.setPayCompany(record.getPayCompany());
        accrualRecord.setServiceProvider(record.getServiceProvider());
        accrualRecord.setWarehouseCode(record.getWarehouseCode());
        accrualRecord.setWarehouseName(record.getWarehouseName());
        accrualRecord.setShopCode(record.getShopCode());
        accrualRecord.setChannel(record.getChannelCode());
        // 物流信息
        accrualRecord.setCarrier(record.getCarrier());
        accrualRecord.setTransportMode(record.getTransportName());
        accrualRecord.setTransportChannel(record.getTransportChannel());
        accrualRecord.setLogisticsSupplier(record.getLogisticsSupplier());
        accrualRecord.setTrackingNo(record.getTrackingNo());
        accrualRecord.setIsa(record.getIsa());
        accrualRecord.setFcCode(record.getFcCode());
        accrualRecord.setServiceProvider(record.getServiceProvider());
        accrualRecord.setPayCompany(record.getPayCompany());

        // 单据信息
        accrualRecord.setSystemOutboundNo(record.getSystemOutboundNo());
        accrualRecord.setOverseasOrderNo(record.getOverseasOrderCode());
        accrualRecord.setOverseasWarehouseNo(record.getOverseasWarehouseNo());
        accrualRecord.setPlatformOrderNo(record.getPlatformOrderNo());

        // SKU/数量信息
        accrualRecord.setOverseasSku(record.getOverseasSku());
        accrualRecord.setItemCode(record.getItemCode());
        accrualRecord.setModel(record.getModel());
        accrualRecord.setQuantity(record.getQuantity());
        accrualRecord.setOrderQuantity(record.getOrderQuantity());
        accrualRecord.setWeightKg(record.getWeightKg());
        accrualRecord.setVolumeCbm(record.getVolumeCbm());
        accrualRecord.setSkuCount(record.getSkuCount());

        // 仓租字段
        accrualRecord.setRentAge(record.getRentAge());
        accrualRecord.setRentAgeBucket(record.getRentAgeBucket());
        accrualRecord.setZoneCode(record.getZoneCode());

        // 费用分类字段（从StandardizedRecord映射到FeeAccrualRecord的bizTypeLevel字段）
        // 优先使用 bizTypeLevel（业务类型），如果为空则使用 feeTypeLevel（费用类型）
        String level1 = record.getBizTypeLevel1();
        String level2 = record.getBizTypeLevel2();
        String level3 = record.getBizTypeLevel3();
        
        // 设置到 bizTypeLevel 字段（会映射到数据库的 fee_type_level1/2/3）
        accrualRecord.setBizTypeLevel1(level1);
        accrualRecord.setBizTypeLevel2(level2);
        accrualRecord.setBizTypeLevel3(level3);

        accrualRecord.setFeeTypeLevel1(record.getFeeTypeLevel1());
        accrualRecord.setFeeTypeLevel2(record.getFeeTypeLevel2());
        accrualRecord.setFeeTypeLevel3(record.getFeeTypeLevel3());
        accrualRecord.setFeeDimension(record.getFeeDimension());
        // 其他字段
        accrualRecord.setCurrency(record.getCurrency());
        accrualRecord.setRateStandard(record.getRateStandard());
        accrualRecord.setDataVersion(record.getDataVersion());
        accrualRecord.setContainerCount(record.getContainerCount());
        accrualRecord.setContainerType(record.getContainerType());
        accrualRecord.setBoxCount(record.getBoxCount());
        accrualRecord.setProductLabel(record.getProductLabel());
        accrualRecord.setOuterLabel(record.getOuterLabel());
        accrualRecord.setPalletLabel(record.getPalletLabel());
        accrualRecord.setOverlengthPalletLabel(record.getOverlengthPalletLabel());
        accrualRecord.setOverseasOutboundTime(record.getOverseasOutboundTime());
        accrualRecord.setPaymentTime(record.getPaymentTime());
        accrualRecord.setPalletCount(record.getPalletQuantity());
        accrualRecord.setExtraPalletCount(record.getExtraPalletQuantity());
        accrualRecord.setTotalProductLabel(record.getTotalProductLabel());
        accrualRecord.setTotalOuterLabel(record.getTotalOuterLabel());
        accrualRecord.setTotalPalletLabel(record.getTotalPalletLabel());
        accrualRecord.setAllPalletCount(record.getAllPalletCount());
        accrualRecord.setAllLabelCount(record.getAllLabelCount());

        // 异常标记
        accrualRecord.setStatus("SUCCESS");
        accrualRecord.setIssueFlag(0); // 正常记录
        accrualRecord.setIssueType(String.join(";", record.getQualityIssues()));

        return accrualRecord;
    }

    /**
     * 创建基础费用记录
     *
     * @param record 标准化记录
     * @param context 任务上下文
     * @return 计提记录
     */
    private FeeWaitingAccrualDetail createBaseWaitingFeeRecord(StandardizedRecord record, AccrualTaskContext context) {
        FeeWaitingAccrualDetail accrualRecord = new FeeWaitingAccrualDetail();

        // 任务信息
        accrualRecord.setTaskId(context.getTaskId());
        accrualRecord.setSourceType(context.getSourceType().getCode());

        // 源数据信息
        accrualRecord.setSourceDocNo(record.getSourceDocNo());
        accrualRecord.setSourceDetailId(record.getSourceDetailId());
        accrualRecord.setBillingDate(record.getBillingDate());

        // 维度字段
        accrualRecord.setCountry(record.getCountry());
        accrualRecord.setPayCompany(record.getPayCompany());
        accrualRecord.setServiceProvider(record.getServiceProvider());
        accrualRecord.setWarehouseCode(record.getWarehouseCode());
        accrualRecord.setWarehouseName(record.getWarehouseName());
        accrualRecord.setShopCode(record.getShopCode());
        accrualRecord.setChannel(record.getChannelCode());
        // 物流信息
        accrualRecord.setCarrier(record.getCarrier());
        accrualRecord.setTransportMode(record.getTransportName());
        accrualRecord.setTransportChannel(record.getTransportChannel());
        accrualRecord.setTrackingNo(record.getTrackingNo());
        accrualRecord.setIsa(record.getIsa());
        accrualRecord.setFcCode(record.getFcCode());
        accrualRecord.setServiceProvider(record.getServiceProvider());
        accrualRecord.setPayCompany(record.getPayCompany());

        // 单据信息
        accrualRecord.setSystemOutboundNo(record.getSystemOutboundNo());
        accrualRecord.setOverseasWarehouseNo(record.getOverseasWarehouseNo());
        accrualRecord.setOverseasOrderNo(record.getOverseasOrderCode());
        accrualRecord.setPlatformOrderNo(record.getPlatformOrderNo());

        // SKU/数量信息
        accrualRecord.setOverseasSku(record.getOverseasSku());
        accrualRecord.setItemCode(record.getItemCode());
        accrualRecord.setModel(record.getModel());
        accrualRecord.setQuantity(record.getQuantity());
        accrualRecord.setOrderQuantity(record.getOrderQuantity());
        accrualRecord.setWeightKg(record.getWeightKg());
        accrualRecord.setVolumeCbm(record.getVolumeCbm());
        accrualRecord.setSkuCount(record.getSkuCount());

        // 仓租字段
        accrualRecord.setRentAge(record.getRentAge());
        accrualRecord.setRentAgeBucket(record.getRentAgeBucket());
        accrualRecord.setZoneCode(record.getZoneCode());

        // 费用分类字段（从StandardizedRecord映射到FeeAccrualRecord的bizTypeLevel字段）
        // 优先使用 bizTypeLevel（业务类型），如果为空则使用 feeTypeLevel（费用类型）
        String level1 = record.getBizTypeLevel1();
        String level2 = record.getBizTypeLevel2();
        String level3 = record.getBizTypeLevel3();

        // 设置到 bizTypeLevel 字段（会映射到数据库的 fee_type_level1/2/3）
        accrualRecord.setBizTypeLevel1(level1);
        accrualRecord.setBizTypeLevel2(level2);
        accrualRecord.setBizTypeLevel3(level3);

        accrualRecord.setFeeTypeLevel1(record.getFeeTypeLevel1());
        accrualRecord.setFeeTypeLevel2(record.getFeeTypeLevel2());
        accrualRecord.setFeeTypeLevel3(record.getFeeTypeLevel3());
        accrualRecord.setFeeDimension(record.getFeeDimension());
        // 其他字段
        accrualRecord.setCurrency(Objects.nonNull(record.getCurrency()) ? record.getCurrency() : "USD");
        accrualRecord.setRateStandard(record.getRateStandard());
        accrualRecord.setDataVersion(record.getDataVersion());
        accrualRecord.setContainerCount(record.getContainerCount());
        accrualRecord.setContainerType(record.getContainerType());
        accrualRecord.setBoxCount(record.getBoxCount());
        accrualRecord.setProductLabel(record.getProductLabel());
        accrualRecord.setOuterLabel(record.getOuterLabel());
        accrualRecord.setPalletLabel(record.getPalletLabel());
        accrualRecord.setOverlengthPalletLabel(record.getOverlengthPalletLabel());
        accrualRecord.setOverseasOutboundTime(record.getOverseasOutboundTime());
        accrualRecord.setPaymentTime(record.getPaymentTime());
        accrualRecord.setPalletCount(record.getPalletQuantity());
        accrualRecord.setExtraPalletCount(record.getExtraPalletQuantity());
        accrualRecord.setTotalProductLabel(record.getTotalProductLabel());
        accrualRecord.setTotalOuterLabel(record.getTotalOuterLabel());
        accrualRecord.setTotalPalletLabel(record.getTotalPalletLabel());
        accrualRecord.setAllPalletCount(record.getAllPalletCount());
        accrualRecord.setAllLabelCount(record.getAllLabelCount());

        // 异常标记
        accrualRecord.setIssueFlag(1); // 正常记录
        accrualRecord.setIssueType(String.join(";", record.getQualityIssues()));

        return accrualRecord;
    }

    /**
     * 创建质量问题记录
     *
     * @param record 标准化记录
     * @param context 任务上下文
     * @return 计提记录
     */
    private FeeAccrualDetail createQualityIssueRecord(StandardizedRecord record, AccrualTaskContext context) {
        FeeAccrualDetail accrualDetail = createBaseFeeRecord(record, context);
        
        // 标记为异常记录
        accrualDetail.setIssueFlag(1);
        accrualDetail.setIssueType(String.join(";", record.getQualityIssues()));
        accrualDetail.setAmount(BigDecimal.ZERO);
        
        return accrualDetail;
    }

    private FeeWaitingAccrualDetail createWaitingRecord(StandardizedRecord record, AccrualTaskContext context) {
        FeeWaitingAccrualDetail accrualDetail = createBaseWaitingFeeRecord(record, context);

        // 标记为异常记录
        accrualDetail.setIssueFlag(1);
        accrualDetail.setIssueType(String.join(";", record.getQualityIssues()));
        accrualDetail.setAmount(BigDecimal.ZERO);

        return accrualDetail;
    }

    /**
     * 保存质量问题
     *
     * @param qualityIssues 质量问题列表
     */
    private void saveQualityIssues(List<FeeAccrualQualityIssue> qualityIssues) {
        for (FeeAccrualQualityIssue issue : qualityIssues) {
            try {
                qualityIssueMapper.insert(issue);
            } catch (Exception e) {
                log.error("保存质量问题失败: issueType={}, error={}", issue.getIssueType(), e.getMessage());
            }
        }
        log.info("质量问题保存完成: issueCount={}", qualityIssues.size());
    }

    /**
     * 从处理后的记录确定任务最终状态
     *
     * @param processedRecords 处理后的记录
     * @param qualityIssues 质量问题
     * @return 任务状态
     */
    private TaskStatusEnum determineFinalStatusFromRecords(List<StandardizedRecord> processedRecords,
                                                            List<FeeAccrualQualityIssue> qualityIssues) {
        // 全部失败
        long successCount = processedRecords.stream()
                .filter(r -> r.getQualityIssues().isEmpty())
                .count();

        if (successCount == 0) {
            return TaskStatusEnum.FAILED;
        }

        // 部分成功（有质量问题）
        if (!qualityIssues.isEmpty()) {
            return TaskStatusEnum.PARTIAL;
        }

        // 全部成功
        return TaskStatusEnum.SUCCESS;
    }

    /**
     * 从处理后的记录构建任务备注
     *
     * @param processedRecords 处理后的记录
     * @param qualityIssues 质量问题
     * @param recordCount 写入记录数
     * @return 备注信息
     */
    private String buildTaskRemarkFromRecords(List<StandardizedRecord> processedRecords,
                                               List<FeeAccrualQualityIssue> qualityIssues,
                                               int recordCount) {
        long successCount = processedRecords.stream()
                .filter(r -> r.getQualityIssues().isEmpty())
                .count();
        long failedCount = processedRecords.size() - successCount;

        return String.format("处理完成: 成功%d条, 失败%d条, 质量问题%d个, 写入记录%d条",
                successCount, failedCount, qualityIssues.size(), recordCount);
    }

    /**
     * 更新任务状态
     *
     * @param taskId      任务ID
     * @param status      任务状态
     * @param remark      备注
     * @param recordCount 记录数
     */
    private void updateTaskStatus(String taskId, TaskStatusEnum status, String remark, int recordCount) {
        try {
            FeeAccrualTaskLog taskLog = taskLogService.getByTaskId(taskId);
            if (taskLog != null) {
                taskLog.setStatus(status.getCode());
                taskLog.setFinishedAt(LocalDateTime.now());
                
                if (status == TaskStatusEnum.FAILED) {
                    taskLog.setErrorCode("EXECUTION_FAILED");
                    taskLog.setErrorMessage(remark);
                }
                
                taskLogService.updateById(taskLog);
                log.info("任务状态更新成功: taskId={}, status={}", taskId, status.getCode());
            }
        } catch (Exception e) {
            log.error("更新任务状态失败: taskId={}, status={}", taskId, status.getCode(), e);
        }
    }
}

