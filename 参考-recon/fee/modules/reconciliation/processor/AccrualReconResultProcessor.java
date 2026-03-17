package org.bsq.tms.fee.modules.reconciliation.processor;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.common.log.entity.OperationLog;
import org.bsq.tms.common.service.IOperationLogSaveService;
import org.bsq.tms.fee.common.enums.ReconBillNoType;
import org.bsq.tms.fee.modules.accrual.domain.entity.FeeAccrualDetail;
import org.bsq.tms.fee.modules.accrual.domain.entity.FeeAccrualSnapshot;
import org.bsq.tms.fee.modules.accrual.mapper.FeeAccrualDetailMapper;
import org.bsq.tms.fee.modules.accrual.mapper.FeeAccrualSnapshotMapper;
import org.bsq.tms.fee.modules.accrual.service.FeeAccrualDetailService;
import org.bsq.tms.fee.modules.accrual.service.FeeAccrualSnapshotService;
import org.bsq.tms.fee.modules.reconciliation.domain.dto.BillReconCompareDTO;
import org.bsq.tms.fee.modules.reconciliation.domain.dto.ReconDiffThresholdMetricDTO;
import org.bsq.tms.fee.modules.reconciliation.domain.dto.ReconTaskMessage;
import org.bsq.tms.fee.modules.reconciliation.domain.entity.ReconAccrualView;
import org.bsq.tms.fee.modules.reconciliation.domain.entity.ReconBillView;
import org.bsq.tms.fee.modules.reconciliation.domain.entity.ReconDiffDetail;
import org.bsq.tms.fee.modules.reconciliation.domain.enums.DiffType;
import org.bsq.tms.fee.modules.reconciliation.domain.enums.ReconSourceType;
import org.bsq.tms.fee.modules.reconciliation.domain.vo.BillRecordContext;
import org.bsq.tms.fee.modules.reconciliation.domain.vo.DiffCalculationContext;
import org.bsq.tms.fee.modules.reconciliation.domain.vo.DiffResult;
import org.bsq.tms.fee.modules.reconciliation.mapper.ReconAccrualViewMapper;
import org.bsq.tms.fee.modules.reconciliation.service.ReconDiffDetailService;
import org.bsq.tms.fee.modules.reconciliation.utils.LogHandlerUtils;
import org.bsq.tms.fee.modules.storage.domain.entity.StorageBillWide;
import org.jeecg.bestqi.UserContext;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.bsq.tms.fee.common.enums.BusinessLogTypeEnum.RECONCILIATION_ACCRUAL;

