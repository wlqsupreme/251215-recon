package org.bsq.tms.fee.modules.reconciliation.processor;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.bsq.tms.common.log.entity.OperationLog;
import org.bsq.tms.common.service.IOperationLogSaveService;
import org.bsq.tms.fee.modules.accrual.domain.entity.FeeAccrualDetail;
import org.bsq.tms.fee.modules.accrual.domain.entity.FeeAccrualSnapshot;
import org.bsq.tms.fee.modules.accrual.mapper.FeeAccrualSnapshotMapper;
import org.bsq.tms.fee.modules.reconciliation.domain.dto.BillReconCompareDTO;
import org.bsq.tms.fee.modules.reconciliation.domain.dto.ReconDiffThresholdMetricDTO;
import org.bsq.tms.fee.modules.reconciliation.domain.dto.ReconTaskMessage;
import org.bsq.tms.fee.modules.reconciliation.domain.entity.ReconBillView;
import org.bsq.tms.fee.modules.reconciliation.domain.entity.ReconDiffDetail;
import org.bsq.tms.fee.modules.reconciliation.domain.enums.ReconSourceType;
import org.bsq.tms.fee.modules.reconciliation.domain.vo.BillRecordContext;
import org.bsq.tms.fee.modules.reconciliation.domain.vo.BillRecordProcessResult;
import org.bsq.tms.fee.modules.reconciliation.domain.vo.DiffCalculationContext;
import org.bsq.tms.fee.modules.reconciliation.domain.vo.DiffResult;
import org.bsq.tms.fee.modules.reconciliation.domain.enums.DiffType;
import org.bsq.tms.fee.modules.accrual.core.lock.LockManager;
import org.bsq.tms.fee.modules.reconciliation.mapper.ReconAccrualViewMapper;
import org.bsq.tms.fee.modules.reconciliation.mapper.ReconBillViewMapper;
import org.bsq.tms.fee.modules.reconciliation.service.ReconAccrualViewService;
import org.bsq.tms.fee.modules.reconciliation.service.ReconDiffDetailService;
import org.bsq.tms.fee.modules.reconciliation.utils.LogHandlerUtils;
import org.bsq.tms.fee.modules.storage.domain.entity.StorageBillWide;
import org.bsq.tms.fee.modules.storage.mapper.StorageBillWideMapper;
import org.jeecg.bestqi.UserContext;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.format.DateTimeFormatter;
import java.util.*;

import static org.bsq.tms.fee.common.enums.BusinessLogTypeEnum.RECONCILIATION_BILL;

