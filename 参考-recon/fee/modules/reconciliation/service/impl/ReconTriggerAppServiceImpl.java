package org.bsq.tms.fee.modules.reconciliation.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.fee.common.constants.ReconConstants;
import org.bsq.tms.fee.common.constants.RedisKeys;
import org.bsq.tms.fee.integration.consumer.MQConstants;
import org.bsq.tms.fee.modules.accrual.domain.entity.FeeAccrualSnapshot;
import org.bsq.tms.fee.modules.accrual.service.FeeAccrualSnapshotService;
import org.bsq.tms.fee.modules.reconciliation.domain.dto.ReconReconcileRequest;
import org.bsq.tms.fee.modules.reconciliation.domain.dto.ReconTaskMessage;
import org.bsq.tms.fee.modules.reconciliation.domain.entity.ReconAccrualView;
import org.bsq.tms.fee.modules.reconciliation.domain.entity.ReconBillView;
import org.bsq.tms.fee.modules.reconciliation.mapper.ReconAccrualViewMapper;
import org.bsq.tms.fee.modules.reconciliation.mapper.ReconBillViewMapper;
import org.bsq.tms.fee.modules.reconciliation.processor.ReconResultWriter;
import org.bsq.tms.fee.modules.reconciliation.service.ReconTriggerAppService;
import org.bsq.tms.fee.modules.storage.domain.entity.StorageBillWide;
import org.bsq.tms.fee.modules.storage.mapper.StorageBillWideMapper;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.stream.Collectors;

@Slf4j
@Service
public class ReconTriggerAppServiceImpl implements ReconTriggerAppService {

    private final RabbitTemplate rabbitTemplate;
    private final ReconResultWriter reconResultWriter;
    private final StorageBillWideMapper storageBillWideMapper;
    private final ReconAccrualViewMapper reconAccrualViewMapper;
    private final ReconBillViewMapper reconBillViewMapper;
    private final FeeAccrualSnapshotService feeAccrualSnapshotService;
    private final StringRedisTemplate stringRedisTemplate;
    private final ThreadPoolExecutor commonThreadPoolExecutor;

    public ReconTriggerAppServiceImpl(
            RabbitTemplate rabbitTemplate,
            ReconResultWriter reconResultWriter,
            StorageBillWideMapper storageBillWideMapper,
            ReconAccrualViewMapper reconAccrualViewMapper,
            ReconBillViewMapper reconBillViewMapper,
            FeeAccrualSnapshotService feeAccrualSnapshotService,
            StringRedisTemplate stringRedisTemplate,
            @Qualifier("commonThreadPoolExecutor") ThreadPoolExecutor commonThreadPoolExecutor) {
        this.rabbitTemplate = rabbitTemplate;
        this.reconResultWriter = reconResultWriter;
        this.storageBillWideMapper = storageBillWideMapper;
        this.reconAccrualViewMapper = reconAccrualViewMapper;
        this.reconBillViewMapper = reconBillViewMapper;
        this.feeAccrualSnapshotService = feeAccrualSnapshotService;
        this.stringRedisTemplate = stringRedisTemplate;
        this.commonThreadPoolExecutor = commonThreadPoolExecutor;
    }

    /**
     * 防重复提交的过期时间（秒），默认30分钟
     */
    private static final int DUPLICATE_SUBMIT_EXPIRE_SECONDS = 1800;

    @Override
    public void triggerAccrualReconciliation(ReconTaskMessage message) {
        if (message == null) {
            log.warn("触发计提对账失败: message为空");
            return;
        }

        if (CollUtil.isEmpty(message.getSnapshotIds())) {
            log.warn("触发计提对账失败: snapshotIds为空");
            return;
        }

        // 如果 traceId 为空，自动生成
        if (message.getTraceId() == null || message.getTraceId().isEmpty()) {
            message.setTraceId(UUID.randomUUID().toString());
            log.debug("自动生成traceId: {}", message.getTraceId());
        }
        message.setForceRefresh(true);  // 正常对账，不需要检查对账状态
        sendAccrualReconMessage(message);
    }

