package org.bsq.tms.fee.modules.reconciliation.processor;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.fee.modules.reconciliation.domain.entity.ReconAccrualView;
import org.bsq.tms.fee.modules.reconciliation.domain.entity.ReconBillView;
import org.bsq.tms.fee.modules.reconciliation.domain.entity.ReconDiffDetail;
import org.bsq.tms.fee.modules.reconciliation.domain.enums.DiffType;
import org.bsq.tms.fee.modules.reconciliation.mapper.ReconAccrualViewMapper;
import org.bsq.tms.fee.modules.reconciliation.mapper.ReconBillViewMapper;
import org.bsq.tms.fee.modules.reconciliation.mapper.ReconDiffDetailMapper;
import org.bsq.tms.fee.modules.storage.domain.entity.StorageBillWide;
import org.bsq.tms.fee.modules.storage.mapper.StorageBillWideMapper;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 重复对账标记处理器
 * 处理账单对账表和计提对账表的重复对账标记
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DuplicateChargeProcessor {

    private final ReconBillViewMapper reconBillViewMapper;
    private final ReconAccrualViewMapper reconAccrualViewMapper;
    private final ReconDiffDetailMapper reconDiffDetailMapper;
    private final StorageBillWideMapper storageBillWideMapper;

    /**
     * 处理账单对账表的重复对账标记
     * 根据List<BillId>找到所有的账单对账记录 -> 找到所有计提明细id -> 根据所有的计提明细id进行重复对账判定 -> 更新计提对账表中记录的重复对账打标
     * 
     * @param billIds 处理的账单ID列表
     */
    @Transactional(rollbackFor = Exception.class, propagation = Propagation.REQUIRES_NEW)
    public void processForBills(List<Long> billIds) {
        if (CollUtil.isEmpty(billIds)) {
            return;
        }

        log.info("开始批量处理重复对账标记（账单对账表） | billIds={}, count={}", billIds, billIds.size());

        // 1. 根据List<BillId>找到所有的账单对账记录
        LambdaQueryWrapper<ReconBillView> wrapper = new LambdaQueryWrapper<>();
        wrapper.in(ReconBillView::getStorageBillWideId, billIds)
                .eq(ReconBillView::getArchiveStatus, 0)
                .isNotNull(ReconBillView::getFeeAccrualDetailId);
        List<ReconBillView> billViews = reconBillViewMapper.selectList(wrapper);

        if (CollUtil.isEmpty(billViews)) {
            log.info("未找到需要处理的对账记录 | billIds={}", billIds);
            return;
        }

        // 2. 找到所有计提明细id
        Set<Long> accrualDetailIds = billViews.stream()
                .map(ReconBillView::getFeeAccrualDetailId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        if (CollUtil.isEmpty(accrualDetailIds)) {
            log.info("未找到计提明细ID | billIds={}", billIds);
            return;
        }

        // 3. 根据所有的计提明细id进行重复对账判定，更新计提对账表中记录的重复对账打标
        for (Long accrualDetailId : accrualDetailIds) {
            processDuplicateChargeForAccrual(accrualDetailId);
        }

        log.info("批量处理重复对账标记完成（账单对账表） | billIds={}, count={}", billIds, billIds.size());
    }

    /**
     * 处理计提对账表的重复对账标记
     * 
     * @param accrualDetailIds 处理的计提明细ID列表
     */
    @Transactional(rollbackFor = Exception.class, propagation = Propagation.REQUIRES_NEW)
    public void processForAccruals(List<Long> accrualDetailIds) {
        if (CollUtil.isEmpty(accrualDetailIds)) {
            return;
        }

        log.info("开始批量处理重复对账标记（计提对账表） | accrualDetailIds={}, count={}", accrualDetailIds, accrualDetailIds.size());

        // 查询所有计提对账记录，按计提明细ID分组处理
        LambdaQueryWrapper<ReconAccrualView> wrapper = new LambdaQueryWrapper<>();
        wrapper.in(ReconAccrualView::getFeeAccrualDetailId, accrualDetailIds)
                .eq(ReconAccrualView::getArchiveStatus, 0)
                .isNotNull(ReconAccrualView::getStorageBillWideId);
        List<ReconAccrualView> accrualViews = reconAccrualViewMapper.selectList(wrapper);

        if (CollUtil.isEmpty(accrualViews)) {
            log.info("未找到需要处理的对账记录 | accrualDetailIds={}", accrualDetailIds);
            return;
        }

        Map<Long, List<ReconAccrualView>> accrualToViewsMap = accrualViews.stream()
                .filter(view -> view.getFeeAccrualDetailId() != null)
                .collect(Collectors.groupingBy(ReconAccrualView::getFeeAccrualDetailId));

        for (Long accrualDetailId : accrualToViewsMap.keySet()) {
            processDuplicateChargeForAccrual(accrualDetailId);
        }

        log.info("批量处理重复对账标记完成（计提对账表） | accrualDetailIds={}, count={}", accrualDetailIds, accrualDetailIds.size());
    }

    /**
     * 处理单个账单和关联计提明细的重复收打标
     * 
     * @param billId 账单ID
     * @param accrualDetailIds 涉及的计提明细ID列表
     */
    @Transactional(rollbackFor = Exception.class, propagation = Propagation.REQUIRES_NEW)
    public void processForBillAndAccruals(Long billId, List<Long> accrualDetailIds) {
        if (billId == null || CollUtil.isEmpty(accrualDetailIds)) {
            return;
        }

        log.info("开始处理重复对账标记（单账单维度） | billId={}, accrualDetailIds={}, count={}", 
                billId, accrualDetailIds, accrualDetailIds.size());

        // 查询所有关联的账单对账记录，按计提明细ID分组处理
        LambdaQueryWrapper<ReconBillView> billViewWrapper = new LambdaQueryWrapper<>();
        billViewWrapper.in(ReconBillView::getFeeAccrualDetailId, accrualDetailIds)
                .eq(ReconBillView::getArchiveStatus, 0)
                .isNotNull(ReconBillView::getStorageBillWideId);
        List<ReconBillView> allBillViews = reconBillViewMapper.selectList(billViewWrapper);

        if (CollUtil.isEmpty(allBillViews)) {
            log.info("未找到需要处理的对账记录 | billId={}, accrualDetailIds={}", billId, accrualDetailIds);
            return;
        }

        Set<Long> accrualDetailIdSet = allBillViews.stream()
                .map(ReconBillView::getFeeAccrualDetailId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        for (Long accrualDetailId : accrualDetailIdSet) {
            processDuplicateChargeForAccrual(accrualDetailId);
        }

        log.info("处理重复对账标记完成（单账单维度） | billId={}, accrualDetailIds={}, count={}", 
                billId, accrualDetailIds, accrualDetailIds.size());
    }

    /**
     * 根据计提明细ID进行重复对账判定，更新对账表中记录的重复对账打标
     */
    private void processDuplicateChargeForAccrual(Long accrualDetailId) {
        // 查询该计提明细对应的所有计提对账记录
        LambdaQueryWrapper<ReconAccrualView> accrualViewWrapper = new LambdaQueryWrapper<>();
        accrualViewWrapper.eq(ReconAccrualView::getFeeAccrualDetailId, accrualDetailId)
                .eq(ReconAccrualView::getArchiveStatus, 0)
                .isNotNull(ReconAccrualView::getStorageBillWideId);
        List<ReconAccrualView> accrualViews = reconAccrualViewMapper.selectList(accrualViewWrapper);

        if (CollUtil.isEmpty(accrualViews) || accrualViews.size() <= 1) {
            return;
        }

        // 查询该计提明细对应的所有账单ID
        List<Long> billIds = accrualViews.stream()
                .map(ReconAccrualView::getStorageBillWideId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());

        if (CollUtil.isEmpty(billIds)) {
            return;
        }

        // 查询对应的账单信息，用于判断重复收
        LambdaQueryWrapper<StorageBillWide> billWrapper = new LambdaQueryWrapper<>();
        billWrapper.in(StorageBillWide::getId, billIds);
        List<StorageBillWide> bills = storageBillWideMapper.selectList(billWrapper);

        if (CollUtil.isEmpty(bills) || bills.size() <= 1) {
            return;
        }

        // 判断是否有重复收：检查发票号是否都不同
        Set<String> invoiceNos = bills.stream()
                .map(StorageBillWide::getInvoiceNo)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        // 如果发票号数量等于账单数量，说明所有发票号都不同，需要标记重复收
        boolean hasDuplicateCharge = invoiceNos.size() == bills.size() && invoiceNos.size() > 1;
        Long earliestBillId = null;
        
        if (hasDuplicateCharge) {
            // 按时间排序账单，最早的1条不标记，其他的都标记为重复收费
            List<StorageBillWide> sortedBills = sortBillsByBillingTime(bills);
            earliestBillId = sortedBills.get(0).getId();
        }

        // 更新计提对账表的重复对账打标
        for (ReconAccrualView accrualView : accrualViews) {
            if (accrualView.getStorageBillWideId() == null || accrualView.getId() == null) {
                continue;
            }
            boolean shouldHaveDuplicateCharge = hasDuplicateCharge 
                    && earliestBillId != null 
                    && !earliestBillId.equals(accrualView.getStorageBillWideId());
            updateDuplicateChargeTag(accrualView.getId(), accrualView.getStorageBillWideId(), 
                    accrualDetailId, "ACCRUAL", shouldHaveDuplicateCharge);
        }

        // 更新账单对账表的重复对账打标
        LambdaQueryWrapper<ReconBillView> billViewQueryWrapper = new LambdaQueryWrapper<>();
        billViewQueryWrapper.eq(ReconBillView::getFeeAccrualDetailId, accrualDetailId)
                .eq(ReconBillView::getArchiveStatus, 0)
                .isNotNull(ReconBillView::getStorageBillWideId);
        List<ReconBillView> relatedBillViews = reconBillViewMapper.selectList(billViewQueryWrapper);

        for (ReconBillView billView : relatedBillViews) {
            if (billView.getStorageBillWideId() == null || billView.getId() == null) {
                continue;
            }
            boolean shouldHaveDuplicateCharge = hasDuplicateCharge 
                    && earliestBillId != null 
                    && !earliestBillId.equals(billView.getStorageBillWideId());
            updateDuplicateChargeTag(billView.getId(), billView.getStorageBillWideId(), 
                    accrualDetailId, "BILL", shouldHaveDuplicateCharge);
        }
    }

    /**
     * 按账单时间排序账单列表
     */
    private List<StorageBillWide> sortBillsByBillingTime(List<StorageBillWide> bills) {
        return bills.stream()
                .sorted((b1, b2) -> {
                    Date date1 = b1.getBillingTime();
                    Date date2 = b2.getBillingTime();
                    if (date1 == null && date2 == null) {
                        return 0;
                    } else if (date1 == null) {
                        return 1;
                    } else if (date2 == null) {
                        return -1;
                    } else {
                        return date1.compareTo(date2);
                    }
                })
                .collect(Collectors.toList());
    }

    /**
     * 更新重复收打标
     * @param reconViewId 对账视图ID
     * @param billId 账单ID
     * @param accrualDetailId 计提明细ID
     * @param perspective 视角：BILL 或 ACCRUAL
     * @param shouldHaveDuplicateCharge 是否应该有重复收打标
     */
    private void updateDuplicateChargeTag(Long reconViewId, Long billId, Long accrualDetailId, 
                                         String perspective, boolean shouldHaveDuplicateCharge) {
        LambdaQueryWrapper<ReconDiffDetail> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(ReconDiffDetail::getReconViewId, reconViewId)
                .eq(ReconDiffDetail::getPerspective, perspective)
                .eq(ReconDiffDetail::getDiffType, DiffType.DUPLICATE_CHARGE.getCode())
                .eq(ReconDiffDetail::getTagSource, 0)
                .eq(ReconDiffDetail::getIsDeleted, 0);
        ReconDiffDetail existingTag = reconDiffDetailMapper.selectOne(queryWrapper);

        if (shouldHaveDuplicateCharge) {
            if (existingTag == null) {
                ReconDiffDetail newTag = new ReconDiffDetail();
                newTag.setReconViewId(reconViewId);
                newTag.setPerspective(perspective);
                newTag.setDiffType(DiffType.DUPLICATE_CHARGE.getCode());
                newTag.setStorageBillWideId(billId);
                newTag.setFeeAccrualDetailId(accrualDetailId);
                newTag.setBillValue(null);
                newTag.setAccrualValue(null);
                newTag.setDiffAmount(null);
                newTag.setIsDeleted(0);
                newTag.setTagSource(0);
                reconDiffDetailMapper.insert(newTag);
                log.info("新增重复收打标（{}对账表） | reconViewId={}, billId={}, accrualDetailId={}",
                        perspective, reconViewId, billId, accrualDetailId);
            } else if (existingTag.getIsDeleted() != null && existingTag.getIsDeleted() == 1) {
                existingTag.setIsDeleted(0);
                reconDiffDetailMapper.updateById(existingTag);
                log.info("恢复重复收打标（{}对账表） | reconViewId={}, billId={}, accrualDetailId={}",
                        perspective, reconViewId, billId, accrualDetailId);
            }
        } else {
            if (existingTag != null) {
                existingTag.setIsDeleted(1);
                reconDiffDetailMapper.updateById(existingTag);
                log.info("删除重复收打标（{}对账表） | reconViewId={}, billId={}, accrualDetailId={}",
                        perspective, reconViewId, billId, accrualDetailId);
            }
        }
    }
}
