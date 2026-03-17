package org.bsq.tms.fee.modules.accrual.core.writer;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.bsq.tms.fee.common.enums.ArchiveStatusEnum;
import org.bsq.tms.fee.modules.accrual.domain.dto.AccrualTaskContext;
import org.bsq.tms.fee.modules.accrual.domain.dto.StandardizedRecord;
import org.bsq.tms.fee.modules.accrual.domain.entity.FeeAccrualDetail;
import org.bsq.tms.fee.modules.accrual.domain.entity.FeeAccrualSnapshot;
import org.bsq.tms.fee.modules.accrual.mapper.FeeAccrualDetailMapper;
import org.bsq.tms.fee.modules.accrual.mapper.FeeAccrualSnapshotMapper;
import org.bsq.tms.fee.modules.reconciliation.domain.dto.ReconTaskMessage;
import org.bsq.tms.fee.modules.reconciliation.processor.ReconResultWriter;
import org.bsq.tms.fee.modules.reconciliation.service.ReconTriggerAppService;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * 结果写入器
 * 负责将计算结果幂等写入数据库
 *
 * <p>核心功能：
 * <ul>
 *   <li>幂等写入（基于unique key去重）</li>
 *   <li>快照+明细双写</li>
 *   <li>版本管理（重跑时软删除旧数据）</li>
 *   <li>数据审计（保留历史记录）</li>
 * </ul>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ResultWriter {

    private final FeeAccrualSnapshotMapper snapshotMapper;
    private final FeeAccrualDetailMapper accrualDetailMapper;
    private final PlatformTransactionManager transactionManager;
    private final ReconResultWriter reconResultWriter;
    private final ReconTriggerAppService reconTriggerAppService;

    /**
     * 分片锁，避免同仓/同日并发写导致的 gap/next-key 死锁
     */
    private static final ConcurrentHashMap<String, ReentrantLock> SHARD_LOCKS = new ConcurrentHashMap<>();

    /**
     * 写入计算结果
     *
     * @param records 计算结果列表
     * @param context 任务上下文
     * @return 写入成功的记录数
     */
    public int writeResults(List<StandardizedRecord> records, AccrualTaskContext context) {
        log.info("开始写入计算结果: taskId={}, resultCount={}",
                context.getTaskId(), records.size());

        if (records.isEmpty()) {
            log.warn("没有计算结果需要写入: taskId={}", context.getTaskId());
            return 0;
        }

        // 2. 处理幂等逻辑（如果是重跑，需要先软删除旧数据）
        if (Boolean.TRUE.equals(context.getIsRetry())) {
            handleRetryCleanup(context);
        }

        // 5. 生成计提记录
        List<FeeAccrualDetail> details = createRecords(records, context);

        // 分片（仓库+计费日）串行插入，缩小事务范围
        Map<String, List<FeeAccrualDetail>> shardMap = details.stream()
                .collect(Collectors.groupingBy(detail ->
                        detail.getWarehouseCode() + "|" + detail.getBillingDate()));

        int insertedCount = 0;
        for (Map.Entry<String, List<FeeAccrualDetail>> entry : shardMap.entrySet()) {
            List<FeeAccrualDetail> shardDetails = entry.getValue();
            if (shardDetails.isEmpty()) {
                continue;
            }

            FeeAccrualDetail sample = shardDetails.get(0);
            String lockKey = entry.getKey();
            ReentrantLock lock = SHARD_LOCKS.computeIfAbsent(lockKey, k -> new ReentrantLock());
            lock.lock();
            try {
                // 事务1：先将同分片历史标记为待归档
                executeInNewTx(() -> {
                    markPendingArchive(sample.getWarehouseCode(), sample.getBillingDate(), context);
                    return null;
                });
                // 事务2：插入快照 + 明细，收集新插入的快照ID
                List<Long> newSnapshotIds = new ArrayList<>();
                insertedCount += executeInNewTx(() -> insertShard(shardDetails, context, newSnapshotIds));
                // 触发对账
                if (!newSnapshotIds.isEmpty()) {
                    try {
                        ReconTaskMessage message = ReconTaskMessage.builder()
                                .snapshotIds(newSnapshotIds)
                                .forceRefresh(true) // 计提触发时强制刷新对账
                                .billTriggered(false)
                                .build();
                        reconTriggerAppService.triggerAccrualReconciliation(message);
                    } catch (Exception e) {
                        // 触发对账失败不影响主流程，继续执行
                    }
                }
            } finally {
                lock.unlock();
                SHARD_LOCKS.remove(lockKey, lock);
            }
        }

        log.info("计算结果写入完成: taskId={}, snapshotCount={}, recordCount={}",
                context.getTaskId(), details.size(), insertedCount);

        return insertedCount;
    }

    /**
     * 处理重跑时的旧数据清理
     * 软删除旧版本数据，保留审计痕迹
     *
     * @param context 任务上下文
     */
    private void handleRetryCleanup(AccrualTaskContext context) {
        log.info("重跑任务，开始清理旧数据: originTaskId={}", context.getOriginTaskId());

        // TODO: 实现软删除逻辑
        // 1. 查询原任务ID的所有计提记录
        // 2. 将 active_flag 设置为 0
        // 3. 记录 replaced_by_task_id = 新任务ID
        // 4. 保留原记录用于审计

        // 示例SQL：
        // UPDATE fee_accrual_record
        // SET active_flag = 0,
        //     replaced_by_task_id = #{newTaskId},
        //     updated_time = NOW()
        // WHERE task_id = #{originTaskId}
        //   AND active_flag = 1
    }

    /**
     * 创建计提记录
     */
    private List<FeeAccrualDetail> createRecords(List<StandardizedRecord> results,
                                                 AccrualTaskContext context) {
        List<FeeAccrualDetail> records = new ArrayList<>();

        for (StandardizedRecord sourceRecord : results) {
            FeeAccrualDetail detail = new FeeAccrualDetail();
            // 设置任务信息
            detail.setTaskId(context.getTaskId());
            detail.setSourceType(context.getSourceType().getCode());

            // 设置源数据信息
            detail.setSourceDocNo(sourceRecord.getSourceDocNo());
            detail.setSourceDetailId(String.valueOf(sourceRecord.getSourceId()));
            detail.setBillingDate(sourceRecord.getBillingDate());

            // 设置维度字段
            detail.setCountry(sourceRecord.getCountry());
            detail.setPayCompany(sourceRecord.getPayCompany());
            detail.setWarehouseCode(sourceRecord.getWarehouseCode());
            detail.setWarehouseName(sourceRecord.getWarehouseName());
            detail.setServiceProvider(sourceRecord.getServiceProvider());
            detail.setShopCode(sourceRecord.getShopCode());
            detail.setChannel(sourceRecord.getChannel());

            // 设置费用信息
            detail.setFeeTypeLevel1(sourceRecord.getFeeTypeLevel1());
            detail.setFeeTypeLevel2(sourceRecord.getFeeTypeLevel2());
            detail.setFeeTypeLevel3(sourceRecord.getFeeTypeLevel3());
            detail.setBizTypeLevel1(sourceRecord.getBizTypeLevel1());
            detail.setBizTypeLevel2(sourceRecord.getBizTypeLevel2());
            detail.setBizTypeLevel3(sourceRecord.getBizTypeLevel3());
            detail.setFeeDimension(sourceRecord.getFeeDimension());
            detail.setUnitPrice(sourceRecord.getUnitPrice());
            detail.setAmount(sourceRecord.getAmount());
            detail.setCalcFormula(sourceRecord.getCalcFormula());
            detail.setPriceTableId(sourceRecord.getPriceTableId());

            // 设置SKU/数量信息
            detail.setOverseasSku(sourceRecord.getOverseasSku());
            detail.setItemCode(sourceRecord.getItemCode());
            detail.setModel(sourceRecord.getModel());
            detail.setQuantity(sourceRecord.getQuantity());
            detail.setRentAllocationQuantity(sourceRecord.getRentAllocationQuantity());
            detail.setWeightKg(sourceRecord.getWeightKg());
            detail.setVolumeCbm(sourceRecord.getVolumeCbm());

            // 设置其他字段
            detail.setCurrency(sourceRecord.getCurrency());
            detail.setDataVersion(sourceRecord.getDataVersion());

            // 设置质量问题标记
            detail.setIssueFlag(sourceRecord.getIssueFlag() != null ? sourceRecord.getIssueFlag() : 0);
            detail.setIssueType(sourceRecord.getIssueType());

            // 设置仓库字段
            detail.setZoneCode(sourceRecord.getZoneCode());
            detail.setRentAge(sourceRecord.getRentAge());
            detail.setRentAgeBucket(sourceRecord.getRentAgeBucket());

            detail.setTransportMode(sourceRecord.getTransportMode());
            detail.setContainerType(sourceRecord.getContainerType());
            detail.setTransportChannel(sourceRecord.getTransportChannel());
            detail.setContainerCount(sourceRecord.getContainerCount());

            if (detail.getIssueFlag() != null && detail.getIssueFlag() == 1) {
                detail.setStatus("FAILED");
            } else {
                detail.setStatus("SUCCESS");
            }

            records.add(detail);
        }

        return records;
    }

    /**
     * 将同分片（仓库+计费日）的历史快照标记为待归档
     * <p>
     * 流程：1. 更新快照状态 -> 2. 查询待归档快照 -> 3. 标记对应的 ReconAccrualView -> 4. 调用对账归档服务
     * 注意：在同一个事务中执行，确保数据一致性
     */
    private void markPendingArchive(String warehouseCode, LocalDate billingDate, AccrualTaskContext context) {
        // 1. 标记快照为待归档
        snapshotMapper.update(new LambdaUpdateWrapper<FeeAccrualSnapshot>()
                .eq(FeeAccrualSnapshot::getWarehouseCode, warehouseCode)
                .eq(FeeAccrualSnapshot::getSourceType, context.getSourceType().getCode())
                .eq(FeeAccrualSnapshot::getBillingDate, toDate(billingDate))
                .set(FeeAccrualSnapshot::getArchiveStatus, ArchiveStatusEnum.PENDING_ARCHIVE.getCode()));

        // 2. 查询需要标记的快照ID列表（包括刚刚更新的和之前已标记的）
        List<FeeAccrualSnapshot> snapshots = snapshotMapper.selectList(new LambdaQueryWrapper<FeeAccrualSnapshot>()
                .eq(FeeAccrualSnapshot::getWarehouseCode, warehouseCode)
                .eq(FeeAccrualSnapshot::getSourceType, context.getSourceType().getCode())
                .eq(FeeAccrualSnapshot::getBillingDate, toDate(billingDate))
                .eq(FeeAccrualSnapshot::getArchiveStatus, ArchiveStatusEnum.PENDING_ARCHIVE.getCode()));
        
        // 3. 标记对应的对账记录归档（使用同一事务，确保数据一致性）
        if (CollectionUtils.isNotEmpty(snapshots)) {
            List<Long> snapshotIds = snapshots.stream()
                    .map(FeeAccrualSnapshot::getId)
                    .filter(id -> id != null)
                    .collect(Collectors.toList());
            if (CollectionUtils.isNotEmpty(snapshotIds)) {
                reconTriggerAppService.markAccrualForArchive(snapshotIds);
                log.info("标记对账记录归档成功: snapshotIds={}, count={}", snapshotIds, snapshotIds.size());
            }
        }
    }

    /**
     * 分片插入快照+明细
     *
     * @param shardDetails 分片的明细列表
     * @param context 任务上下文
     * @param newSnapshotIds 输出参数：收集新插入的快照ID列表
     * @return 插入成功的记录数
     */
    private int insertShard(List<FeeAccrualDetail> shardDetails, AccrualTaskContext context, List<Long> newSnapshotIds) {
        int count = 0;
        for (FeeAccrualDetail detail : shardDetails) {
            try {
                FeeAccrualSnapshot snapshot = new FeeAccrualSnapshot();
                snapshot.setTaskId(context.getTaskId());
                snapshot.setBillingDate(toDate(detail.getBillingDate()));
                snapshot.setWarehouseCode(detail.getWarehouseCode());
                snapshot.setBizTypeLevel1(detail.getBizTypeLevel1());
                snapshot.setBizTypeLevel2(detail.getBizTypeLevel2());
                snapshot.setBizTypeLevel3(detail.getBizTypeLevel3());
                snapshot.setTotalAmount(detail.getAmount());
                snapshot.setCurrency(detail.getCurrency());
                if (detail.getIssueFlag() != null && detail.getIssueFlag() == 1) {
                    snapshot.setStatus("FAILED");
                } else {
                    snapshot.setStatus("SUCCESS");
                }
                snapshot.setSourceType(context.getSourceType().getCode());

                snapshotMapper.insert(snapshot);
                // 收集新插入的快照ID（只收集状态为SUCCESS的）
                if ("SUCCESS".equals(snapshot.getStatus()) && snapshot.getId() != null) {
                    newSnapshotIds.add(snapshot.getId());
                }
                detail.setSnapshotId(snapshot.getId());
                accrualDetailMapper.insert(detail);
                count++;
            } catch (org.springframework.dao.DuplicateKeyException e) {
                log.warn("计提记录已存在，跳过: taskId={}, sourceDetailId={}, feeDimension={}",
                        detail.getTaskId(), detail.getSourceDetailId(), detail.getFeeDimension());
            }
        }
        return count;
    }

    /**
     * 将 LocalDate 转为 Date（零点）
     */
    private Date toDate(LocalDate localDate) {
        return Date.from(localDate.atStartOfDay(ZoneId.systemDefault()).toInstant());
    }

    /**
     * 在新事务中执行动作
     */
    private <T> T executeInNewTx(Supplier<T> action) {
        TransactionTemplate tpl = new TransactionTemplate(transactionManager);
        tpl.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        return tpl.execute(status -> action.get());
    }
}