    @Override
    public void triggerBillReconciliation(ReconTaskMessage message) {
        if (message == null) {
            log.warn("触发账单对账失败: message为空");
            return;
        }

        // 如果提供了发票号列表，根据发票号查询账单ID列表
        if (CollUtil.isNotEmpty(message.getInvoiceNos())) {
            List<Long> billIdsByInvoiceNos = queryBillIdsByInvoiceNos(message.getInvoiceNos());
            if (CollUtil.isEmpty(billIdsByInvoiceNos)) {
                log.warn("触发账单对账失败: 根据发票号未查询到账单ID, invoiceNos={}", message.getInvoiceNos());
                return;
            }
            // 如果原本已有billIds，则合并；否则直接设置
            if (CollUtil.isNotEmpty(message.getBillIds())) {
                // 保存原有billIds数量
                int originalBillIdsCount = message.getBillIds().size();
                // 合并并去重
                List<Long> mergedBillIds = new java.util.ArrayList<>(billIdsByInvoiceNos);
                mergedBillIds.addAll(message.getBillIds());
                mergedBillIds = mergedBillIds.stream()
                        .distinct()
                        .collect(Collectors.toList());
                message.setBillIds(mergedBillIds);
                log.info("根据发票号查询到账单ID，已合并原有billIds: invoiceNos={}, 查询到的billIds数量={}, 原有billIds数量={}, 合并后billIds数量={}",
                        message.getInvoiceNos(), billIdsByInvoiceNos.size(), originalBillIdsCount, mergedBillIds.size());
            } else {
                message.setBillIds(billIdsByInvoiceNos);
                log.info("根据发票号查询到账单ID: invoiceNos={}, billIds数量={}",
                        message.getInvoiceNos(), billIdsByInvoiceNos.size());
            }
        }

        // 计提触发场景：即使billIds为空，只要有snapshotIds，也应该允许发送MQ
        // 在账单对账消费时，虽然不会触发账单对账的处理（因为billIds为空），但是会触发计提对账的处理（因为snapshotIds有数据）
        if (CollUtil.isEmpty(message.getBillIds())) {
            if (CollUtil.isEmpty(message.getSnapshotIds())) {
                log.warn("触发账单对账失败: billIds和snapshotIds都为空");
                return;
            }
        }

        // 如果 traceId 为空，自动生成
        if (message.getTraceId() == null || message.getTraceId().isEmpty()) {
            message.setTraceId(UUID.randomUUID().toString());
            log.debug("自动生成traceId: {}", message.getTraceId());
        }
        // 如果 forceRefresh 为空，默认设置为 false（正常对账，检查对账状态）
        if (message.getForceRefresh() == null) {
            message.setForceRefresh(false);
        }
        sendBillReconMessage(message);
    }

    /**
     * 根据发票号列表查询账单ID列表
     *
     * @param invoiceNos 发票号列表
     * @return 账单ID列表
     */
    private List<Long> queryBillIdsByInvoiceNos(List<String> invoiceNos) {
        if (CollUtil.isEmpty(invoiceNos)) {
            return List.of();
        }
        LambdaQueryWrapper<StorageBillWide> wrapper = new LambdaQueryWrapper<>();
        wrapper.in(StorageBillWide::getInvoiceNo, invoiceNos)
                .eq(StorageBillWide::getArchiveStatus, 0)
                .select(StorageBillWide::getId);
        List<StorageBillWide> bills = storageBillWideMapper.selectList(wrapper);
        if (CollUtil.isEmpty(bills)) {
            return List.of();
        }
        return bills.stream()
                .map(StorageBillWide::getId)
                .filter(id -> id != null)
                .collect(Collectors.toList());
    }