/**
 * 计提对账结果处理器
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AccrualReconResultProcessor {

    private final FeeAccrualSnapshotMapper feeAccrualSnapshotMapper;
    private final FeeAccrualDetailMapper feeAccrualDetailMapper;
    private final ReconAccrualViewMapper reconAccrualViewMapper;
    private final AccrualViewBuilder accrualViewBuilder;
    private final DiffCalculator diffCalculator;
    private final DiffDetailBuilder diffDetailBuilder;
    private final ReconContextBuilder contextBuilder;
    private final ReconResultWriter reconResultWriter;
    private final ReconDiffDetailService reconDiffDetailService;
    private final FeeAccrualSnapshotService feeAccrualSnapshotService;
    private final FeeAccrualDetailService feeAccrualDetailService;
    private final IOperationLogSaveService operationLogSaveService;
    private final AccrualViewFromBillViewBuilder accrualViewFromBillViewBuilder;
    private final LogHandlerUtils logHandlerUtils;


    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");


    /**
     * 保存或更新计提对账记录
     * 查找两种记录：计提明细+账单id 和 计提明细+空账单id
     * 如果计提明细+账单id存在则更新，不存在计提明细+账单id但存在计提明细+空账单id也要更新，如果两种都不存在则新增
     *
     * @param accrualView     要保存或更新的计提对账视图
     * @param snapshotId      快照ID
     * @param accrualDetailId 计提明细ID
     * @param billId          账单ID（可为null，表示单边计提记录）
     * @return 保存或更新后的计提对账视图ID
     */
    private Long saveOrUpdateAccrualView(ReconAccrualView accrualView, Long snapshotId, Long accrualDetailId, Long billId) {
        if (accrualView == null || accrualDetailId == null) {
            return null;
        }

        // 1. 先查找所有可能的记录
        ReconAccrualView existingViewInDb = null;

        // 1.1 查找计提明细+账单id的记录（如果billId不为null）
        if (billId != null) {
            existingViewInDb = reconAccrualViewMapper.selectOne(
                    new LambdaQueryWrapper<ReconAccrualView>()
                            .eq(ReconAccrualView::getFeeAccrualDetailId, accrualDetailId)
                            .eq(ReconAccrualView::getStorageBillWideId, billId)
                            .eq(ReconAccrualView::getArchiveStatus, 0)
                            .eq(ReconAccrualView::getIsDeleted, 0)
                            .last("LIMIT 1"));
        }

        // 1.2 如果没找到detailId+billId的记录，查找detailId存在但是billId为空的记录
        if (existingViewInDb == null) {
            existingViewInDb = reconAccrualViewMapper.selectOne(
                    new LambdaQueryWrapper<ReconAccrualView>()
                            .eq(ReconAccrualView::getFeeAccrualDetailId, accrualDetailId)
                            .isNull(ReconAccrualView::getStorageBillWideId)
                            .eq(ReconAccrualView::getArchiveStatus, 0)
                            .eq(ReconAccrualView::getIsDeleted, 0)
                            .last("LIMIT 1"));
        }

        // 2. 根据找到的记录进行更新或新增
        if (existingViewInDb != null) {
            // 更新已存在的记录
            accrualView.setId(existingViewInDb.getId());
            accrualView.setUserTagged(existingViewInDb.getUserTagged());
            reconAccrualViewMapper.updateById(accrualView);
            log.debug("计提对账记录已更新 | accrualViewId={}, accrualDetailId={}, billId={}",
                    accrualView.getId(), accrualDetailId, billId);
            return accrualView.getId();
        } else {
            // 新增记录
            accrualView.setUserTagged(0);
            reconAccrualViewMapper.insert(accrualView);
            log.debug("计提对账记录已新增 | accrualViewId={}, accrualDetailId={}, billId={}",
                    accrualView.getId(), accrualDetailId, billId);
            return accrualView.getId();
        }
    }

    /**
     * 处理单个计提明细的对账结果（统一处理有匹配账单和无匹配账单的情况）
     * 每个计提明细+账单的组合使用独立事务，确保即使一个失败也不影响其他记录
     *
     * @param accrual            计提明细
     * @param snapshot           快照
     * @param billRecordContext  账单记录上下文
     * @param thresholdConfigMap 阈值配置映射
     * @param message            对账消息
     * @return 保存或更新后的计提对账视图ID列表
     */
    @Transactional(rollbackFor = Exception.class, propagation = Propagation.REQUIRES_NEW)
    public Long processSingleAccrualDetail(FeeAccrualDetail accrual,
                                           StorageBillWide bill,
                                           FeeAccrualSnapshot snapshot,
                                           ReconBillView billView,
                                           BillRecordContext billRecordContext,
                                           Map<String, Map<String, ReconDiffThresholdMetricDTO>> thresholdConfigMap,
                                           Map<String, String> serviceProviderToVendorCodeMap,
                                           ReconTaskMessage message) {
        if (accrual == null || accrual.getId() == null) {
            return null;
        }

        try {
            // 从billView中提取billNoResult和accrualField
            BillNoResolver.BillNoResult billNoResult = null;
            String accrualField = null;
            if (billView != null) {
                // 将字符串转换为枚举类型
                ReconBillNoType billNoType = ReconBillNoType.fromCode(billView.getReconBillNoType());
                billNoResult = new BillNoResolver.BillNoResult(
                        billView.getReconBillNo(),
                        billNoType,
                        billView.getReconBillNoAccrualField() != null
                                ? Arrays.asList(billView.getReconBillNoAccrualField())
                                : null
                );
                accrualField = billView.getReconBillNoAccrualField();
            }

            Long snapshotId = snapshot != null ? snapshot.getId() : null;

            // 统一处理逻辑，bill对象肯定存在（即使id和其他字段都为空）
            // 判断是否有有效的账单ID
            Long billId = bill != null ? bill.getId() : null;
            boolean hasValidBill = billId != null;

            // 获取对应的阈值配置
            // 优先使用bill的vendorCode，如果为空则通过serviceProvider（short_name）转换为vendorCode
            String vendorCodeForConfig = null;
            if (hasValidBill && StrUtil.isNotBlank(bill.getVendorCode())) {
                vendorCodeForConfig = bill.getVendorCode();
            } else if (accrual != null && StrUtil.isNotBlank(accrual.getServiceProvider())) {
                vendorCodeForConfig = serviceProviderToVendorCodeMap.get(accrual.getServiceProvider());
            }

            Map<String, ReconDiffThresholdMetricDTO> thresholdConfig = Collections.emptyMap();
            if (thresholdConfigMap != null && StrUtil.isNotBlank(vendorCodeForConfig)) {
                thresholdConfig = thresholdConfigMap.getOrDefault(vendorCodeForConfig, Collections.emptyMap());
            }

            String vendorCode = hasValidBill && bill.getVendorCode() != null
                    ? bill.getVendorCode()
                    : (vendorCodeForConfig != null ? vendorCodeForConfig : accrual.getServiceProvider());

            // 计算差异（不管有没有bill都要进行计算）
            DiffCalculationContext calcContext = new DiffCalculationContext(
                    List.of(bill), snapshot,
                    billNoResult != null ? billNoResult.getReconBillNo() : null,
                    vendorCode, true, thresholdConfig,
                    billRecordContext != null ? billRecordContext.baseSystemGoods : null);
            DiffResult billDiffResult = diffCalculator.calculate(bill, accrual, calcContext);

            // 构建计提对账视图
            ReconAccrualView accrualView = null;
            if (billView != null && billView.getFeeAccrualDetailId() != null) {
                accrualView = accrualViewFromBillViewBuilder.buildAccrualViewFromBillView(billView);
            } else {
                accrualView = accrualViewBuilder.buildAccrualView(
                        message, bill, accrual, snapshot, billDiffResult, billNoResult, billRecordContext, accrualField);
            }

            if (accrualView == null) {
                return null;
            }
            accrualView.setSnapshotId(snapshotId);

            // 保存或更新（查找两种记录：计提明细+账单id 和 计提明细+空账单id）
            Long accrualViewId = saveOrUpdateAccrualView(accrualView, snapshotId, accrual.getId(), billId);
            if (accrualViewId != null) {
                // 写入操作日志
                try {
                    BillReconCompareDTO compareDTO = logHandlerUtils.createBillReconCompareDTO(accrualViewId, bill, accrual);
                    operationLogSaveService.saveOperationLogWithHtml(RECONCILIATION_ACCRUAL.getCode(), accrualViewId, "账单对账", null, compareDTO);
                } catch (Exception e) {
                    log.error("账单对账日志写入失败 | accrualViewId={}, billId={}, reason={}", accrualViewId, billId, e.getMessage(), e);
                }

                // 删除历史系统打标，然后重新打标
                reconDiffDetailService.deleteOldSystemTagsForReconView(accrualViewId, ReconSourceType.ACCRUAL.getCode());

                // 构建差异明细并保存
                String errorReason = billNoResult != null && billNoResult.getReconBillNoType() != null
                        ? billNoResult.getReconBillNoTypeCode() : null;
                List<ReconDiffDetail> accrualDiffDetails = diffDetailBuilder.build(
                        accrualViewId, ReconSourceType.ACCRUAL.getCode(), bill, accrual, billDiffResult, errorReason);
                if (CollUtil.isNotEmpty(accrualDiffDetails)) {
                    reconDiffDetailService.saveBatch(accrualDiffDetails);
                    //保存异常信息
                    OperationLog log = new OperationLog();
                    for (ReconDiffDetail accrualDiffDetail : accrualDiffDetails){
                        if (accrualDiffDetail.getDiffType().equals(DiffType.ERROR.getCode())){
                            log.setId(null);
                            log.setBusinessType(RECONCILIATION_ACCRUAL.getCode());
                            log.setBusinessId(accrualViewId);
                            log.setOperationUser(UserContext.getCurrentUser().getUserId());
                            log.setChangeContent(accrualDiffDetail.getRemark());
                            operationLogSaveService.saveOperationLog(log);
                        }
                    }
                }
            }
            return accrualViewId;

        } catch (Exception ex) {
            log.error("处理单个计提明细异常 | accrualId={}", accrual.getId(), ex);
            // 不抛出异常，确保不影响其他操作
        }

        return null;
    }
}

