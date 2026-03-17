package org.bsq.tms.fee.modules.accrual.service;

import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.beanutils.BeanUtils;
import org.bsq.tms.fee.modules.accrual.domain.dto.AccrualTaskContext;
import org.bsq.tms.fee.modules.accrual.domain.dto.StandardizedRecord;
import org.bsq.tms.fee.modules.accrual.domain.entity.FeeAccrualSnapshot;
import org.bsq.tms.fee.modules.accrual.domain.entity.FeeWaitingAccrualSnapshot;
import org.bsq.tms.fee.modules.accrual.mapper.FeeAccrualSnapshotMapper;
import org.bsq.tms.fee.modules.accrual.mapper.FeeWaitingAccrualSnapshotMapper;
import org.bsq.tms.fee.modules.reconciliation.service.ReconTriggerAppService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.springframework.util.CollectionUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 快照服务
 * 负责快照主表的创建、更新和管理
 * 
 * <p>核心功能：
 * <ul>
 *   <li>按单据分组生成快照</li>
 *   <li>合并同一单据的所有费用</li>
 *   <li>快照ID使用单据号</li>
 *   <li>先保存快照，再保存明细</li>
 * </ul>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AccrualSnapshotService {

    private final FeeAccrualSnapshotMapper snapshotMapper;

    private final FeeWaitingAccrualSnapshotMapper waitingSnapshotMapper;

    private final ReconTriggerAppService reconTriggerAppService;

    /**
     * 快照分组信息
     */
    @Data
    public static class SnapshotGroup {
        private String businessCode;           // 单据号
        private List<StandardizedRecord> records; // 该单据的所有记录
        private Long snapshotId;               // 快照ID
    }

    /**
     * 保存快照主表（按单据分组）
     * 
     * <p>逻辑：
     * <ol>
     *   <li>按单据号（businessCode）分组</li>
     *   <li>每个单据生成一个快照主表</li>
     *   <li>合并同一单据的所有费用</li>
     *   <li>快照ID = 单据ID（从businessCode生成）</li>
     * </ol>
     *
     * @param processedRecords 处理后的记录
     * @param context 任务上下文
     * @return 快照ID到记录的映射
     */
    @Transactional(rollbackFor = Exception.class)
    public Map<String, List<StandardizedRecord>> saveSnapshots(List<StandardizedRecord> processedRecords,
                                                              AccrualTaskContext context) {
        log.info("开始保存快照主表: taskId={}, recordCount={}", context.getTaskId(), processedRecords.size());

        // 1. 按单据号分组
        Map<String, List<StandardizedRecord>> groupedByBusinessCode = processedRecords.stream()
                .collect(Collectors.groupingBy(r -> {
                    if (r.getBusinessCode() != null && (r.getBusinessType().equals("IN_D2O") || r.getBusinessType().equals("IN_S2O"))) {
                        return r.getBusinessCode();
                    } else if (r.getBusinessCode() != null && !r.getBusinessType().equals("IN_D2O") && !r.getBusinessType().equals("IN_S2O")) {
                        return r.getBusinessCode() + ":" + r.getBusinessType();
                    } else {
                        return "UNKNOWN_" + System.nanoTime();
                    }}));

        Map<String, List<StandardizedRecord>> snapshotIdToRecords = new HashMap<>();
        int savedCount = 0;
        // 2. 逐单据生成快照
        for (Map.Entry<String, List<StandardizedRecord>> entry : groupedByBusinessCode.entrySet()) {
            String businessCode = entry.getKey();
            List<StandardizedRecord> records = entry.getValue();

            try {
                // 4. 创建快照主表
                FeeAccrualSnapshot snapshot = createSnapshot(businessCode, records, context);
                Long snapshotId = 0L;
                // 5. 保存快照
                try {
                    if (Objects.equals(snapshot.getStatus(), "SUCCESS")) {
                        snapshotMapper.insert(snapshot);
                        snapshotId = snapshot.getId();
                        snapshotIdToRecords.put("finished" + "-" + snapshotId, records);
                    } else {
                        FeeWaitingAccrualSnapshot waitingSnapshot = new FeeWaitingAccrualSnapshot();
                        BeanUtils.copyProperties(waitingSnapshot, snapshot);
                        waitingSnapshotMapper.insert(waitingSnapshot);
                        snapshotId = waitingSnapshot.getId();
                        snapshotIdToRecords.put("waiting" + "-" + snapshotId, records);
                    }
                    savedCount++;
                    log.debug("快照保存成功: businessCode={}, snapshotId={}, totalAmount={}", 
                            businessCode, snapshotId, snapshot.getTotalAmount());
                } catch (org.springframework.dao.DuplicateKeyException e) {
                    log.warn("快照已存在，跳过: businessCode={}", businessCode, snapshotId);
                }

                // 6. 记录映射关系


            } catch (Exception e) {
                log.error("保存快照失败: businessCode={}", businessCode, e);
                // 继续处理下一个单据
            }
        }

        log.info("快照主表保存完成: totalSnapshots={}, savedCount={}", 
                groupedByBusinessCode.size(), savedCount);

        return snapshotIdToRecords;
    }

    /**
     * 生成快照ID
     * 使用单据号生成唯一的快照ID
     *
     * @param businessCode 单据号
     * @return 快照ID
     */
    private Long generateSnapshotId(String businessCode) {
        // 方案1：使用单据号的哈希值
        // 使用Math.abs确保为正数，并转换为Long
        long hash = (long) Math.abs(businessCode.hashCode());
        
        // 方案2：如果单据号本身是数字，直接使用
        try {
            return Long.parseLong(businessCode);
        } catch (NumberFormatException e) {
            // 如果不是数字，使用哈希值
            return hash;
        }
    }

    /**
     * 创建快照主表
     * 合并同一单据的所有费用
     *
     * @param businessCode 单据号
     * @param records 该单据的所有记录
     * @param context 任务上下文
     * @return 快照对象
     */
    private FeeAccrualSnapshot createSnapshot(String businessCode, 
                                               List<StandardizedRecord> records,
                                               AccrualTaskContext context) {
        FeeAccrualSnapshot snapshot = new FeeAccrualSnapshot();

        // 取第一条记录的基础信息
        StandardizedRecord firstRecord = records.get(0);

        // 快照基础信息
        String[] split = businessCode.split(":");
        snapshot.setTaskId(context.getTaskId());
        snapshot.setBusinessCode(split[0]);
        snapshot.setBillingDate(Date.from(firstRecord.getBillingDate()
                .atStartOfDay(ZoneId.systemDefault()).toInstant()));
        snapshot.setWarehouseCode(firstRecord.getWarehouseCode());
        snapshot.setSourceType(context.getSourceType().getCode());

        // 业务类型（取第一条的业务类型）
        snapshot.setBizTypeLevel1(firstRecord.getBizTypeLevel1());
        snapshot.setBizTypeLevel2(firstRecord.getBizTypeLevel2());
        snapshot.setBizTypeLevel3(firstRecord.getBizTypeLevel3());

        // 合并所有费用
        BigDecimal totalAmount = calculateTotalAmount(records);
        snapshot.setTotalAmount(totalAmount);

        // 币种（取第一条的币种）
        snapshot.setCurrency(firstRecord.getCurrency() != null ? firstRecord.getCurrency() : "USD");

        // 状态判断
        boolean hasIssues = records.stream().anyMatch(r -> !r.getQualityIssues().isEmpty());
        snapshot.setStatus(!hasIssues || totalAmount.compareTo(BigDecimal.ZERO) > 0? "SUCCESS" : "FAILED");
        snapshot.setIssueFlag(hasIssues ? 1 : 0);

        // 归档状态设置为正常（0-正常）
        snapshot.setArchiveStatus(0);

        // 完成时间
        snapshot.setCalcTime(new Date());

        // 备注
        snapshot.setRemark(String.format("单据号: %s, 明细数: %d", businessCode, records.size()));

        log.debug("创建快照: businessCode={}, totalAmount={}, currency={}, hasIssues={}", 
                businessCode, totalAmount, snapshot.getCurrency(), hasIssues);

        return snapshot;
    }

    /**
     * 计算单据的总费用
     * 合并所有已分摊的费用
     *
     * @param records 单据的所有记录
     * @return 总费用
     */
    private BigDecimal calculateTotalAmount(List<StandardizedRecord> records) {
        BigDecimal totalAmount = BigDecimal.ZERO;

        for (StandardizedRecord record : records) {
            // 累加入库费
            if (record.getExtFields().containsKey("allocatedInboundFee")) {
                BigDecimal inboundFee = (BigDecimal) record.getExtFields().get("allocatedInboundFee");
                if (inboundFee != null) {
                    totalAmount = totalAmount.add(inboundFee);
                }
            }

            // 累加出库费
            if (record.getExtFields().containsKey("allocatedOutboundFee")) {
                BigDecimal outboundFee = (BigDecimal) record.getExtFields().get("allocatedOutboundFee");
                if (outboundFee != null) {
                    totalAmount = totalAmount.add(outboundFee);
                }
            }

            // 累加TOB尾程费
            if (record.getExtFields().containsKey("allocatedTobLogisticsFee")) {
                BigDecimal tobFee = (BigDecimal) record.getExtFields().get("allocatedTobLogisticsFee");
                if (tobFee != null) {
                    totalAmount = totalAmount.add(tobFee);
                }
            }

            // 累加易仓尾程费
            if (record.getExtFields().containsKey("allocatedEcangLogisticsFee")) {
                BigDecimal ecangLogisticsFee = (BigDecimal) record.getExtFields().get("allocatedEcangLogisticsFee");
                if (ecangLogisticsFee != null) {
                    totalAmount = totalAmount.add(ecangLogisticsFee);
                }
            }

            // 累加易仓履约费
            if (record.getExtFields().containsKey("allocatedEcangFulfillmentFee")) {
                BigDecimal ecangFulfillmentFee = (BigDecimal) record.getExtFields().get("allocatedEcangFulfillmentFee");
                if (ecangFulfillmentFee != null) {
                    totalAmount = totalAmount.add(ecangFulfillmentFee);
                }
            }
        }

        // 注意：这里只累加第一条记录的费用，避免重复累加
        // 如果多条明细共享同一笔费用（如整单费用），只在第一条记录累加
        
        // 实际上，应该累加每条记录的分摊费用
        // 上面的逻辑会累加所有记录的分摊费用，这是正确的
        
        return totalAmount;
    }

    /**
     * 批量查询快照ID
     *
     * @param businessCodes 单据号列表
     * @return 单据号到快照ID的映射
     */
    public Map<String, Long> batchQuerySnapshotIds(List<String> businessCodes) {
        Map<String, Long> result = new HashMap<>();
        
        for (String businessCode : businessCodes) {
            Long snapshotId = generateSnapshotId(businessCode);
            result.put(businessCode, snapshotId);
        }
        
        return result;
    }

    /**
     * 根据快照ID查询快照
     *
     * @param snapshotId 快照ID
     * @return 快照对象
     */
    public FeeAccrualSnapshot getById(Long snapshotId) {
        return snapshotMapper.selectById(snapshotId);
    }

    /**
     * 更新快照总金额
     *
     * @param snapshotId 快照ID
     * @param additionalAmount 追加金额
     */
    @Transactional(rollbackFor = Exception.class)
    public void updateTotalAmount(Long snapshotId, BigDecimal additionalAmount) {
        FeeAccrualSnapshot snapshot = snapshotMapper.selectById(snapshotId);
        if (snapshot != null) {
            BigDecimal newTotal = snapshot.getTotalAmount().add(additionalAmount);
            snapshot.setTotalAmount(newTotal);
            snapshot.setUpdatedTime(new Date());
            snapshotMapper.updateById(snapshot);
            log.debug("更新快照总金额: snapshotId={}, newTotal={}", snapshotId, newTotal);
        }
    }

    /**
     * 将当前批次以外的同 business_code 旧快照标记为待归档
     * 
     * <p>逻辑：
     * <ol>
     *   <li>传入当前批次新插入的快照ID列表</li>
     *   <li>传入当前批次的 business_code 列表</li>
     *   <li>将同 business_code 但不在新插入ID列表中的快照标记为待归档</li>
     * </ol>
     *
     * @param businessCodes 当前批次的 business_code 列表
     * @param newSnapshotIds 当前批次新插入的快照ID列表（这些不更新）
     * @return 更新的记录数
     */
    @Transactional(rollbackFor = Exception.class)
    public int markOldSnapshotsAsArchive(List<String> businessCodes, List<Long> newSnapshotIds) {
        if (businessCodes == null || businessCodes.isEmpty()) {
            log.debug("无 business_code 需要处理，跳过归档状态更新");
            return 0;
        }

        // 过滤掉无效的 snapshotId（如 0）
        List<Long> validSnapshotIds = newSnapshotIds.stream()
                .filter(id -> id != null && id > 0)
                .collect(Collectors.toList());

        log.info("开始更新旧快照归档状态: businessCodes数量={}, 排除的新快照ID数量={}", 
                businessCodes.size(), validSnapshotIds.size());

        // 1. 更新前先查询将被归档的快照ID列表
        LambdaQueryWrapper<FeeAccrualSnapshot> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(FeeAccrualSnapshot::getArchiveStatus, 0)
                .in(FeeAccrualSnapshot::getBusinessCode, businessCodes)
                .select(FeeAccrualSnapshot::getId);
        if (!validSnapshotIds.isEmpty()) {
            queryWrapper.notIn(FeeAccrualSnapshot::getId, validSnapshotIds);
        }
        List<FeeAccrualSnapshot> snapshotsToArchive = snapshotMapper.selectList(queryWrapper);
        List<Long> snapshotIdsToArchive = snapshotsToArchive.stream()
                .map(FeeAccrualSnapshot::getId)
                .filter(id -> id != null)
                .collect(Collectors.toList());

        // 2. 更新归档状态
        int updatedCount = snapshotMapper.updateArchiveStatusByBusinessCodesExcludingIds(
                businessCodes,
                validSnapshotIds,
                1  // 1-待归档
        );

        log.info("旧快照归档状态更新完成: 更新记录数={}", updatedCount);

        // 3. 调用对账归档，对账归档失败会导致整个事务回滚
        if (!CollectionUtils.isEmpty(snapshotIdsToArchive)) {
            reconTriggerAppService.markAccrualForArchive(snapshotIdsToArchive);
            log.info("标记对账记录归档成功: snapshotIds={}, count={}", snapshotIdsToArchive, snapshotIdsToArchive.size());
        }

        return updatedCount;
    }

    @Transactional(rollbackFor = Exception.class)
    public int markOldWaitingSnapshotsAsArchive(List<String> businessCodes, List<Long> newSnapshotIds) {
        if (businessCodes == null || businessCodes.isEmpty()) {
            log.debug("无 business_code 需要处理，跳过归档状态更新");
            return 0;
        }

        // 过滤掉无效的 snapshotId（如 0）
        List<Long> validSnapshotIds = newSnapshotIds.stream()
                .filter(id -> id != null && id > 0)
                .collect(Collectors.toList());

        log.info("开始更新旧快照归档状态: businessCodes数量={}, 排除的新快照ID数量={}",
                businessCodes.size(), validSnapshotIds.size());

        // 1. 更新前先查询将被归档的快照ID列表
        LambdaQueryWrapper<FeeWaitingAccrualSnapshot> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(FeeWaitingAccrualSnapshot::getArchiveStatus, 0)
                .in(FeeWaitingAccrualSnapshot::getBusinessCode, businessCodes)
                .select(FeeWaitingAccrualSnapshot::getId);
        if (!validSnapshotIds.isEmpty()) {
            queryWrapper.notIn(FeeWaitingAccrualSnapshot::getId, validSnapshotIds);
        }
        List<FeeWaitingAccrualSnapshot> snapshotsToArchive = waitingSnapshotMapper.selectList(queryWrapper);
        List<Long> snapshotIdsToArchive = snapshotsToArchive.stream()
                .map(FeeWaitingAccrualSnapshot::getId)
                .filter(id -> id != null)
                .collect(Collectors.toList());

        // 2. 更新归档状态
        int updatedCount = waitingSnapshotMapper.updateWaitingArchiveStatusByBusinessCodesExcludingIds(
                businessCodes,
                validSnapshotIds,
                1  // 1-待归档
        );

        log.info("旧快照归档状态更新完成: 更新记录数={}", updatedCount);

        // 3. 调用对账归档，对账归档失败会导致整个事务回滚
        if (!CollectionUtils.isEmpty(snapshotIdsToArchive)) {
            reconTriggerAppService.markAccrualForArchive(snapshotIdsToArchive);
            log.info("标记待计提对账记录归档成功: snapshotIds={}, count={}", snapshotIdsToArchive, snapshotIdsToArchive.size());
        }

        return updatedCount;
    }

    /**
     * 从快照ID到记录的映射中提取 business_code 列表和新快照ID列表
     *
     * @param snapshotIdToRecords 快照ID到记录的映射
     * @return 包含 businessCodes 和 snapshotIds 的结果
     */
    public BatchArchiveInfo extractBatchArchiveInfo(Map<String, List<StandardizedRecord>> snapshotIdToRecords) {
        BatchArchiveInfo info = new BatchArchiveInfo();
        
        List<String> businessCodes = new ArrayList<>();
        List<String> waitingBusinessCodes = new ArrayList<>();
        List<Long> snapshotIds = new ArrayList<>();
        List<Long> waitingSnapshotIds = new ArrayList<>();
        
        for (Map.Entry<String, List<StandardizedRecord>> entry : snapshotIdToRecords.entrySet()) {
            String snapshot = entry.getKey();
            List<StandardizedRecord> records = entry.getValue();
            String[] split = snapshot.split("-");
            Long snapshotId = null;
            if (split.length > 0) {
                snapshotId = Long.parseLong(split[1]);
                if (split[0].equals("finished")) {
                    if (snapshotId != null && snapshotId > 0) {
                        snapshotIds.add(snapshotId);
                    }

                    // 从记录中提取 business_code
                    if (!records.isEmpty()) {
                        String businessCode = records.get(0).getBusinessCode();
                        if (businessCode != null && !businessCode.isEmpty()) {
                            businessCodes.add(businessCode);
                        }
                    }
                } else {
                    if (snapshotId != null && snapshotId > 0) {
                        waitingSnapshotIds.add(snapshotId);
                    }

                    // 从记录中提取 business_code
                    if (!records.isEmpty()) {
                        String businessCode = records.get(0).getBusinessCode();
                        if (businessCode != null && !businessCode.isEmpty()) {
                            waitingBusinessCodes.add(businessCode);
                        }
                    }
                }


            }

        }
        info.setWaitingSnapshotIds(waitingSnapshotIds);
        info.setWaitingBusinessCodes(waitingBusinessCodes);
        info.setBusinessCodes(businessCodes);
        info.setSnapshotIds(snapshotIds);
        return info;
    }

    /**
     * 批次归档信息
     */
    @Data
    public static class BatchArchiveInfo {
        private List<String> businessCodes;
        private List<Long> snapshotIds;
        private List<String> waitingBusinessCodes;
        private List<Long> waitingSnapshotIds;
    }
}