/**
 * 账单对账结果处理器
 * <p>
 * 负责处理账单视角的对账结果写入，包括账单视图、计提视图和差异明细
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class BillReconResultProcessor {

    private final StorageBillWideMapper storageBillWideMapper;
    private final ReconBillViewMapper reconBillViewMapper;
    private final ReconAccrualViewMapper reconAccrualViewMapper;
    private final BillViewBuilder billViewBuilder;
    private final AccrualViewBuilder accrualViewBuilder;
    private final DiffDetailBuilder diffDetailBuilder;
    private final ReconAccrualViewService reconAccrualViewService;
    private final ReconDiffDetailService reconDiffDetailService;
    private final ReconResultWriter reconResultWriter;
    private final AccrualReconExecutor accrualReconExecutor;
    private final FeeAccrualSnapshotMapper feeAccrualSnapshotMapper;
    private final DiffCalculator diffCalculator;
    private final org.bsq.tms.fee.modules.storage.service.StorageBillWideService storageBillWideService;
    private final LogHandlerUtils logHandlerUtils;

    private final IOperationLogSaveService operationLogSaveService;
    private final LockManager lockManager;
    private final ReconContextBuilder contextBuilder;

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final int LOCK_TIMEOUT = 300; // 分布式锁超时时间（秒）


    /**
     * 处理账单维度对账结果
     * 1个账单匹配n个计提，创建1*n条对账记录
     * 处理账单对账结果（同一事务）
     * 进入MQ消费即代表对账完成，无论成功失败都要标记为已对账
     */
    @Transactional(rollbackFor = Exception.class, propagation = Propagation.REQUIRES_NEW)
    public void processBillReconResult(ReconTaskMessage message,
                                       StorageBillWide bill,
                                       List<FeeAccrualDetail> matchedAccruals,
                                       BillNoResolver.BillNoResult billNoResult,
                                       BillRecordContext billRecordContext,
                                       Map<String, ReconDiffThresholdMetricDTO> thresholdConfig,
                                       Map<Long, String> accrualFieldMap,
                                       Map<Long, FeeAccrualSnapshot> snapshotMap,
                                       List<ReconBillView> updateBillViews) {
        if (bill == null) {
            return;
        }
        updateBillViews = Optional.ofNullable(updateBillViews).orElse(Collections.emptyList());
        // 1. 先删除旧的系统自动打标记录（tag_source = 0）
        deleteOldSystemTagsForBill(bill.getId());

        // 2. 不管有没有匹配到计提，账单对账都要添加1条记录，所以没有匹配的场景也要添加1条计提明细
        matchedAccruals = CollectionUtils.isEmpty(matchedAccruals) ? new ArrayList<>() : matchedAccruals;
        List<FeeAccrualDetail> finalMatchedAccruals = new ArrayList<>();
        finalMatchedAccruals.addAll(matchedAccruals);
        if (CollectionUtils.isEmpty(finalMatchedAccruals)) {
            finalMatchedAccruals.add(new FeeAccrualDetail());  // 没有匹配到的场景
        }

        // 3. 为每个计提明细创建1条记录
        for (FeeAccrualDetail accrual : finalMatchedAccruals) {
            FeeAccrualSnapshot snapshot = accrual.getSnapshotId() != null
                    ? snapshotMap.get(accrual.getSnapshotId())
                    : null;

            // 4. 构建并保存账单视角结果
            String accrualField = accrual != null && accrual.getId() != null
                    ? accrualFieldMap.getOrDefault(accrual.getId(), null)
                    : null;
            ReconBillView billView = billViewBuilder.buildBillView(message, bill, accrual, snapshot, null, billNoResult, billRecordContext, accrualField);

            // 5. 查询已存在的记录：根据 storageBillWideId 和 feeAccrualDetailId 查询
            LambdaQueryWrapper<ReconBillView> queryWrapper = new LambdaQueryWrapper<ReconBillView>()
                    .eq(ReconBillView::getStorageBillWideId, bill.getId())
                    .eq(ReconBillView::getArchiveStatus, 0)
                    .eq(ReconBillView::getIsDeleted, 0);
            // 当 accrual 为 null 时，查询 feeAccrualDetailId 为 null 的记录；否则查询匹配的记录
            if (accrual != null && accrual.getId() != null) {
                queryWrapper.eq(ReconBillView::getFeeAccrualDetailId, accrual.getId());
            } else {
                queryWrapper.isNull(ReconBillView::getFeeAccrualDetailId);
            }
            queryWrapper.last("LIMIT 1");

            // 6. 更新db
            ReconBillView existingBillView = reconBillViewMapper.selectOne(queryWrapper);
            Integer userTagged = existingBillView != null ? existingBillView.getUserTagged() : 0;
            if (existingBillView != null) {
                billView.setId(existingBillView.getId());
                billView.setUserTagged(userTagged);
                reconBillViewMapper.updateById(billView);
            } else {
                billView.setUserTagged(0);
                reconBillViewMapper.insert(billView);
            }
            updateBillViews.add(billView);

            // 7. 写入操作日志
            if (billView.getId() != null) {
                try {
                    BillReconCompareDTO compareDTO = logHandlerUtils.createBillReconCompareDTO(billView.getId(), bill, accrual);
                    operationLogSaveService.saveOperationLogWithHtml(RECONCILIATION_BILL.getCode(), billView.getId(), "账单对账", null, compareDTO);
                } catch (Exception e) {
                    log.error("账单对账日志写入失败 | billId={}, reason={}", bill.getId(), e.getMessage(), e);
                }
            }

            // 8. 差异计算
            Long billViewId = billView.getId();
            DiffCalculationContext calcContext = new DiffCalculationContext(
                    Collections.singletonList(bill),
                    snapshot,
                    billNoResult != null ? billNoResult.getReconBillNo() : null,
                    bill != null ? bill.getVendorCode() : null,
                    false, // 账单维度
                    thresholdConfig != null ? thresholdConfig : Collections.emptyMap(),
                    billRecordContext != null ? billRecordContext.baseSystemGoods : null
            );
            DiffResult diffResult = diffCalculator.calculate(bill, accrual, calcContext);
            List<ReconDiffDetail> allDiffDetails = new ArrayList<>();
            List<ReconDiffDetail> billDiffDetails = diffDetailBuilder.build(billViewId, ReconSourceType.BILL.getCode(), bill, accrual, diffResult, null);
            if (CollUtil.isNotEmpty(billDiffDetails)) {
                allDiffDetails.addAll(billDiffDetails);
            }
            // 9. 删除历史对账差异
            reconDiffDetailService.deleteOldSystemTagsForReconView(billViewId, ReconSourceType.BILL.getCode());
            // 10. 保存对账差异
            if (CollUtil.isNotEmpty(allDiffDetails)) {
                reconDiffDetailService.saveBatch(allDiffDetails);
                //保存异常信息
                OperationLog log = new OperationLog();
                for (ReconDiffDetail accrualDiffDetail : allDiffDetails){
                    if (accrualDiffDetail.getDiffType().equals(DiffType.ERROR.getCode())){
                        log.setId(null);
                        log.setBusinessType(RECONCILIATION_BILL.getCode());
                        log.setBusinessId(billViewId);
                        log.setChangeContent(accrualDiffDetail.getRemark());
                        log.setOperationUser(UserContext.getCurrentUser().getUserId());
                        operationLogSaveService.saveOperationLog(log);
                    }
                }
            }
        }
        // 11. 处理完成后，标记账单为已对账（成功状态）
        storageBillWideService.updateReconciledFlag(bill.getId(), 1);
    }

    /**
     * 处理账单对账失败情况
     * 加锁执行，写入一条status=FAILED的对账记录，并标记账单为已对账
     * 使用独立事务，不影响其他账单的处理
     */
    @Transactional(rollbackFor = Exception.class, propagation = Propagation.REQUIRES_NEW)
    public void processBillReconFailure(ReconTaskMessage message, StorageBillWide bill, BillRecordProcessResult processResult, BillRecordContext initialContext) {
        String lockToken = null;
        String lockKey = null;
        try {
            // 1. 获取分布式锁
            lockKey = String.format("recon:key:bill:%s", bill.getId());
            log.debug("账单对账失败处理获取锁 | billId={}, lockKey={}", bill.getId(), lockKey);
            lockToken = lockManager.tryLock(lockKey, LOCK_TIMEOUT);
            if (lockToken == null) {
                log.info("账单对账失败处理锁获取失败 | billId={}, lockKey={}", bill.getId(), lockKey);
                return;
            }
            log.debug("账单对账失败处理锁获取成功 | billId={}", bill.getId());

            // 2. 获取锁后重新查询最新数据
            StorageBillWide latestBill = storageBillWideMapper.selectById(bill.getId());
            if (latestBill == null) {
                log.warn("账单对账失败处理数据不存在（锁后检查） | billId={}", bill.getId());
                return;
            }

//            // 检查是否已经对账，如果已对账则不需要再继续执行
//            if (latestBill.getReconciledFlag() != null && latestBill.getReconciledFlag() == 1) {
//                log.info("账单已对账，跳过失败处理 | billId={}", latestBill.getId());
//                return;
//            }

            // 3. 先删除旧的系统自动打标记录
            deleteOldSystemTagsForBill(latestBill.getId());

            // 4. 构建失败的账单对账记录（复用BillViewBuilder，传入null的accrual和snapshot）
            BillRecordContext billRecordContext = initialContext;
            
            // 使用BillViewBuilder构建基础视图，传入null的accrual、snapshot和diffResult
            ReconBillView failedBillView = billViewBuilder.buildBillView(
                    message, latestBill, null, null, null, 
                    processResult.getBillNoResult(), billRecordContext, null);
            
            if (failedBillView == null) {
                log.warn("账单对账失败记录构建失败 | billId={}", latestBill.getId());
                return;
            }
            
            // 设置失败状态和错误标记
            failedBillView.setStatus("FAILED");
            failedBillView.setDiffFlag(DiffType.ERROR.getCode());

            // 6. 查询是否已存在失败记录（复用BillReconResultProcessor的查询逻辑）
            LambdaQueryWrapper<ReconBillView> queryWrapper = new LambdaQueryWrapper<ReconBillView>()
                    .eq(ReconBillView::getStorageBillWideId, latestBill.getId())
                    .eq(ReconBillView::getArchiveStatus, 0)
                    .eq(ReconBillView::getIsDeleted, 0)
                    .isNull(ReconBillView::getFeeAccrualDetailId)
                    .last("LIMIT 1");
            ReconBillView existingBillView = reconBillViewMapper.selectOne(queryWrapper);

            // 7. 保存或更新失败记录（复用BillReconResultProcessor的保存逻辑）
            if (existingBillView != null) {
                failedBillView.setId(existingBillView.getId());
                failedBillView.setUserTagged(existingBillView.getUserTagged());
                reconBillViewMapper.updateById(failedBillView);
                log.info("账单对账失败记录已更新 | billId={}, reconBillViewId={}", latestBill.getId(), failedBillView.getId());
            } else {
                failedBillView.setUserTagged(0);
                reconBillViewMapper.insert(failedBillView);
                log.info("账单对账失败记录已创建 | billId={}, reconBillViewId={}", latestBill.getId(), failedBillView.getId());
            }

            // 8. 创建系统异常标记
            Long billViewId = failedBillView.getId();
            if (billViewId != null) {
                // 创建ERROR类型的DiffResult
                DiffResult errorDiffResult = new DiffResult(DiffType.ERROR);
                // 从处理结果获取错误原因，如果没有则使用默认值
                String errorReason = processResult.getErrorReason();
                if (errorReason == null || errorReason.trim().isEmpty()) {
                    errorReason = "对账处理失败";
                }
                // 构建系统异常差异明细
                List<ReconDiffDetail> errorDiffDetails = diffDetailBuilder.build(
                        billViewId, 
                        ReconSourceType.BILL.getCode(), 
                        latestBill, 
                        null, 
                        errorDiffResult, 
                        errorReason
                );
                // 删除历史对账差异
                reconDiffDetailService.deleteOldSystemTagsForReconView(billViewId, ReconSourceType.BILL.getCode());
                // 保存系统异常差异明细
                if (CollUtil.isNotEmpty(errorDiffDetails)) {
                    reconDiffDetailService.saveBatch(errorDiffDetails);
                    log.info("账单对账失败系统异常标记已创建 | billId={}, reconBillViewId={}, errorReason={}", latestBill.getId(), billViewId, errorReason);
                    //保存异常信息
                    OperationLog log = new OperationLog();
                    for (ReconDiffDetail accrualDiffDetail : errorDiffDetails){
                        if (accrualDiffDetail.getDiffType().equals(DiffType.ERROR.getCode())){
                            log.setId(null);
                            log.setBusinessType(RECONCILIATION_BILL.getCode());
                            log.setBusinessId(billViewId);
                            log.setChangeContent(accrualDiffDetail.getRemark());
                            log.setOperationUser(UserContext.getCurrentUser().getUserId());
                            operationLogSaveService.saveOperationLog(log);
                        }
                    }
                }
            }

            // 9. 标记账单为已对账
            storageBillWideService.updateReconciledFlag(latestBill.getId(), 1);
            log.info("账单对账失败处理完成 | billId={}", latestBill.getId());

        } catch (Exception ex) {
            log.error("账单对账失败处理异常 | billId={}", bill.getId(), ex);
            // 异常会触发事务回滚，不影响其他账单
        } finally {
            if (lockToken != null && lockKey != null) {
                log.debug("账单对账失败处理释放锁 | billId={}, lockKey={}", bill.getId(), lockKey);
                lockManager.releaseLock(lockKey, lockToken);
            }
        }
    }

    /**
     * 删除账单关联的旧系统自动打标记录（tag_source = 0）
     */
    private void deleteOldSystemTagsForBill(Long billId) {
        if (billId == null) {
            return;
        }

        LambdaQueryWrapper<ReconBillView> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(ReconBillView::getStorageBillWideId, billId)
                .eq(ReconBillView::getArchiveStatus, 0)
                .eq(ReconBillView::getIsDeleted, 0);
        List<ReconBillView> billViews = reconBillViewMapper.selectList(queryWrapper);

        // 逻辑删除所有系统自动打标记录
        for (ReconBillView billView : billViews) {
            if (billView.getId() != null) {
                reconDiffDetailService.deleteOldSystemTagsForReconView(billView.getId(), ReconSourceType.BILL.getCode());
            }
        }
    }
}





