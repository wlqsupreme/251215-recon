package org.bsq.tms.fee.modules.reconciliation.processor;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.bsq.tms.fee.modules.accrual.core.lock.LockManager;
import org.bsq.tms.fee.modules.accrual.domain.entity.FeeAccrualDetail;
import org.bsq.tms.fee.modules.accrual.domain.entity.FeeAccrualFeeMapping;
import org.bsq.tms.fee.modules.accrual.domain.entity.FeeAccrualSnapshot;
import org.bsq.tms.fee.modules.accrual.mapper.FeeAccrualDetailMapper;
import org.bsq.tms.fee.modules.accrual.mapper.FeeAccrualSnapshotMapper;
import org.bsq.tms.fee.modules.accrual.service.FeeAccrualDetailService;
import org.bsq.tms.fee.modules.accrual.service.FeeAccrualSnapshotService;
import org.bsq.tms.fee.modules.reconciliation.domain.dto.ReconDiffThresholdMetricDTO;
import org.bsq.tms.fee.modules.reconciliation.domain.dto.ReconTaskMessage;
import org.bsq.tms.fee.modules.reconciliation.domain.entity.ReconBillView;
import org.bsq.tms.fee.modules.reconciliation.domain.vo.BillRecordContext;
import org.bsq.tms.fee.modules.reconciliation.domain.vo.BillRecordProcessResult;
import org.bsq.tms.fee.modules.reconciliation.domain.vo.ReverseMatchResult;
import org.bsq.tms.fee.modules.reconciliation.service.ReconTriggerAppService;
import org.bsq.tms.fee.modules.storage.domain.entity.StorageBillWide;
import org.bsq.tms.fee.modules.storage.mapper.StorageBillWideMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 计提对账执行器
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AccrualReconExecutor {

    private final ReconDataReader reconDataReader;
    private final ReconConfigLoader configLoader;
    private final ReconMatcher reconMatcher;
    private final FeeAccrualDetailMapper feeAccrualDetailMapper;
    private final ReconTriggerAppService reconTriggerAppService;
    private final ReconContextBuilder contextBuilder;
    private final AccrualReconResultProcessor accrualReconResultProcessor;
    private final BillNoResolver billNoResolver;
    private final LockManager lockManager;
    private final FeeAccrualSnapshotMapper feeAccrualSnapshotMapper;
    private final StorageBillWideMapper storageBillWideMapper;
    private final FeeAccrualDetailService feeAccrualDetailService;
    private final FeeAccrualSnapshotService feeAccrualSnapshotService;
    private final DuplicateChargeProcessor duplicateChargeProcessor;

    /**
     * 是否启用计提对账MQ消费开关
     */
    @Value("${reconciliation.accrual.mq.enabled:false}")
    private Boolean accrualReconMqEnabled;

    /**
     * 执行计提对账
     */
    public void execute(ReconTaskMessage message) {
        // 检查开关配置
        if (Boolean.FALSE.equals(accrualReconMqEnabled)) {
            log.info("计提对账跳过 | reason=MQ消费开关已关闭, accrualReconMqEnabled={}", accrualReconMqEnabled);
            return;
        }

        if (CollUtil.isEmpty(message.getSnapshotIds())) {
            log.info("计提对账跳过 | reason=snapshotIds为空");
            return;
        }

        log.info("计提对账开始 | snapshotIds={}, count={}", message.getSnapshotIds(), message.getSnapshotIds().size());

        // 直接处理所有快照ID
        processBatch(message);

        log.info("计提对账完成 | snapshotIds={}, count={}", message.getSnapshotIds(), message.getSnapshotIds().size());
    }

    /**
     * 处理快照数据（计提自身触发场景）
     * 只处理计提自身触发的对账，反向匹配账单并发送账单MQ
     */
    private void processBatch(ReconTaskMessage message) {
        // 1. 根据ID列表读取计提快照数据
        List<FeeAccrualSnapshot> snapshotPage = reconDataReader.fetchAccrualsByScope(message);
        if (CollUtil.isEmpty(snapshotPage)) {
            log.info("1. 计提无数据 | snapshotIds={}, count={}", message.getSnapshotIds(),
                    CollUtil.isEmpty(message.getSnapshotIds()) ? 0 : message.getSnapshotIds().size());
            return;
        }

        try {
            // 2. 加载计提明细
            List<Long> snapshotIds = snapshotPage.stream().map(FeeAccrualSnapshot::getId).collect(Collectors.toList());
            Map<Long, List<FeeAccrualDetail>> snapshotToDetails = loadAccrualDetails(snapshotIds);

            // 3. 批量预处理：收集所有需要查询的数据
            List<FeeAccrualDetail> allAccrualDetails = snapshotToDetails.values().stream()
                    .flatMap(List::stream)
                    .collect(Collectors.toList());

            // 4. 计提触发场景：反向匹配账单 → 发送账单MQ → 账单MQ消费后会直接调用计提对账
            Map<Long, FeeAccrualSnapshot> snapshotMap = snapshotPage.stream()
                    .collect(Collectors.toMap(FeeAccrualSnapshot::getId, s -> s));

            // 5. 收集账单ID和匹配关系（记录哪些detail匹配到了，哪些未匹配到）
            ReverseMatchResult matchResult = collectBillIdsAndErrorAccruals(allAccrualDetails, snapshotMap);
            
            // 在最外层定义map，记录detailId到billIds的映射关系
            Map<Long, List<Long>> accrualDetailIdToBillIdsMap = matchResult.getAccrualDetailIdToBillIdsMap();
            List<FeeAccrualDetail> errorAccruals = matchResult.getErrorAccruals();
            Set<Long> billIdsToRecon = matchResult.getBillIds();

            // 6. 匹配到的bills和snapshotIds发送MQ
            try {
                log.info("计提触发账单对账MQ | billIds={}, count={}, matchedDetailCount={}, snapshotIds={}, snapshotCount={}",
                        billIdsToRecon, billIdsToRecon.size(),
                        accrualDetailIdToBillIdsMap != null ? accrualDetailIdToBillIdsMap.size() : 0,
                        snapshotIds, snapshotIds.size());
                ReconTaskMessage billMessage = ReconTaskMessage.builder()
                        .billIds(new ArrayList<>(billIdsToRecon))
                        .snapshotIds(snapshotIds) // snapshotIds包含所有快照ID，BillReconExecutor会根据successBillViews自动区分匹配和未匹配
                        .billTriggered(false)
                        .forceRefresh(true) // 计提触发时强制刷新对账
                        .build();
                reconTriggerAppService.triggerBillReconciliation(billMessage);
            } catch (Exception ex) {
                log.error("计提触发账单对账MQ异常 | billIds={}, count={}", billIdsToRecon, billIdsToRecon.size(), ex);
            }

            log.info("计提触发场景处理完成 | snapshotIds={}, billIds={}, billCount={}",
                    message.getSnapshotIds(), billIdsToRecon, billIdsToRecon != null ? billIdsToRecon.size() : 0);
        } catch (Exception ex) {
            log.error("计提处理异常 | snapshotIds={}, count={}", message.getSnapshotIds(),
                    CollUtil.isEmpty(message.getSnapshotIds()) ? 0 : message.getSnapshotIds().size(), ex);
        }
    }

    /**
     * 收集账单ID和异常明细（只负责收集，不处理写入）
     * 根据正确的映射SQL逻辑进行匹配
     * 记录哪些detail匹配到了，哪些未匹配到
     */
    private ReverseMatchResult collectBillIdsAndErrorAccruals(List<FeeAccrualDetail> accrualDetails,
                                                              Map<Long, FeeAccrualSnapshot> snapshotMap) {
        if (CollectionUtils.isEmpty(accrualDetails)) {
            return new ReverseMatchResult(Collections.emptySet(), Collections.emptyList(), Collections.emptyMap());
        }

        // 过滤有效明细并收集批量查询数据
        List<FeeAccrualDetail> validAccruals = new ArrayList<>();
        Set<String> serviceProviders = new HashSet<>();

        for (FeeAccrualDetail accrual : accrualDetails) {
            if (!isValidAccrual(accrual, snapshotMap)) {
                continue;
            }
            if (hasRequiredFields(accrual)) {
                validAccruals.add(accrual);
                serviceProviders.add(accrual.getServiceProvider());
            }
        }

        // 批量查询映射关系
        Map<String, String> serviceProviderToVendorCodeMap = configLoader.batchConvertShortNameToSupplierCode(serviceProviders);
        // 注释：费用映射表已改为使用倍思奇服务商编码，不再需要转换为易仓服务商编码
        // Map<String, String> serviceProviderToSpCodeMap = configLoader.batchConvertShortNameToSpCode(serviceProviders);

        // 匹配账单，记录detailId到billIds的映射关系
        Set<Long> billIdsToRecon = new HashSet<>();
        Map<Long, FeeAccrualDetail> errorAccrualsMap = new HashMap<>();
        Map<Long, List<Long>> accrualDetailIdToBillIdsMap = new HashMap<>();

        for (FeeAccrualDetail accrual : validAccruals) {
            List<Long> billIds = matchBillIdsForAccrual(accrual, serviceProviderToVendorCodeMap);
            if (CollUtil.isNotEmpty(billIds)) {
                // 匹配到了，记录detailId到billIds的映射
                billIdsToRecon.addAll(billIds);
                accrualDetailIdToBillIdsMap.put(accrual.getId(), billIds);
            } else {
                // 未匹配到，记录到errorAccrualsMap
                errorAccrualsMap.put(accrual.getId(), accrual);
            }
        }

        return new ReverseMatchResult(billIdsToRecon, new ArrayList<>(errorAccrualsMap.values()), accrualDetailIdToBillIdsMap);
    }

    /**
     * 验证计提明细是否有效
     */
    private boolean isValidAccrual(FeeAccrualDetail accrual, Map<Long, FeeAccrualSnapshot> snapshotMap) {
        return accrual != null && accrual.getId() != null && snapshotMap.get(accrual.getSnapshotId()) != null;
    }

    /**
     * 检查是否包含必需字段
     */
    private boolean hasRequiredFields(FeeAccrualDetail accrual) {
        return StrUtil.isNotBlank(accrual.getServiceProvider())
                && StrUtil.isNotBlank(accrual.getItemCode())
                && StrUtil.isNotBlank(accrual.getFeeDimension())
                && StrUtil.isNotBlank(accrual.getFeeTypeLevel2());
    }

    /**
     * 为单个计提明细匹配账单ID列表
     */
    private List<Long> matchBillIdsForAccrual(FeeAccrualDetail accrual,
                                              Map<String, String> serviceProviderToVendorCodeMap) {
        String serviceProvider = accrual.getServiceProvider();
        String feeTypeLevel1 = accrual.getFeeTypeLevel1();
        String feeTypeLevel2 = accrual.getFeeTypeLevel2();
        String feeDimension = accrual.getFeeDimension();

        // 直接使用detail里的海外仓sku
        String overseasSku = accrual.getOverseasSku();
        String vendorCode = serviceProviderToVendorCodeMap.get(serviceProvider);
        // 注释：费用映射表已改为使用倍思奇服务商编码，直接使用vendorCode
        // String spCode = serviceProviderToSpCodeMap.get(serviceProvider);
        String spCode = vendorCode; // 使用倍思奇服务商编码（费用映射表使用倍思奇服务商编码）

        if (StrUtil.isBlank(overseasSku) || StrUtil.isBlank(vendorCode)) {
            log.debug("字段转换失败 | accrualId={}, overseasSku={}, vendorCode={}",
                    accrual.getId(), overseasSku, vendorCode);
            return Collections.emptyList();
        }

        // 1. 根据三级分类的层级关系查询分类编码
        // 查询逻辑：
        // - 找到3级分类（category_level = 3，category_name = fee_dimension）
        // - 通过 parent_id 找到2级分类（category_name = fee_type_level2）
        // - 通过 parent_id 找到1级分类（category_name = fee_type_level1）
        // - 只有当三级分类的 category_name 都匹配时，才使用3级分类的 category_code 作为 bsq_fee_code
        if (StrUtil.isBlank(feeTypeLevel1) || StrUtil.isBlank(feeTypeLevel2) || StrUtil.isBlank(feeDimension)) {
            log.debug("分类字段不完整 | accrualId={}, feeTypeLevel1={}, feeTypeLevel2={}, feeDimension={}",
                    accrual.getId(), feeTypeLevel1, feeTypeLevel2, feeDimension);
            return Collections.emptyList();
        }

        String categoryCode = configLoader.queryCategoryCodeByThreeLevel(feeTypeLevel1, feeTypeLevel2, feeDimension);
        if (StrUtil.isBlank(categoryCode)) {
            log.debug("分类编码查询失败 | accrualId={}, feeTypeLevel1={}, feeTypeLevel2={}, feeDimension={}",
                    accrual.getId(), feeTypeLevel1, feeTypeLevel2, feeDimension);
            return Collections.emptyList();
        }

        // 3. 根据分类编码和服务商编码查询费用映射，获取charge_item, fee_type, fee_name
        FeeAccrualFeeMapping feeMapping = configLoader.queryFeeMappingByCategoryCodeAndSpCode(categoryCode, spCode);
        if (feeMapping == null || StrUtil.isBlank(feeMapping.getFeeType())
                || StrUtil.isBlank(feeMapping.getChargeItem()) || StrUtil.isBlank(feeMapping.getFeeName())) {
            log.debug("费用映射查询失败 | accrualId={}, categoryCode={}, spCode={}",
                    accrual.getId(), categoryCode, spCode);
            return Collections.emptyList();
        }

        // 转换字段以匹配账单表中的值（与BillReconExecutor#processBillRecord中的逻辑保持一致）
        // 1. vendor_code: 已从service_provider(short_name)转换为vendor_code(code) ✓
        // 2. fee_type: 使用费用映射表中的fee_type（账单表中直接使用此值）
        String chargeItem = feeMapping.getChargeItem();
        // 3. fee_item
        String feeType = feeMapping.getFeeType();
        // 4. fee_name
        String feeName = feeMapping.getFeeName();

        // 检查所有参数是否为空（所有参数必填），如果为空则直接返回空列表
        if (StrUtil.isBlank(vendorCode) || StrUtil.isBlank(overseasSku) || StrUtil.isBlank(chargeItem)
                || StrUtil.isBlank(feeType) || StrUtil.isBlank(feeName)) {
            log.debug("匹配账单参数不完整，直接返回空列表 | accrualId={}, vendorCode={}, overseasSku={}, chargeItem={}, feeType={}, feeName={}",
                    accrual.getId(), vendorCode, overseasSku, chargeItem, feeType, feeName);
            return Collections.emptyList();
        }

        // 匹配账单（返回多条）
        // 使用转换后的字段：vendor_code(code), fee_type, fee_item(可能转换为itemCode), fee_name
        log.debug("反查账单匹配条件 | accrualId={}, vendorCode={}, overseasSku={}, chargeItem={}, feeType={}, feeName={}",
                accrual.getId(), vendorCode, overseasSku, chargeItem, feeType, feeName);
        List<Long> billIds = reconMatcher.matchBillIdsByAccrualDetail(
                vendorCode, overseasSku, chargeItem, feeType, feeName);

        return billIds;
    }


    /**
     * 加载计提明细
     */
    private Map<Long, List<FeeAccrualDetail>> loadAccrualDetails(List<Long> snapshotIds) {
        if (CollUtil.isEmpty(snapshotIds)) {
            return Collections.emptyMap();
        }

        // 一次性查询所有计提明细
        List<FeeAccrualDetail> details = feeAccrualDetailMapper.selectList(
                new LambdaQueryWrapper<FeeAccrualDetail>().in(FeeAccrualDetail::getSnapshotId, snapshotIds));

        // 按快照ID分组
        Map<Long, List<FeeAccrualDetail>> snapshotToDetails = details.stream()
                .collect(Collectors.groupingBy(FeeAccrualDetail::getSnapshotId));

        log.info("2. 加载计提明细完成 | snapshotIds={}, detailCount={}",
                snapshotIds.size(), details.size());

        return snapshotToDetails;
    }


    /**
     * 根据账单对账结果处理对应的计提
     * 从账单对账完成后调用，处理匹配到的计提明细
     * 如果是计提触发场景，还会处理未匹配到的计提明细
     *
     * @param successBillViews         成功对账的账单视图列表
     * @param thresholdConfigMap       差异阈值配置映射
     * @param message                  对账消息
     * @param snapshotIds              快照ID列表（可选，计提触发场景时传入，用于处理未匹配的计提明细）
     */
    public void processAccrualsFromBillRecon(List<ReconBillView> successBillViews,
                                             Map<String, Map<String, ReconDiffThresholdMetricDTO>> thresholdConfigMap,
                                             ReconTaskMessage message,
                                             List<Long> snapshotIds,
                                             Map<Long, BillRecordContext> billIdToContextMap) {
        try {
            // 1. 从 successBillViews 中提取已匹配的计提明细ID和快照ID，以及billNoResult和accrualFieldMap
            Set<Long> matchedAccrualDetailIds = new HashSet<>();
            Set<Long> matchedSnapshotIds = new HashSet<>();
            Set<Long> matchedBillIds = new HashSet<>();
            // 一个计提明细可能匹配多个账单，需要收集所有匹配的账单ID
            Map<Long, Set<Long>> accrualDetailToBillIdsMap = new HashMap<>();

            if (CollUtil.isNotEmpty(successBillViews)) {
                for (ReconBillView billView : successBillViews) {
                    if (billView.getFeeAccrualDetailId() != null) {
                        matchedAccrualDetailIds.add(billView.getFeeAccrualDetailId());
                        // 收集一个计提明细可能匹配的多个账单ID
                        accrualDetailToBillIdsMap.computeIfAbsent(billView.getFeeAccrualDetailId(), k -> new HashSet<>())
                                .add(billView.getStorageBillWideId());
                    }
                    if (billView.getSnapshotId() != null) {
                        matchedSnapshotIds.add(billView.getSnapshotId());
                    }
                    if (billView.getStorageBillWideId() != null) {
                        matchedBillIds.add(billView.getStorageBillWideId());
                    }
                }
            }

            // 2. 确定需要处理的快照ID列表
            Set<Long> allSnapshotIds = new HashSet<>();
            if (CollUtil.isNotEmpty(snapshotIds)) {
                // 计提触发场景：处理所有快照
                allSnapshotIds.addAll(snapshotIds);
            }
            if (CollUtil.isNotEmpty(matchedSnapshotIds)) {
                // 账单触发场景 和 计提触发场景
                allSnapshotIds.addAll(matchedSnapshotIds);
            }

            // 3. 批量查询快照
            Map<Long, FeeAccrualSnapshot> snapshotMap = null;

            if (CollUtil.isNotEmpty(allSnapshotIds)) {
                List<FeeAccrualSnapshot> snapshots = feeAccrualSnapshotMapper.selectList(
                        new LambdaQueryWrapper<FeeAccrualSnapshot>().in(FeeAccrualSnapshot::getId, allSnapshotIds));
                if (CollUtil.isNotEmpty(snapshots)) {
                    snapshotMap = snapshots.stream()
                            .collect(Collectors.toMap(FeeAccrualSnapshot::getId, s -> s));
                }
            }
            snapshotMap = Optional.ofNullable(snapshotMap).orElse(new HashMap<>());

            // 4. 批量查询所有计提明细
            Map<Long, FeeAccrualDetail> accrualDetailMap = new HashMap<>();
            Map<Long, FeeAccrualSnapshot> detailsSnapshotMap = new HashMap<>();

            if (CollUtil.isNotEmpty(allSnapshotIds)) {
                List<FeeAccrualDetail> accrualDetails = feeAccrualDetailMapper.selectList(
                        new LambdaQueryWrapper<FeeAccrualDetail>()
                                .in(FeeAccrualDetail::getSnapshotId, allSnapshotIds)
                );
                if (CollUtil.isNotEmpty(accrualDetails)) {
                    for (FeeAccrualDetail accrualDetail : accrualDetails) {
                        accrualDetailMap.put(accrualDetail.getId(), accrualDetail);
                        Long snapshotId = accrualDetail.getSnapshotId();
                        FeeAccrualSnapshot feeAccrualSnapshot = snapshotMap.get(snapshotId);
                        detailsSnapshotMap.put(snapshotId, feeAccrualSnapshot);

                    }
                }
            }
            // 5. 批量查询账单
            Map<Long, StorageBillWide> billMap = new HashMap<>();
            if (CollUtil.isNotEmpty(matchedBillIds)) {
                List<StorageBillWide> bills = storageBillWideMapper.selectList(
                        new LambdaQueryWrapper<StorageBillWide>().in(StorageBillWide::getId, matchedBillIds));
                if (CollUtil.isNotEmpty(bills)) {
                    for (StorageBillWide bill : bills) {
                        billMap.put(bill.getId(), bill);
                    }
                }
            }
            billMap = Optional.ofNullable(billMap).orElse(new HashMap<>());

            // 6. 从successBillViews中构建计提明细ID+账单ID到ReconBillView的映射（使用复合key：detailID_billID）
            Map<String, ReconBillView> accrualDetailIdAndBillIdToBillViewMap = new HashMap<>();
            if (CollUtil.isNotEmpty(successBillViews)) {
                for (ReconBillView billView : successBillViews) {
                    if (billView.getFeeAccrualDetailId() != null && billView.getStorageBillWideId() != null) {
                        String key = billView.getFeeAccrualDetailId() + "_" + billView.getStorageBillWideId();
                        accrualDetailIdAndBillIdToBillViewMap.put(key, billView);
                    }
                }
            }

            // 6.1. 构建serviceProvider（short_name）到vendorCode的映射，用于获取阈值配置
            Set<String> serviceProviders = new HashSet<>();
            for (FeeAccrualDetail accrual : accrualDetailMap.values()) {
                if (accrual != null && StrUtil.isNotBlank(accrual.getServiceProvider())) {
                    serviceProviders.add(accrual.getServiceProvider());
                }
            }
            Map<String, String> serviceProviderToVendorCodeMap = configLoader.batchConvertShortNameToSupplierCode(serviceProviders);

            // 7. 按计提明细分组处理所有计提明细
            Set<Long> allProcessedAccrualDetailIds = new HashSet<>();
            // 按快照ID分组，用于后续更新快照对账标记
            Map<Long, Set<Long>> snapshotToProcessedDetailIdsMap = new HashMap<>();

            // 按照计提明细id，for循环查找
            for (Map.Entry<Long, FeeAccrualDetail> entry : accrualDetailMap.entrySet()) {
                Long accrualDetailId = entry.getKey();
                FeeAccrualDetail accrual = entry.getValue();

                if (accrual == null || accrual.getId() == null) {
                    continue;
                }

                try {
                    // 查找对应的快照
                    Long snapshotId = accrual.getSnapshotId();
                    FeeAccrualSnapshot snapshot = snapshotMap.get(snapshotId);
                    if (snapshot == null) {
                        log.warn("快照不存在 | snapshotId={}, accrualDetailId={}", snapshotId, accrualDetailId);
                        continue;
                    }

                    // 获取该计提明细匹配的账单列表
                    Set<Long> billIdSet = accrualDetailToBillIdsMap.get(accrualDetailId);

                    // 构建账单列表，如果billIdSet为空，则添加一个空的Bill对象
                    List<StorageBillWide> billList = new ArrayList<>();
                    if (CollUtil.isNotEmpty(billIdSet)) {
                        for (Long billId : billIdSet) {
                            StorageBillWide bill = billMap.get(billId);
                            if (bill != null) {
                                billList.add(bill);
                            }
                        }
                    }
                    // 如果billIdSet为空，添加一个空的Bill对象
                    if (CollUtil.isEmpty(billList)) {
                        billList.add(new StorageBillWide());
                    }

                    // 统一遍历所有Bill对象列表，调用processSingleAccrualDetail
                    for (StorageBillWide bill : billList) {
                        Long billId = bill.getId();
                        
                        // 通过复合key（detailID_billID）获取对应的ReconBillView
                        ReconBillView billView = null;
                        if (billId != null) {
                            String key = accrualDetailId + "_" + billId;
                            billView = accrualDetailIdAndBillIdToBillViewMap.get(key);
                        }

                        // 直接通过billIdToContextMap获取账单记录上下文，key是billId，没有则直接为空
                        BillRecordContext billRecordContext = null;
                        if (billId != null && CollUtil.isNotEmpty(billIdToContextMap)) {
                            billRecordContext = billIdToContextMap.get(billId);
                        }

                        // 调用AccrualReconResultProcessor处理单个计提明细和单个账单（独立事务）
                        accrualReconResultProcessor.processSingleAccrualDetail(
                                accrual, bill, snapshot, billView,
                                billRecordContext, thresholdConfigMap, serviceProviderToVendorCodeMap, message);
                    }

                    allProcessedAccrualDetailIds.add(accrualDetailId);
                    // 记录快照对应的已处理明细ID
                    snapshotToProcessedDetailIdsMap.computeIfAbsent(snapshotId, k -> new HashSet<>()).add(accrualDetailId);

                } catch (Exception ex) {
                    log.error("处理单个计提明细异常 | accrualDetailId={}", accrualDetailId, ex);
                    // 继续处理下一个计提明细，不抛出异常
                }
            }

            // 检查并更新快照对账标记（如果所有明细都已对账完成）
            for (Long snapshotId : snapshotToProcessedDetailIdsMap.keySet()) {
                try {
                    if (feeAccrualDetailService.isAllDetailsReconciled(snapshotId)) {
                        feeAccrualSnapshotService.updateReconciledFlag(snapshotId, 1);
                        log.info("快照对账标记已更新 | snapshotId={}", snapshotId);
                    }
                } catch (Exception ex) {
                    log.error("更新快照对账标记异常 | snapshotId={}", snapshotId, ex);
                }
            }

            log.info("账单对账结果处理计提完成 | allSnapshotIds={}, count={}, allProcessedAccrualDetailIds={}, count={}",
                    allSnapshotIds, allSnapshotIds.size(), allProcessedAccrualDetailIds, allProcessedAccrualDetailIds.size());

            // 8. 在所有计提明细写入后，触发重复收的逻辑打标（针对所有计提对账明细记录）
            if (CollUtil.isNotEmpty(allProcessedAccrualDetailIds)) {
                try {
                    List<Long> accrualDetailIdList = new ArrayList<>(allProcessedAccrualDetailIds);
                    duplicateChargeProcessor.processForAccruals(accrualDetailIdList);
                    log.info("重复收打标完成 | accrualDetailIds={}, count={}", accrualDetailIdList, accrualDetailIdList.size());
                } catch (Exception ex) {
                    log.error("重复收打标异常 | accrualDetailIds={}", allProcessedAccrualDetailIds, ex);
                    // 异常不影响其他操作，只记录日志
                }
            }
        } catch (Exception ex) {
            log.error("processAccrualsFromBillRecon 处理异常", ex);
            // 不抛出异常，确保不影响主流程
        }
    }


}