    /**
     * 根据账单ID列表查询 ReconAccrualView 中关联的快照ID列表
     *
     * @param billIds 账单ID列表
     * @return 快照ID列表
     */
    private List<Long> querySnapshotIdsByBillIds(List<Long> billIds) {
        if (CollUtil.isEmpty(billIds)) {
            return List.of();
        }
        LambdaQueryWrapper<ReconAccrualView> wrapper = new LambdaQueryWrapper<>();
        wrapper.in(ReconAccrualView::getStorageBillWideId, billIds)
                .eq(ReconAccrualView::getArchiveStatus, 0)
                .eq(ReconAccrualView::getIsDeleted, 0)
                .select(ReconAccrualView::getSnapshotId);
        List<ReconAccrualView> accrualViews = reconAccrualViewMapper.selectList(wrapper);
        if (CollUtil.isEmpty(accrualViews)) {
            return List.of();
        }
        return accrualViews.stream()
                .map(ReconAccrualView::getSnapshotId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
    }

    /**
     * 根据快照ID列表查询 ReconBillView 中关联的账单ID列表
     *
     * @param snapshotIds 快照ID列表
     * @return 账单ID列表
     */
    private List<Long> queryBillIdsBySnapshotIds(List<Long> snapshotIds) {
        if (CollUtil.isEmpty(snapshotIds)) {
            return List.of();
        }
        LambdaQueryWrapper<ReconBillView> wrapper = new LambdaQueryWrapper<>();
        wrapper.in(ReconBillView::getSnapshotId, snapshotIds)
                .eq(ReconBillView::getArchiveStatus, 0)
                .eq(ReconBillView::getIsDeleted, 0)
                .select(ReconBillView::getStorageBillWideId);
        List<ReconBillView> billViews = reconBillViewMapper.selectList(wrapper);
        if (CollUtil.isEmpty(billViews)) {
            return List.of();
        }
        return billViews.stream()
                .map(ReconBillView::getStorageBillWideId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void markAccrualForArchive(List<Long> snapshotIds) {
        doMarkAccrualForArchive(snapshotIds);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void markBillForArchive(List<Long> billIds) {
        doMarkBillForArchive(billIds);
    }

    /**
     * 执行计提归档标记的核心逻辑
     * 归档计提视角的对账记录，同时归档账单视角中关联的计提记录
     * 归档后触发账单对账，重新对账相关账单
     *
     * @param snapshotIds 计提快照ID列表
     */
    private void doMarkAccrualForArchive(List<Long> snapshotIds) {
        if (CollUtil.isEmpty(snapshotIds)) {
            log.warn("计提归档失败: snapshotIds为空");
            return;
        }
        try {
            log.info("开始计提归档: snapshotIds={}, count={}", snapshotIds, snapshotIds.size());

            // 1. 在归档前，查询 ReconBillView 中关联这些快照的账单ID列表
            List<Long> relatedBillIds = queryBillIdsBySnapshotIds(snapshotIds);

            // 2. 归档 ReconAccrualView 中关联的计提记录
            int accrualViewCount = reconResultWriter.markAccrualViewRecordsForArchiveBySnapshotIds(snapshotIds);
            // 3. 归档 ReconBillView 中关联的计提记录（账单对账中关联了这些快照的记录）
            int billViewCount = reconResultWriter.markBillViewRecordsForArchiveBySnapshotIds(snapshotIds);

            log.info("计提归档完成: snapshotIds={}, accrualView归档={}, billView归档={}, 关联账单数={}",
                    snapshotIds.size(), accrualViewCount, billViewCount, relatedBillIds.size());

            // 4. 触发账单对账，重新对账相关账单
            if (CollUtil.isNotEmpty(relatedBillIds)) {
                // 4.1 在发送MQ前，将相关账单的对账状态改为待对账（0）
                resetBillReconciledFlag(relatedBillIds);

                // 4.2 发送MQ触发账单对账
                ReconTaskMessage message = ReconTaskMessage.builder()
                        .billIds(relatedBillIds)
                        .traceId(UUID.randomUUID().toString())
                        .forceRefresh(true)
                        .build();
                triggerBillReconciliation(message);
                log.info("计提归档后触发账单对账: snapshotIds={}, billIds={}, count={}",
                        snapshotIds.size(), relatedBillIds, relatedBillIds.size());
            }
        } catch (Exception e) {
            log.error("计提归档异常: snapshotIds={}, count={}", snapshotIds, snapshotIds.size(), e);
            throw e;
        }
    }

    /**
     * 执行账单归档标记的核心逻辑
     * 归档账单视角的对账记录，同时归档计提视角中关联的账单记录
     * 归档后触发计提对账，重新对账相关计提
     *
     * @param billIds 账单ID列表
     */
    private void doMarkBillForArchive(List<Long> billIds) {
        if (CollUtil.isEmpty(billIds)) {
            log.warn("账单归档失败: billIds为空");
            return;
        }
        try {
            log.info("开始账单归档: billIds={}, count={}", billIds, billIds.size());

            // 1. 在归档前，查询 ReconAccrualView 中关联这些账单的快照ID列表
            List<Long> relatedSnapshotIds = querySnapshotIdsByBillIds(billIds);

            // 2. 归档 ReconBillView 中关联的账单记录
            int billViewCount = reconResultWriter.markBillViewRecordsForArchiveByBillIds(billIds);
            // 3. 归档 ReconAccrualView 中关联的账单记录（计提对账中关联了这些账单的记录）
            int accrualViewCount = reconResultWriter.markAccrualViewRecordsForArchiveByBillIds(billIds);

            log.info("账单归档完成: billIds={}, billView归档={}, accrualView归档={}, 关联快照数={}",
                    billIds.size(), billViewCount, accrualViewCount, relatedSnapshotIds.size());

            // 4. 触发计提对账，重新对账相关计提
            if (CollUtil.isNotEmpty(relatedSnapshotIds)) {
                // 4.1 在发送MQ前，将相关计提快照的对账状态改为待对账（0）
                resetSnapshotReconciledFlag(relatedSnapshotIds);

                // 4.2 发送MQ触发计提对账
                ReconTaskMessage message = ReconTaskMessage.builder()
                        .snapshotIds(relatedSnapshotIds)
                        .traceId(UUID.randomUUID().toString())
                        .forceRefresh(true)
                        .build();
                triggerAccrualReconciliation(message);
                log.info("账单归档后触发计提对账: billIds={}, snapshotIds={}, count={}",
                        billIds.size(), relatedSnapshotIds, relatedSnapshotIds.size());
            }
        } catch (Exception e) {
            log.error("账单归档异常: billIds={}, count={}", billIds, billIds.size(), e);
            throw e;
        }
    }

    /**
     * 发送计提对账MQ消息
     *
     * @param request 对账任务消息
     */
    private void sendAccrualReconMessage(ReconTaskMessage request) {
        try {
            rabbitTemplate.convertAndSend(MQConstants.EXCHANGE, MQConstants.RECON_ACCRUAL_TRIGGER_ROUTING_KEY, request);
            log.info("触发计提对账MQ发送成功: snapshotIds={}, count={}, forceRefresh={}, traceId={}",
                    request.getSnapshotIds(), request.getSnapshotIds().size(),
                    request.getForceRefresh(), request.getTraceId());
        } catch (Exception ex) {
            log.error("触发计提对账MQ发送失败: snapshotIds={}, count={}, traceId={}",
                    request.getSnapshotIds(), request.getSnapshotIds().size(), request.getTraceId(), ex);
        }
    }

    /**
     * 发送账单对账MQ消息
     *
     * @param request 对账任务消息
     */
    private void sendBillReconMessage(ReconTaskMessage request) {
        try {
            rabbitTemplate.convertAndSend(MQConstants.EXCHANGE, MQConstants.RECON_BILL_TRIGGER_ROUTING_KEY, request);
            log.info("触发账单对账MQ发送成功: billIds={}, count={}, forceRefresh={}, traceId={}",
                    request.getBillIds(), request.getBillIds().size(),
                    request.getForceRefresh(), request.getTraceId());
        } catch (Exception ex) {
            log.error("触发账单对账MQ发送失败: billIds={}, count={}, traceId={}",
                    request.getBillIds(), request.getBillIds().size(), request.getTraceId(), ex);
        }
    }

    /**
     * 批量重置账单对账状态为待对账（0）
     * 注意：此方法不包含事务注解，由调用方管理事务
     *
     * @param billIds 账单ID列表
     */
    private void resetBillReconciledFlag(List<Long> billIds) {
        if (CollUtil.isEmpty(billIds)) {
            return;
        }
        Date now = new Date();
        LambdaUpdateWrapper<StorageBillWide> wrapper = new LambdaUpdateWrapper<>();
        wrapper.in(StorageBillWide::getId, billIds)
                .set(StorageBillWide::getReconciledFlag, 0)
                .set(StorageBillWide::getReconciledTime, now);
        int count = storageBillWideMapper.update(null, wrapper);
        log.info("重置账单对账状态为待对账: billIds={}, count={}, 更新记录数={}",
                billIds.size(), billIds, count);
    }

    /**
     * 批量重置计提快照对账状态为待对账（0）
     * 注意：此方法不包含事务注解，由调用方管理事务
     *
     * @param snapshotIds 快照ID列表
     */
    private void resetSnapshotReconciledFlag(List<Long> snapshotIds) {
        if (CollUtil.isEmpty(snapshotIds)) {
            return;
        }
        Date now = new Date();
        LambdaUpdateWrapper<FeeAccrualSnapshot> wrapper = new LambdaUpdateWrapper<>();
        wrapper.in(FeeAccrualSnapshot::getId, snapshotIds)
                .set(FeeAccrualSnapshot::getReconciledFlag, 0)
                .set(FeeAccrualSnapshot::getReconciledTime, now);
        int count = feeAccrualSnapshotService.getBaseMapper().update(null, wrapper);
        log.info("重置计提快照对账状态为待对账: snapshotIds={}, count={}, 更新记录数={}",
                snapshotIds.size(), snapshotIds, count);
    }

    @Override
    public void reconcileByCondition(ReconReconcileRequest request) {
        if (request == null) {
            log.warn("重新对账失败: request为空");
            return;
        }

        log.info("开始重新对账: vendorCode={}, invoiceNo={}, sheetNames={}",
                request.getVendorCode(), request.getInvoiceNo(), request.getSheetNames());

        // 1. 检查Redis防重复提交
        String lockKey = buildReconcileLockKey(request);
        if (stringRedisTemplate != null) {
            Boolean exists = stringRedisTemplate.hasKey(lockKey);
            if (Boolean.TRUE.equals(exists)) {
                log.warn("重新对账失败: 短时间内重复提交，请稍后再试, vendorCode={}, invoiceNo={}, sheetNames={}",
                        request.getVendorCode(), request.getInvoiceNo(), request.getSheetNames());
                return;
            }
            // 设置防重复提交标记，30分钟过期
            stringRedisTemplate.opsForValue().set(lockKey, "1", Duration.ofSeconds(DUPLICATE_SUBMIT_EXPIRE_SECONDS));
            log.info("设置防重复提交标记: lockKey={}, expireSeconds={}", lockKey, DUPLICATE_SUBMIT_EXPIRE_SECONDS);
        }

        // 2. 异步处理，避免阻塞主线程
        commonThreadPoolExecutor.execute(() -> {
            try {
                doReconcileByCondition(request, lockKey);
            } catch (Exception e) {
                log.error("异步重新对账处理异常: vendorCode={}, invoiceNo={}, sheetNames={}",
                        request.getVendorCode(), request.getInvoiceNo(), request.getSheetNames(), e);
            } finally {
                // 处理完成后清除Redis标记（如果处理时间较短，可能还未过期）
                if (stringRedisTemplate != null && StrUtil.isNotBlank(lockKey)) {
                    stringRedisTemplate.delete(lockKey);
                    log.info("清除防重复提交标记: lockKey={}", lockKey);
                }
            }
        });

        log.info("重新对账任务已提交到线程池: vendorCode={}, invoiceNo={}, sheetNames={}",
                request.getVendorCode(), request.getInvoiceNo(), request.getSheetNames());
    }

    /**
     * 执行重新对账的核心逻辑
     * 分批查询和更新，每批使用独立事务，保证可见性
     * 只查询已对账的记录（reconciledFlag=1），更新后变为0，下次查询不会再查到
     */
    private void doReconcileByCondition(ReconReconcileRequest request, String lockKey) {
        int batchSize = ReconConstants.BATCH_SIZE;
        int batchNumber = 0;
        int totalUpdated = 0;
        boolean hasMore = true;

        log.info("开始分批查询和更新: vendorCode={}, invoiceNo={}, sheetNames={}, batchSize={}",
                request.getVendorCode(), request.getInvoiceNo(), request.getSheetNames(), batchSize);

        // 循环分批查询和更新
        while (hasMore) {
            batchNumber++;

            // 1. 分批查询账单ID列表（只查询已对账的记录，reconciledFlag=1）
            LambdaQueryWrapper<StorageBillWide> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(StorageBillWide::getVendorCode, request.getVendorCode())
                    .eq(StorageBillWide::getInvoiceNo, request.getInvoiceNo())
                    .eq(StorageBillWide::getArchiveStatus, 0)
                    .eq(StorageBillWide::getReconciledFlag, 1); // 只查询已对账的记录

            if (CollUtil.isNotEmpty(request.getSheetNames())) {
                queryWrapper.in(StorageBillWide::getSheetName, request.getSheetNames());
            }
            queryWrapper.select(StorageBillWide::getId)
                    .orderByAsc(StorageBillWide::getId) // 按ID排序，保证分页稳定性
                    .last("LIMIT " + batchSize);

            List<StorageBillWide> bills = storageBillWideMapper.selectList(queryWrapper);
            if (CollUtil.isEmpty(bills)) {
                log.info("第 {} 批查询无数据，处理完成", batchNumber);
                hasMore = false;
                break;
            }

            List<Long> batchBillIds = bills.stream()
                    .map(StorageBillWide::getId)
                    .filter(Objects::nonNull)
                    .distinct()
                    .collect(Collectors.toList());

            log.info("第 {} 批查询到 {} 条已对账的账单记录，开始更新", batchNumber, batchBillIds.size());

            // 2. 分批更新对账标识（独立事务，确保提交后再发送MQ）
            // 更新后 reconciledFlag 变为 0，下次查询不会再查到这些记录
            int updatedCount = resetBillReconciledFlagInBatch(request.getVendorCode(), request.getInvoiceNo(), batchBillIds);
            totalUpdated += updatedCount;
            log.info("第 {} 批更新完成，更新记录数: {}", batchNumber, updatedCount);

            // 3. 分批发送MQ（事务已提交，消费者可以读取到最新数据）
            try {
                ReconTaskMessage message = ReconTaskMessage.builder()
                        .billIds(new ArrayList<>(batchBillIds))
                        .traceId(UUID.randomUUID().toString())
                        .forceRefresh(true)
                        .build();
                rabbitTemplate.convertAndSend(MQConstants.EXCHANGE, MQConstants.RECON_BILL_TRIGGER_ROUTING_KEY, message);
                log.info("第 {} 批账单对账MQ发送成功: billIds数量={}, traceId={}",
                        batchNumber, batchBillIds.size(), message.getTraceId());
            } catch (Exception ex) {
                log.error("第 {} 批账单对账MQ发送失败: billIds数量={}",
                        batchNumber, batchBillIds.size(), ex);
            }

            // 4. 判断是否还有更多数据（如果查询结果数量小于批次大小，说明没有更多数据了）
            if (bills.size() < batchSize) {
                hasMore = false;
            }
        }

        log.info("重新对账完成: vendorCode={}, invoiceNo={}, sheetNames={}, 总批次数={}, 总更新数={}",
                request.getVendorCode(), request.getInvoiceNo(), request.getSheetNames(),
                batchNumber, totalUpdated);
    }

    /**
     * 构建防重复提交的Redis key
     * 格式: tms-fee-biz:recon:reconcile:{vendorCode}:{invoiceNo}:{sheetNamesHash}
     */
    private String buildReconcileLockKey(ReconReconcileRequest request) {
        StringBuilder keyBuilder = new StringBuilder(RedisKeys.RECON_RECONCILE_LOCK);
        keyBuilder.append(request.getVendorCode()).append(":");
        keyBuilder.append(request.getInvoiceNo()).append(":");

        // 对sheetNames进行hash，避免key过长
        String sheetNamesStr = CollUtil.isEmpty(request.getSheetNames())
                ? "all"
                : String.join(",", request.getSheetNames());
        String sheetNamesHash = md5Hash(sheetNamesStr);
        keyBuilder.append(sheetNamesHash);

        return keyBuilder.toString();
    }

    /**
     * MD5哈希，用于生成短key
     */
    private String md5Hash(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("MD5");
            byte[] hashBytes = md.digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : hashBytes) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            log.error("MD5哈希计算失败: input={}", input, e);
            return String.valueOf(input.hashCode());
        }
    }

    /**
     * 分批重置账单对账状态为待对账（0）
     * 使用独立事务，确保更新提交后再发送MQ，避免消费者读取到旧数据
     *
     * @param billIds 账单ID列表（单批）
     * @return 更新记录数
     */
    @Transactional(rollbackFor = Exception.class)
    public int resetBillReconciledFlagInBatch(String vendorCode, String invoiceNo, List<Long> billIds) {
        if (CollUtil.isEmpty(billIds)) {
            return 0;
        }
        LambdaUpdateWrapper<StorageBillWide> wrapper = new LambdaUpdateWrapper<>();
        wrapper.in(StorageBillWide::getId, billIds)
                .set(StorageBillWide::getReconciledFlag, 0);
        int count = storageBillWideMapper.update(null, wrapper);
        log.info("分批重置账单对账状态为待对账: vendorCode={}, invoiceNo={}, billIds数量={}, 更新记录数={}", vendorCode, invoiceNo, billIds.size(), count);
        return count;
    }

}
