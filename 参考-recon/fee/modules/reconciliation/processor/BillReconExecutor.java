package org.bsq.tms.fee.modules.reconciliation.processor;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.bsq.tms.fee.common.enums.ReconBillNoType;
import org.bsq.tms.fee.common.enums.YesNoEnum;
import org.bsq.tms.fee.modules.accrual.core.lock.LockManager;
import org.bsq.tms.fee.modules.accrual.domain.dto.VendorMappingDTO;
import org.bsq.tms.fee.modules.accrual.domain.entity.FeeAccrualDetail;
import org.bsq.tms.fee.modules.accrual.domain.entity.FeeAccrualSnapshot;
import org.bsq.tms.fee.modules.accrual.domain.vo.FeeMappingListVO;
import org.bsq.tms.fee.modules.accrual.mapper.FeeAccrualSnapshotMapper;
import org.bsq.tms.fee.modules.accrual.service.FeeAccrualDetailService;
import org.bsq.tms.fee.modules.accrual.service.FeeAccrualSnapshotService;
import org.bsq.tms.fee.modules.base.domain.entity.BaseBestqiSupplier;
import org.bsq.tms.fee.modules.base.service.IBaseBestqiSupplierService;
import org.bsq.tms.fee.modules.reconciliation.domain.dto.ReconBillNoRuleDTO;
import org.bsq.tms.fee.modules.reconciliation.domain.dto.ReconDiffThresholdMetricDTO;
import org.bsq.tms.fee.modules.reconciliation.domain.dto.ReconTaskMessage;
import org.bsq.tms.fee.modules.reconciliation.domain.entity.ReconAccrualView;
import org.bsq.tms.fee.modules.reconciliation.domain.entity.ReconBillView;
import org.bsq.tms.fee.modules.reconciliation.domain.enums.DiffType;
import org.bsq.tms.fee.modules.reconciliation.domain.vo.BillRecordContext;
import org.bsq.tms.fee.modules.reconciliation.domain.vo.BillRecordProcessResult;
import org.bsq.tms.fee.modules.reconciliation.domain.vo.DiffResult;
import org.bsq.tms.fee.modules.reconciliation.domain.vo.StrategyResult;
import org.bsq.tms.fee.modules.reconciliation.mapper.ReconAccrualViewMapper;
import org.bsq.tms.fee.modules.reconciliation.mapper.ReconBillViewMapper;
import org.bsq.tms.fee.modules.storage.domain.entity.StorageBillWide;
import org.bsq.tms.fee.modules.storage.mapper.StorageBillWideMapper;
import org.bsq.tms.fee.modules.storage.service.StorageBillWideService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 账单对账执行器
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class BillReconExecutor {

    private static final int LOCK_TIMEOUT = 300; // 分布式锁超时时间（秒）

    private final ReconDataReader reconDataReader;
    private final ReconConfigLoader configLoader;
    private final ReconContextBuilder contextBuilder;
    private final BillNoResolver billNoResolver;
    private final ReconMatcher reconMatcher;
    private final ReconFeeMappingQueryService feeMappingQueryService;
    private final DiffCalculator diffCalculator;
    private final BillReconResultProcessor billReconResultProcessor;
    private final DuplicateChargeProcessor duplicateChargeProcessor;
    private final AccrualReconResultProcessor accrualReconResultProcessor;
    private final FeeAccrualSnapshotMapper feeAccrualSnapshotMapper;
    private final LockManager lockManager;
    private final IBaseBestqiSupplierService baseBestqiSupplierService;
    private final FeeAccrualDetailService feeAccrualDetailService;
    private final FeeAccrualSnapshotService feeAccrualSnapshotService;
    private final StorageBillWideMapper storageBillWideMapper;
    private final ReconAccrualViewMapper reconAccrualViewMapper;
    private final ReconBillViewMapper reconBillViewMapper;
    private final StorageBillWideService storageBillWideService;
    private final BillViewBuilder billViewBuilder;
    private final AccrualReconExecutor accrualReconExecutor;
    private final ReconMatchStrategy reconMatchStrategy;

    /**
     * 是否启用账单对账MQ消费开关
     */
    @Value("${reconciliation.bill.mq.enabled:true}")
    private Boolean billReconMqEnabled;

    // 执行账单对账
    public void execute(ReconTaskMessage message) {
        // 检查开关配置
        if (Boolean.FALSE.equals(billReconMqEnabled)) {
            log.info("账单对账跳过 | reason=MQ消费开关已关闭, billReconMqEnabled={}", billReconMqEnabled);
            return;
        }

        List<Long> billIds = message.getBillIds();
        List<Long> snapshotIds = message.getSnapshotIds();
        
        // 如果billIds和snapshotIds都为空，直接返回
        if (CollUtil.isEmpty(billIds) && CollUtil.isEmpty(snapshotIds)) {
            log.info("账单对账跳过 | billIds和snapshotIds都为空");
            return;
        }
        
        log.info("账单对账开始 | billIds={}, billCount={}, snapshotIds={}, snapshotCount={}", 
                billIds, billIds != null ? billIds.size() : 0, 
                snapshotIds, snapshotIds != null ? snapshotIds.size() : 0);

        try {
            // 1. 读取账单数据
            List<StorageBillWide> bills = Collections.emptyList();
            if (CollUtil.isNotEmpty(billIds)) {
                log.debug("账单对账读取数据 | billIds={}, count={}", billIds, billIds.size());
                bills = reconDataReader.fetchBillsByScope(message);
                if (CollUtil.isEmpty(bills)) {
                    log.info("账单对账无数据 | billIds={}, count={}", billIds, billIds.size());
                } else {
                    log.debug("账单对账读取完成 | billCount={}", bills.size());
                }
            }

            int processedCount = 0;
            int skippedCount = 0;

            // 2. 批量加载配置
            Map<String, List<ReconBillNoRuleDTO>> billNoRulesMap = Collections.emptyMap();
            Map<String, Map<String, ReconDiffThresholdMetricDTO>> thresholdConfigMap = Collections.emptyMap();
            Map<String, String> skuItemMapping = Collections.emptyMap();
            
            if (CollUtil.isNotEmpty(bills)) {
                log.debug("账单对账加载配置 | billCount={}", bills.size());
                billNoRulesMap = configLoader.loadBillNoRulesInBatch(bills); // 对账单号规则映射
                thresholdConfigMap = configLoader.loadDiffThresholdConfigsInBatch(bills); // 差异阈值配置映射
                skuItemMapping = configLoader.batchLoadSkuItemMapping(bills); // SKU到Item的映射：warehouseName|overseasSku -> item
                log.debug("账单对账配置加载完成 | thresholdConfigMap={}, skuItemMappingCount={}", JSON.toJSONString(thresholdConfigMap), skuItemMapping.size());
            }

            // 3. 逐条处理账单，收集所有成功对账的BillView以及对应的上下文和处理结果
            List<ReconBillView> allSuccessBillViews = new ArrayList<>();  // 收集所有成功对账的账单明细
            Map<Long, BillRecordContext> billIdToContextMap = new HashMap<>();  // 账单ID到上下文的映射
            Map<Long, BillRecordProcessResult> billIdToProcessResultMap = new HashMap<>();  // 账单ID到处理结果的映射
            
            if (CollUtil.isNotEmpty(bills)) {
                for (StorageBillWide bill : bills) {
                    String configKey = configLoader.buildConfigKey(bill.getVendorCode(), bill.getSheetName()); // 配置键：vendorCode + sheetName
                    List<ReconBillNoRuleDTO> rules = billNoRulesMap.getOrDefault(configKey, Collections.emptyList());
                    List<ReconBillView> successBillViews = new ArrayList<>();  // 当前账单的已处理明细
                    List<DiffResult> errorDiffResults = new ArrayList<>();
                    
                    // 3.0 在顶部构建基础上下文，后续逐步填充
                    BillRecordContext billRecordContext = contextBuilder.buildBillRecordContext(
                            bill, null, null, skuItemMapping, null, null, null);
                    
                    // 3.1 处理账单
                    BillRecordProcessResult processResult = processBillRecord(message, bill, rules, thresholdConfigMap, successBillViews, errorDiffResults, billRecordContext);
                    if (processResult.isSuccess()) {
                        processedCount++;
                        // 收集成功对账的BillView以及对应的上下文和处理结果
                        if (CollUtil.isNotEmpty(successBillViews)) {
                            allSuccessBillViews.addAll(successBillViews);
                            // 保存账单ID对应的上下文和处理结果，以便后续处理计提时复用
                            billIdToContextMap.put(bill.getId(), billRecordContext);
                            billIdToProcessResultMap.put(bill.getId(), processResult);
                        }
                    } else {
                        skippedCount++;
                        // 3.2 账单处理失败时，如果是需要业务检查的失败，则写入异常记录并标记为已对账
                        if (processResult.isNeedFailureRecord()) {
                            billReconResultProcessor.processBillReconFailure(message, bill, processResult, billRecordContext);
                        }
                    }
                }
            }

            if (CollUtil.isNotEmpty(bills)) {
                log.info("账单对账完成 | billCount={}, processed={}, skipped={}", bills.size(), processedCount, skippedCount);
            }

            // 4. 统一处理所有计提明细（包括匹配到的和未匹配到的）
            if (CollUtil.isNotEmpty(snapshotIds) || CollUtil.isNotEmpty(allSuccessBillViews)) {
                log.info("统一处理所有计提明细 | snapshotIds={}, successBillViewsCount={}", 
                        snapshotIds != null ? snapshotIds.size() : 0,
                        allSuccessBillViews != null ? allSuccessBillViews.size() : 0);
                
                accrualReconExecutor.processAccrualsFromBillRecon(allSuccessBillViews, thresholdConfigMap, message, snapshotIds, billIdToContextMap);
            }

        } catch (Exception ex) {
            log.error("账单对账异常 | billIds={}, billCount={}, snapshotIds={}, snapshotCount={}", 
                    billIds, billIds != null ? billIds.size() : 0,
                    snapshotIds, snapshotIds != null ? snapshotIds.size() : 0, ex);
            throw ex;
        }
    }

    // 处理账单记录
    private BillRecordProcessResult processBillRecord(ReconTaskMessage message,
                                                      StorageBillWide bill,
                                                      List<ReconBillNoRuleDTO> rules,
                                                      Map<String, Map<String, ReconDiffThresholdMetricDTO>> thresholdConfigMap,
                                                      List<ReconBillView> successBillViews,
                                                      List<DiffResult> errorDiffResults,
                                                      BillRecordContext initialContext) {
        String lockToken = null;
        String lockKey = null;
        BillRecordContext billRecordContext = initialContext;
        try {
            // 1. 获取分布式锁
            Boolean forceRefresh = Optional.ofNullable(message.getForceRefresh()).orElse(false);
            lockKey = String.format("recon:key:bill:%s", bill.getId()); // 锁键：recon:key:bill:{billId}
            log.debug("账单对账获取锁 | billId={}, lockKey={}, forceRefresh={}", bill.getId(), lockKey, forceRefresh);
            lockToken = lockManager.tryLock(lockKey, LOCK_TIMEOUT);
            if (lockToken == null) {
                log.info("账单对账锁获取失败 | billId={}, lockKey={}", bill.getId(), lockKey);
                // 锁获取失败是正常情况，不需要记录失败
                return new BillRecordProcessResult(false, null, null, bill, false);
            }
            log.debug("账单对账锁获取成功 | billId={}", bill.getId());

            // 1.1. 获取锁后重新查询最新数据（防止数据在获取锁期间被修改）
            StorageBillWide latestBill = storageBillWideMapper.selectById(bill.getId());
            if (latestBill == null) {
                log.warn("账单对账数据不存在（锁后检查） | billId={}", bill.getId());
                // 数据不存在是正常情况，不需要记录失败
                return new BillRecordProcessResult(false, null, null, bill, false);
            }

            // 非强制刷新时，检查账单是否已被对账
            if (!forceRefresh && latestBill.getReconciledFlag() != null && latestBill.getReconciledFlag() == 1) {
                log.info("账单对账已对账跳过（锁后检查） | billId={}, reconciledFlag={}", bill.getId(), latestBill.getReconciledFlag());
                // 已对账跳过是正常情况，不需要记录失败
                return new BillRecordProcessResult(false, null, null, bill, false);
            }

            // 更新bill对象为最新状态
            bill = latestBill;

            // 2. 判断匹配策略
            log.info("账单对账判断匹配策略 | billId={}", bill.getId());
            StrategyResult strategyResult = reconMatchStrategy.determineStrategy(bill);
            log.info("账单对账匹配策略确定 | billId={}, strategy={}, needReconBillNo={}, needOverseasSku={}", 
                    bill.getId(), strategyResult.getStrategyType().getDescription(), 
                    strategyResult.isNeedReconBillNo(), strategyResult.isNeedOverseasSku());

            // 3. 解析对账单号（仓租匹配可能不需要对账单号）
            BillNoResolver.BillNoResult billNoResult = null;
            List<BillNoResolver.BillNoResult> billNoResults = null;
            if (strategyResult.isNeedReconBillNo()) {
                log.info("账单对账解析对账单号 | billId={}, rulesCount={}", bill.getId(), rules.size());
                billNoResults = billNoResolver.resolve(bill, rules); // 对账单号解析结果（支持多个，已按优先级排序）
                if (billNoResults == null || billNoResults.isEmpty()) {
                    String errorReason = "规则缺失";
                    log.warn("账单对账单号解析失败 | billId={}, reason={}", bill.getId(), errorReason);
                    recordBillReconError(errorDiffResults, errorReason);
                    return new BillRecordProcessResult(false, null, null, bill, true, errorReason);
                }
                // 检查是否有有效的对账单号（排除"对账单号匹配缺失"的情况）
                boolean hasValidBillNo = billNoResults.stream()
                        .anyMatch(result -> result != null 
                                && StrUtil.isNotBlank(result.getReconBillNo())
                                && result.getReconBillNoType() != null
                                && result.getReconBillNoType().isValidFieldType());
                if (!hasValidBillNo) {
                    String errorReason = billNoResults.isEmpty() ? "规则缺失" : "对账单号匹配缺失";
                    log.warn("账单对账单号解析失败 | billId={}, reason={}", bill.getId(), errorReason);
                    recordBillReconError(errorDiffResults, errorReason);
                    return new BillRecordProcessResult(false, billNoResults.isEmpty() ? null : billNoResults.get(0), null, bill, true, errorReason);
                }
                log.info("账单对账单号解析成功 | billId={}, resultCount={}", bill.getId(), billNoResults.size());
            } else {
                // 仓租匹配：不需要对账单号，创建一个空的BillNoResult但保留mappingFields（如果需要）
                log.info("账单对账仓租匹配：不需要对账单号 | billId={}", bill.getId());
                billNoResult = new BillNoResolver.BillNoResult(null, ReconBillNoType.WAREHOUSE_RENT_NO_NEED, null);
                billNoResults = Collections.singletonList(billNoResult);
            }

            // 4. 获取海外仓SKU（仓租场景必需）
            String overseasSku = bill.getOverseasSku();
            if (strategyResult.isNeedOverseasSku() && StrUtil.isBlank(overseasSku)) {
                String errorReason = "海外仓SKU为空";
                log.warn("账单对账海外仓SKU为空 | billId={}, overseasSku={}",
                        bill.getId(), bill.getOverseasSku());
                recordBillReconError(errorDiffResults, errorReason);
                // 海外仓SKU为空需要业务检查，需要记录失败
                // 此时没有费用映射信息，使用已有的基础上下文
                return new BillRecordProcessResult(false, billNoResult, null, bill, true, errorReason);
            }

            // 5. 转换服务商编码

            // 使用倍思奇服务商编码（费用映射表使用倍思奇服务商编码）
            String bsqSpCode = bill.getVendorCode();
            log.info("账单对账使用服务商编码 | billId={}, bsqSpCode={}", bill.getId(), bsqSpCode);

            // 6. 查询费用映射信息
            log.info("账单对账查询费用映射 | billId={}, bsqSpCode={}, feeItem={}, feeType={}, feeName={}, billingUnit={}",
                    bill.getId(), bsqSpCode, bill.getFeeItem(), bill.getFeeType(), bill.getFeeName(), bill.getBillingUnit());
            FeeMappingListVO feeMapping = feeMappingQueryService.getFeeMappingByBillFee(
                    bsqSpCode, bill.getFeeItem(), bill.getFeeType(), bill.getFeeName(), bill.getBillingUnit()); // 费用映射信息（包含费用类型层级和维度）
            if (feeMapping == null) {
                String errorReason = "费用映射查询失败";
                log.warn("账单对账费用映射查询失败 | billId={}, vendorCode={}, feeItem={}, feeType={}, feeName={}, billingUnit={}",
                        bill.getId(), bill.getVendorCode(), bill.getFeeItem(), bill.getFeeType(), bill.getFeeName(), bill.getBillingUnit());
                recordBillReconError(errorDiffResults, errorReason);
                // 费用映射查询失败需要业务检查，需要记录失败
                // 此时没有费用映射信息，使用已有的基础上下文
                return new BillRecordProcessResult(false, billNoResult, null, bill, true, errorReason);
            }
            log.info("账单对账费用映射查询成功 | billId={}, feeTypeLevel1={}, feeTypeLevel2={}, feeDimension={}",
                    bill.getId(), feeMapping.getBsqFeeLevel1Name(), feeMapping.getBsqFeeLevel2Name(), feeMapping.getBsqFeeMinDimensionName());

            // 提取费用映射信息并填充到上下文
            billRecordContext.feeTypeLevel1 = feeMapping.getBsqFeeLevel1Name(); // 费用类型一级（对应计提明细的fee_type_level1）
            billRecordContext.feeTypeLevel2 = feeMapping.getBsqFeeLevel2Name(); // 费用类型二级（对应计提明细的fee_type_level2）
            billRecordContext.feeDimension = feeMapping.getBsqFeeMinDimensionName(); // 费用维度（对应计提明细的fee_dimension）
            
            // 填充倍思奇费项编码
            billRecordContext.bsqFeeLevel1Code = feeMapping.getBsqFeeLevel1Code(); // 倍思奇1级费项编码
            billRecordContext.bsqFeeLevel2Code = feeMapping.getBsqFeeLevel2Code(); // 倍思奇2级费项编码
            billRecordContext.bsqFeeLevel3Code = feeMapping.getBsqFeeCode(); // 倍思奇3级费项编码（bsqFeeCode）
            
            String bsqFeeLevel1Code = billRecordContext.bsqFeeLevel1Code;
            String bsqFeeLevel2Code = billRecordContext.bsqFeeLevel2Code;
            String bsqFeeLevel3Code = billRecordContext.bsqFeeLevel3Code;

            // 7. 查询服务商信息
            log.debug("账单对账查询服务商 | billId={}, vendorCode={}", bill.getId(), bill.getVendorCode());
            
            String serviceProvider = null;
            // 只有当vendorCode不为空时，才进行supplierWrapper查询
            if (StrUtil.isNotBlank(bill.getVendorCode())) {
                LambdaQueryWrapper<BaseBestqiSupplier> supplierWrapper = new LambdaQueryWrapper<>();
                supplierWrapper.eq(BaseBestqiSupplier::getCode, bill.getVendorCode())
                        .eq(BaseBestqiSupplier::getIsInactive, "F")
                        .eq(BaseBestqiSupplier::getIsDeleted, YesNoEnum.NO.getCode())
                        .select(BaseBestqiSupplier::getShortName)
                        .last("LIMIT 1");
                BaseBestqiSupplier supplier = baseBestqiSupplierService.getOne(supplierWrapper);
                if (supplier == null) {
                    String errorReason = "根据vendorCode查询服务商失败，未找到记录";
                    log.warn("账单对账服务商查询失败 | billId={}, vendorCode={}, reason=未找到记录", bill.getId(), bill.getVendorCode());
                    recordBillReconError(errorDiffResults, errorReason);
                    // 服务商查询失败需要业务检查，需要记录失败
                    // 此时已经有费用映射信息，使用已更新的上下文
                    return new BillRecordProcessResult(false, billNoResult, null, bill, true, errorReason);
                }
                // 查找到记录，但serviceProvider为空也是有问题的
                if (StrUtil.isBlank(supplier.getShortName())) {
                    String errorReason = "根据vendorCode查询到服务商记录，但shortName为空";
                    log.warn("账单对账服务商查询失败 | billId={}, vendorCode={}, reason=shortName为空", bill.getId(), bill.getVendorCode());
                    recordBillReconError(errorDiffResults, errorReason);
                    // 服务商查询失败需要业务检查，需要记录失败
                    // 此时已经有费用映射信息，使用已更新的上下文
                    return new BillRecordProcessResult(false, billNoResult, null, bill, true, errorReason);
                }
                serviceProvider = supplier.getShortName(); // 服务商简称（对应计提明细的service_provider字段）
                log.info("账单对账服务商查询成功 | billId={}, vendorCode={}, serviceProvider={}", bill.getId(), bill.getVendorCode(), serviceProvider);
            } else {
                String errorReason = "vendorCode为空，服务商不存在";
                log.warn("账单对账服务商不存在 | billId={}, vendorCode为空", bill.getId());
                recordBillReconError(errorDiffResults, errorReason);
                // 服务商不存在是异常情况，需要记录失败
                // 此时已经有费用映射信息，使用已更新的上下文
                return new BillRecordProcessResult(false, billNoResult, null, bill, true, errorReason);
            }

            // 8. 匹配计提（根据策略调整，按优先级顺序尝试多个对账单号规则结果）
            List<FeeAccrualDetail> matchedAccruals = Collections.emptyList();
            String matchedField = null;
            billNoResult = null;
            
            if (strategyResult.isNeedReconBillNo() && CollectionUtils.isNotEmpty(billNoResults)) {
                // 按优先级顺序尝试每个对账单号规则结果，匹配到就停止
                for (BillNoResolver.BillNoResult result : billNoResults) {
                    if (result == null || StrUtil.isBlank(result.getReconBillNo())) {
                        continue; // 跳过无效结果
                    }
                    
                    String reconBillNo = result.getReconBillNo();
                    List<String> mappingFields = result.getMappingFields();
                    log.info("账单对账尝试匹配计提 | billId={}, strategy={}, reconBillNo={}, reconBillNoType={}, mappingFields={}, overseasSku={}, serviceProvider={}, bsqFeeLevel1Code={}, bsqFeeLevel2Code={}, bsqFeeLevel3Code={}",
                            bill.getId(), strategyResult.getStrategyType().getDescription(), reconBillNo, 
                            result.getReconBillNoType() != null ? result.getReconBillNoType().getCode() : null, 
                            mappingFields, overseasSku, serviceProvider, bsqFeeLevel1Code, bsqFeeLevel2Code, bsqFeeLevel3Code);
                    
                    Map<String, Object> matchResult = reconMatcher.matchAccrualsByFeeMapping(
                            reconBillNo, mappingFields, overseasSku, // mappingFields: 对账单号映射字段
                            serviceProvider, bsqFeeLevel1Code, bsqFeeLevel2Code, bsqFeeLevel3Code,
                            strategyResult.isNeedReconBillNo(), strategyResult.isNeedOverseasSku());
                    @SuppressWarnings("unchecked")
                    List<FeeAccrualDetail> found = (List<FeeAccrualDetail>) matchResult.get("accruals");
                    String foundField = (String) matchResult.get("matchedField");
                    
                    if (CollUtil.isNotEmpty(found)) {
                        // 匹配到了，使用这个结果
                        matchedAccruals = found;
                        matchedField = foundField;
                        billNoResult = result;
                        log.info("账单对账匹配成功 | billId={}, reconBillNo={}, reconBillNoType={}, matchedField={}, matchedCount={}", 
                                bill.getId(), reconBillNo, 
                                result.getReconBillNoType() != null ? result.getReconBillNoType().getCode() : null, 
                                matchedField, matchedAccruals.size());
                        break; // 匹配到就停止，不再尝试后续规则
                    }
                }
            } else {
                // 仓租匹配：不需要对账单号，直接匹配
                log.info("账单对账匹配计提（仓租匹配） | billId={}, strategy={}, overseasSku={}, serviceProvider={}, bsqFeeLevel1Code={}, bsqFeeLevel2Code={}, bsqFeeLevel3Code={}",
                        bill.getId(), strategyResult.getStrategyType().getDescription(), overseasSku, serviceProvider, bsqFeeLevel1Code, bsqFeeLevel2Code, bsqFeeLevel3Code);
                Map<String, Object> matchResult = reconMatcher.matchAccrualsByFeeMapping(
                        null, null, overseasSku, // 仓租匹配不需要对账单号和mappingFields
                        serviceProvider, bsqFeeLevel1Code, bsqFeeLevel2Code, bsqFeeLevel3Code,
                        strategyResult.isNeedReconBillNo(), strategyResult.isNeedOverseasSku());
                @SuppressWarnings("unchecked")
                List<FeeAccrualDetail> found = (List<FeeAccrualDetail>) matchResult.get("accruals");
                matchedField = (String) matchResult.get("matchedField");
                matchedAccruals = found;
                billNoResult = billNoResults != null && !billNoResults.isEmpty() ? billNoResults.get(0) : null;
            }
            
            log.debug("账单对账匹配完成 | billId={}, matchedCount={}, matchedField={}", bill.getId(), matchedAccruals.size(), matchedField);

            // 7.1. 构建 accrualField Map（accrualDetailId -> accrualField）
            Map<Long, String> accrualFieldMap = buildAccrualFieldMap(matchedAccruals, matchedField);

            // 9. 获取差异阈值配置
            String configKey = bill.getVendorCode(); // 配置键：vendorCode（差异阈值配置只需要vendorCode）
            Map<String, ReconDiffThresholdMetricDTO> thresholdConfig = thresholdConfigMap.getOrDefault(configKey, Collections.emptyMap()); // 差异阈值配置

            // 9.1. 批量查询所有需要的 snapshots
            List<Long> snapshotIds = matchedAccruals.stream()
                    .map(FeeAccrualDetail::getSnapshotId)
                    .filter(Objects::nonNull)
                    .distinct()
                    .collect(Collectors.toList());
            Map<Long, FeeAccrualSnapshot> snapshotMap = new HashMap<>();
            if (CollUtil.isNotEmpty(snapshotIds)) {
                LambdaQueryWrapper<FeeAccrualSnapshot> snapshotWrapper = new LambdaQueryWrapper<>();
                snapshotWrapper.in(FeeAccrualSnapshot::getId, snapshotIds);
                List<FeeAccrualSnapshot> snapshots = feeAccrualSnapshotMapper.selectList(snapshotWrapper);
                if (CollUtil.isNotEmpty(snapshots)) {
                    snapshotMap = snapshots.stream()
                            .collect(Collectors.toMap(FeeAccrualSnapshot::getId, s -> s));
                }
            }

            // 10. 处理账单对账结果（上下文已在步骤5中更新）
            log.info("账单对账处理结果 | billId={}, matchedCount={}", bill.getId(), matchedAccruals.size());

            billReconResultProcessor.processBillReconResult(
                    message, bill, matchedAccruals, billNoResult, billRecordContext, thresholdConfig, accrualFieldMap, snapshotMap, successBillViews);
            log.info("账单对账结果处理完成 | billId={}", bill.getId());

            return new BillRecordProcessResult(true, billNoResult, accrualFieldMap, bill, false);

        } catch (Exception ex) {
            String errorReason = "处理异常：" + (ex.getMessage() != null ? ex.getMessage() : ex.getClass().getSimpleName());
            log.error("账单对账处理异常 | billId={}", bill.getId(), ex);
            // 异常需要业务检查，需要记录失败
            // 异常场景可能已经查询了部分数据，使用已有的上下文（如果为null则在顶部已构建）
            return new BillRecordProcessResult(false, null, null, bill, true, errorReason);
        } finally {
            if (lockToken != null && lockKey != null) {
                log.debug("账单对账释放锁 | billId={}, lockKey={}", bill.getId(), lockKey);
                lockManager.releaseLock(lockKey, lockToken);
            }
        }
    }

    /**
     * 记录账单对账错误
     * @param errorDiffResults 错误差异结果列表
     * @param errorReason 错误原因
     */
    private void recordBillReconError(List<DiffResult> errorDiffResults, String errorReason) {
        if (errorDiffResults == null) {
            return;
        }
        DiffResult errorResult = new DiffResult(DiffType.ERROR);
        errorDiffResults.add(errorResult);
        log.debug("记录账单对账错误 | errorReason={}", errorReason);
    }


    /**
     * 构建 accrualField Map（accrualDetailId -> accrualField）
     */
    private Map<Long, String> buildAccrualFieldMap(List<FeeAccrualDetail> matchedAccruals, String matchedField) {
        Map<Long, String> accrualFieldMap = new HashMap<>();
        if (CollUtil.isEmpty(matchedAccruals) || StrUtil.isBlank(matchedField)) {
            return accrualFieldMap;
        }

        // 所有匹配的计提明细都使用相同的匹配字段
        for (FeeAccrualDetail accrual : matchedAccruals) {
            if (accrual.getId() != null) {
                accrualFieldMap.put(accrual.getId(), matchedField);
            }
        }

        return accrualFieldMap;
    }



}

