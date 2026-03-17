package org.bsq.tms.fee.modules.accrual.core.engine;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.bsq.tms.fee.modules.accrual.core.allocator.FeeAllocationEngine;
import org.bsq.tms.fee.modules.accrual.core.calculate.EcangLogisticsWrapper;
import org.bsq.tms.fee.modules.accrual.core.calculate.TobPriceCardWrapper;
import org.bsq.tms.fee.modules.accrual.core.calculate.WarehousePriceCardWrapper;
import org.bsq.tms.fee.modules.accrual.core.classifier.ShippingMethodClassifier;
import org.bsq.tms.fee.modules.accrual.core.matcher.EcangOrderPriceMatcherService;
import org.bsq.tms.fee.modules.accrual.core.router.BusinessTypeRouter;
import org.bsq.tms.fee.modules.accrual.core.validator.EcangApiValidator;
import org.bsq.tms.fee.modules.accrual.core.validator.OutboundFeeValidator;
import org.bsq.tms.fee.modules.accrual.core.validator.QualityTagService;
import org.bsq.tms.fee.modules.accrual.core.validator.TobLogisticsFeeValidator;
import org.bsq.tms.fee.modules.accrual.domain.dto.*;
import org.bsq.tms.fee.modules.accrual.enums.BusinessTypeEnum;
import org.bsq.tms.fee.modules.accrual.core.lookup.PriceCardLookupService;
import org.bsq.tms.fee.modules.accrual.core.validator.*;
import org.bsq.tms.fee.modules.accrual.enums.SelfDeliveryEnum;
import org.bsq.tms.fee.modules.accrual.enums.TransportModeEnum;
import org.bsq.tms.fee.modules.base.domain.entity.BaseCountry;
import org.bsq.tms.fee.modules.base.domain.entity.BaseWarehouse;
import org.bsq.tms.fee.modules.base.domain.entity.BaseWarehouseFcCode;
import org.bsq.tms.fee.modules.base.domain.entity.OrderPriceAnalysis;
import org.bsq.tms.fee.modules.base.mapper.BaseCountryMapper;
import org.bsq.tms.fee.modules.base.mapper.BaseWarehouseMapper;
import org.bsq.tms.fee.modules.base.service.IBaseWarehouseFcCodeService;
import org.bsq.tms.fee.modules.ecang.domain.dto.LogisticsTrialResponseDTO;
import org.bsq.tms.fee.modules.ecang.service.IEcChannelWarehouseBindService;
import org.bsq.tms.fee.modules.pricecard.domain.vo.PriceCalculateWithItemsResponse;
import org.bsq.tms.fee.modules.pricecard.domain.vo.TobPriceCalculateResponse;
import org.bsq.tms.fee.modules.warehouseOrder.mapper.WarehouseOrderMapper;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 出库业务处理引擎
 * 整合9种出库业务类型的费用计算逻辑
 * 
 * <p>支持的出库业务类型：
 * <ul>
 *   <li>OUT_O2O - 海外仓转海外仓</li>
 *   <li>OUT_O2P - 海外仓转平台仓</li>
 *   <li>OUT_VCPO - VC-PO履约</li>
 *   <li>OUT_WMT1P - 沃尔玛1P</li>
 *   <li>OUT_SALES_2B - 2B贸易出库单</li>
 *   <li>OUT_VCDF - VC-DF履约</li>
 *   <li>OUT_SALES - 一件代发</li>
 *   <li>OUT_REISSUE - 客服补发</li>
 *   <li>OUT_SCRAP - 仓内报废</li>
 * </ul>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OutboundProcessingEngine {

    private final ShippingMethodClassifier shippingMethodClassifier;
    
    // 价卡查询服务
    private final PriceCardLookupService priceCardLookupService;
    
    // 参数校验器
    private final OutboundFeeValidator outboundFeeValidator;
    private final TobLogisticsFeeValidator tobLogisticsFeeValidator;
    private final EcangApiValidator ecangApiValidator;
    private final BaseWarehouseMapper baseWarehouseMapper;

    private final BaseCountryMapper baseCountryMapper;

    // 价卡计算服务
    private final WarehousePriceCardWrapper warehousePriceCardWrapper;
    private final TobPriceCardWrapper tobPriceCardWrapper;
    private final EcangLogisticsWrapper ecangLogisticsWrapper;
    private final EcangOrderPriceMatcherService ecangOrderPriceMatcherService;
    
    // 费用分摊引擎
    private final FeeAllocationEngine feeAllocationEngine;
    
    // 费项映射服务
    private final org.bsq.tms.fee.modules.accrual.service.IFeeMappingService feeMappingService;
    
    // 仓库订单Mapper（用于根据ISA号查询订单明细）
    private final WarehouseOrderMapper warehouseOrderMapper;
    
    // 仓库FC Code服务（用于查询仓库关联的FC Code）
    private final IBaseWarehouseFcCodeService baseWarehouseFcCodeService;
    
    // 易仓渠道仓库绑定服务（用于查询仓库对应的易仓渠道）
    private final IEcChannelWarehouseBindService ecChannelWarehouseBindService;


    /**
     * 处理出库业务（旧接口 - 保留向后兼容）
     * 根据业务类型路由到不同的处理分支
     *
     * @param records      同一单据的所有明细记录
     * @param priceCardId  仓库价卡ID
     * @return 处理结果列表
     */
    public List<StandardizedRecord> processWithPriceCardId(List<StandardizedRecord> records, Long priceCardId, BusinessTypeEnum businessType) {
        if (records == null || records.isEmpty()) {
            log.warn("出库明细记录为空");
            return new ArrayList<>();
        }

        log.info("开始处理出库业务: businessType={}, recordCount={}", businessType, records.size());

        // 根据业务类型路由到不同的处理分支
        switch (businessType) {
            case OUT_O2O:
                return processO2O(records, priceCardId, businessType.getCode());
            case OUT_O2P:
                return processO2P(records, priceCardId, businessType.getCode());
            case OUT_SALES_2B:
            case OUT_VCPO:
                return processVCPO(records, priceCardId, businessType.getCode());
            case OUT_VC_DF:
            case OUT_SALES_1D:
            case OUT_REISSUE:
            case OUT_SALES_2B_EC:
                return processEcangFulfillment(records, businessType, priceCardId);
            case OUT_WMT1P:
                return processWMT1P(records, priceCardId, businessType.getCode());
            case OUT_SCRAP:
                return processScrap(records, priceCardId);
            default:
                log.error("未实现的出库业务类型: {}", businessType);
                records.forEach(r -> r.getQualityIssues().add("未实现的业务类型"));
                return records;
        }
    }

    /**
     * 处理海外仓转海外仓（OUT_O2O）
     * 流程：判断运输方式 → 判断是否自提 → 计算库内费 + 尾程费 → 分摊
     */
    private List<StandardizedRecord> processO2O(List<StandardizedRecord> records, Long priceCardId, String businessType) {
        log.debug("处理海外仓转海外仓业务: recordCount={}", records.size());

        StandardizedRecord firstRecord = records.get(0);
        
        // 1. 判断运输方式（卡派/搬仓 or 快递）
        ShippingMethodClassifier.ShippingMethodDetail shippingDetail = 
                shippingMethodClassifier.classifyDetail(firstRecord.getTransportMode());
        
        boolean isTruck = Objects.equals(TransportModeEnum.TRUNK.getCode(), firstRecord.getTransportMode());
        boolean isPickup = SelfDeliveryEnum.isPickup(firstRecord.getSelfDelivery());

        log.debug("运输方式判断: type={}, isPickup={}", firstRecord.getTransportMode(), isPickup);

        // 2. 计算库内费（出库费）
        List<StandardizedRecord> processedRecords = calculateOutboundWarehouseFee(
                records, priceCardId, isPickup);
        // 3. 计算尾程费
        if (isTruck) {
            // 卡派/搬仓：使用TOB价卡
            processedRecords = calculateTobLogisticsFee(processedRecords, businessType);
        } else {
            // 快递：使用易仓尾程接口
            if (!isPickup) {
                // 非自提：计算尾程费
                processedRecords = calculateEcangLogisticsFee(processedRecords, businessType);
            }
        }
        return processedRecords;
    }

    /**
     * 处理海外仓转平台仓（OUT_O2P）
     * 流程：判断运输方式 → 判断是否自提 → 计算库内费 + 尾程费 → 分摊
     */
    private List<StandardizedRecord> processO2P(List<StandardizedRecord> records, Long priceCardId, String businessType) {
        log.debug("处理海外仓转平台仓业务: recordCount={}", records.size());
        
        // OUT_O2P和OUT_O2O流程相同
        return processO2O(records, priceCardId, businessType);
    }

    /**
     * 处理易仓履约业务（VCPO/VC-DF/一件代发/客服补发/2B贸易出库）
     * 新逻辑：批量查询订单费用明细 → 根据费用明细拆分记录 → 批量映射费项分类
     */
    private List<StandardizedRecord> processEcangFulfillment(
            List<StandardizedRecord> records, BusinessTypeEnum businessType, Long priceCardId) {
        
        log.info("处理易仓履约业务: businessType={}, recordCount={}", businessType, records.size());

        try {
            // 1. 批量查询订单费用明细（三表关联）
            Map<String, List<OrderFeeDetailMatchDTO>> feeDetailsMap = 
                    ecangOrderPriceMatcherService.batchQueryOrderFeeDetails(records);

            log.info("批量查询订单费用明细完成: feeDetailsMapSize={}", feeDetailsMap.size());
            CarrierInfoDTO supplerInfoByWarehouseCode = warehouseOrderMapper.getSupplerInfoByWarehouseCode(records.get(0).getWarehouseCode());


            // 2. 拆分记录：根据费用明细拆分为多条StandardizedRecord
            List<StandardizedRecord> expandedRecords = new ArrayList<>();
            int matchedCount = 0;
            int unmatchedCount = 0;
            int totalQuantity = records.stream().mapToInt(StandardizedRecord::getQuantity).sum();
            Double totalVolume = records.stream().mapToDouble(e -> e.getVolumeCbm().multiply(new BigDecimal(e.getQuantity())).doubleValue()).sum();
            for (StandardizedRecord record : records) {
                String mapKey = ecangOrderPriceMatcherService.buildMapKey(record);
                List<OrderFeeDetailMatchDTO> feeDetails = feeDetailsMap.get(mapKey);

                if (!CollectionUtils.isEmpty(feeDetails)) {
                    // 有费用明细，拆分记录
                    List<StandardizedRecord> splitRecords = splitRecordByFeeDetails(record, feeDetails, totalQuantity, totalVolume);
                    expandedRecords.addAll(splitRecords);
                    matchedCount++;

                    log.debug("记录匹配到费用明细: sourceDetailId={}, feeDetailCount={}, splitRecordCount={}", 
                            record.getSourceDetailId(), feeDetails.size(), splitRecords.size());
                } else {
                    // 未匹配到费用明细
                    record.getQualityIssues().add("未匹配到易仓订单费用明细");
                    record.getExtFields().put("ecangMatched", false);
                    expandedRecords.add(record);
                    unmatchedCount++;

                    log.warn("未匹配到易仓订单费用明细: sourceDetailId={}, businessCode={}, itemCode={}", 
                            record.getSourceDetailId(), record.getBusinessCode(), record.getItemCode());
                }
            }

            log.info("记录拆分完成: 原记录数={}, 拆分后记录数={}, 匹配成功={}, 匹配失败={}",
                    records.size(), expandedRecords.size(), matchedCount, unmatchedCount);

            // 3. 批量查询费项分类
            List<String> allFeeItems = expandedRecords.stream()
                    .map(r -> (String) r.getExtFields().get("expenseTypeDictText"))
                    .filter(Objects::nonNull)
                    .distinct()
                    .collect(Collectors.toList());

            log.debug("收集费用项: feeItemCount={}", allFeeItems.size());

            Map<String, org.bsq.tms.fee.modules.accrual.domain.dto.FeeCategoryLevelDTO> categoryMap = new HashMap<>();
            if (!CollectionUtils.isEmpty(allFeeItems)) {
                categoryMap = feeMappingService.batchQueryFeeCategoryLevels("出库费", allFeeItems);
                log.info("批量查询费项分类完成: categoryMapSize={}/{}", categoryMap.size(), allFeeItems.size());
            }

            // 4. 设置费项分类到每条记录
            int categoryMappedCount = 0;
            int categoryUnmappedCount = 0;

            for (StandardizedRecord record : expandedRecords) {
                String expenseTypeDictText = (String) record.getExtFields().get("expenseTypeDictText");
                
                if (expenseTypeDictText != null && categoryMap.containsKey(expenseTypeDictText)) {
                    org.bsq.tms.fee.modules.accrual.domain.dto.FeeCategoryLevelDTO levelDTO = 
                            categoryMap.get(expenseTypeDictText);
                    
                    if (levelDTO != null) {
                        record.setFeeTypeLevel1(levelDTO.getLevel1());
                        record.setFeeTypeLevel2(levelDTO.getLevel2());
                        record.setFeeTypeLevel3(levelDTO.getLevel3());
                        record.getExtFields().put("feeCategoryLevel", levelDTO);
                        categoryMappedCount++;

                        log.debug("费项分类映射成功: sourceDetailId={}, expenseTypeDictText={}, level1={}, level2={}, level3={}",
                                record.getSourceDetailId(), expenseTypeDictText,
                                levelDTO.getLevel1(), levelDTO.getLevel2(), levelDTO.getLevel3());
                    }
                } else if (expenseTypeDictText != null) {
//                    record.getQualityIssues().add("未找到费项分类映射: " + expenseTypeDictText);
                    categoryUnmappedCount++;
                    log.warn("未找到费项分类映射: expenseTypeDictText={}", expenseTypeDictText);
                }
            }

            log.info("费项分类映射完成: 映射成功={}, 映射失败={}", categoryMappedCount, categoryUnmappedCount);

            log.info("易仓履约业务处理完成: businessType={}, 原记录数={}, 最终记录数={}", 
                    businessType, records.size(), expandedRecords.size());
            expandedRecords.forEach(e -> {
                Optional.ofNullable(supplerInfoByWarehouseCode).ifPresent(s -> {
                    e.setServiceProvider(s.getSupplierName());
                    e.setPayCompany(s.getPayCompanyName());
                });
            });
            return expandedRecords;

        } catch (Exception e) {
            log.error("处理易仓履约业务失败: businessType={}", businessType, e);
            records.forEach(r -> r.getQualityIssues().add("处理易仓履约业务失败: " + e.getMessage()));
            return records;
        }
    }

    /**
     * 根据费用明细拆分StandardizedRecord
     * 一个订单的多个费用明细拆分为多条记录
     *
     * @param originalRecord 原始记录
     * @param feeDetails     费用明细列表
     * @return 拆分后的记录列表
     */
    private List<StandardizedRecord> splitRecordByFeeDetails(
            StandardizedRecord originalRecord,
            List<OrderFeeDetailMatchDTO> feeDetails,
            int totalQuantity,
            Double totalVolume) {

        if (CollectionUtils.isEmpty(feeDetails)) {
            log.debug("费用明细为空，不进行拆分: sourceDetailId={}", originalRecord.getSourceDetailId());
            return List.of(originalRecord);
        }

        List<StandardizedRecord> splitRecords = new ArrayList<>();

        for (OrderFeeDetailMatchDTO feeDetail : feeDetails) {
            // 复制原始记录
            StandardizedRecord newRecord = new StandardizedRecord();
            BeanUtils.copyProperties(originalRecord, newRecord);

            // 重新初始化集合字段
            newRecord.setQualityIssues(new ArrayList<>(originalRecord.getQualityIssues()));
            newRecord.setExtFields(new java.util.HashMap<>(originalRecord.getExtFields()));
            BigDecimal multiply = null;
            if (feeDetail.getFeeType() == 1) {
                multiply = feeDetail.getExpenseAmount().multiply(new BigDecimal(originalRecord.getQuantity()).divide(new BigDecimal(totalQuantity), 10, RoundingMode.HALF_UP));
            } else {
                multiply = feeDetail.getExpenseAmount().multiply(new BigDecimal(originalRecord.getVolumeCbm().multiply(new BigDecimal(originalRecord.getQuantity())).doubleValue()).divide(new BigDecimal(totalVolume), 10 , RoundingMode.HALF_UP));
            }
            // 存储费用明细信息到扩展字段
            newRecord.getExtFields().put("feeDetailId", feeDetail.getFeeDetailId());
            newRecord.getExtFields().put("feeType", feeDetail.getFeeType());
            newRecord.getExtFields().put("expenseTypeDictText", feeDetail.getExpenseTypeDictText());
            newRecord.getExtFields().put("expenseType", feeDetail.getExpenseType());
            newRecord.getExtFields().put("expenseAmount", multiply);
            newRecord.getExtFields().put("allocatedEcangFulfillmentFee", multiply);
            newRecord.getExtFields().put("unitPrice", feeDetail.getUnitPrice());
            newRecord.getExtFields().put("currencyCode", feeDetail.getCurrencyCode());
            newRecord.getExtFields().put("currencyRate", feeDetail.getCurrencyRate());
            newRecord.getExtFields().put("rmbAmount", feeDetail.getRmbAmount());
            newRecord.getExtFields().put("ecangMatched", true);

            // 设置费用维度
            newRecord.setFeeDimension(feeDetail.getExpenseTypeDictText());

            splitRecords.add(newRecord);

            log.debug("拆分记录成功: sourceDetailId={}, feeDetailId={}, expenseTypeDictText={}",
                    originalRecord.getSourceDetailId(), feeDetail.getFeeDetailId(), feeDetail.getExpenseTypeDictText());
        }

        log.info("记录拆分完成: sourceDetailId={}, 原记录数=1, 拆分后记录数={}",
                originalRecord.getSourceDetailId(), splitRecords.size());

        return splitRecords;
    }

    /**
     * 处理沃尔玛1P（OUT_WMT1P）
     * 流程：判断运输方式 → 判断是否自提 → 计算库内费 + 尾程费 → 分摊
     */
    private List<StandardizedRecord> processWMT1P(List<StandardizedRecord> records, Long priceCardId, String businessType) {
        log.debug("处理沃尔玛1P业务: recordCount={}", records.size());
        
        // WMT1P和OUT_O2P流程相同
        return processO2P(records, priceCardId, businessType);
    }

    /**
     * 处理沃尔玛1P（OUT_WMT1P）
     * 流程：判断运输方式 → 判断是否自提 → 计算库内费 + 尾程费 → 分摊
     */
    private List<StandardizedRecord> processVCPO(List<StandardizedRecord> records, Long priceCardId, String businessType) {
        log.debug("处理VCPO业务: recordCount={}", records.size());

        // WMT1P和OUT_O2P流程相同
        return processO2P(records, priceCardId, businessType);
    }

    /**
     * 处理仓内报废（OUT_SCRAP）
     * 流程：调用仓库价卡 → 订单属性=销毁
     */
    private List<StandardizedRecord> processScrap(List<StandardizedRecord> records, Long priceCardId) {
        log.debug("处理仓内报废业务: recordCount={}", records.size());
        // 计算出库费（仓库价卡）
        return calculateOutboundWarehouseFee(records, priceCardId, false);
    }

    /**
     * 计算出库费（仓库价卡）
     * 改造后的逻辑：使用calculateWithItems方法，按item明细计算费用并分摊
     * 
     * <p>分摊规则：
     * <ul>
     *   <li>item费用明细：按照item匹配到对应的明细上
     *     <ul>
     *       <li>同一个item只有一条明细：不用分摊，直接赋值</li>
     *       <li>同一个item有多条明细：按数量分摊</li>
     *     </ul>
     *   </li>
     *   <li>总体费用项：按照数量比例分摊到所有记录</li>
     * </ul>
     * 
     * @param records      明细记录
     * @param priceCardId  价卡ID（可能为null）
     * @param withPickupFee 是否包含自提费
     * @return 处理后的记录（按费用项展开后的记录列表）
     */
    private List<StandardizedRecord> calculateOutboundWarehouseFee(
            List<StandardizedRecord> records, Long priceCardId, boolean withPickupFee) {
        
        log.debug("计算出库费（仓库价卡）: recordCount={}, priceCardId={}, withPickupFee={}", 
                records.size(), priceCardId, withPickupFee);

        // 如果价卡为空，记录错误并返回
        if (priceCardId == null) {
            String issue = "计算出库费失败：未找到仓库价卡";
            records.forEach(r -> r.getQualityIssues().add(issue));
            log.warn("出库费计算失败：价卡缺失，recordCount={}", records.size());
            return records;
        }
        CarrierInfoDTO supplerInfoByWarehouseCode = warehouseOrderMapper.getSupplerInfoByWarehouseCode(records.get(0).getWarehouseCode());
        // 整单数量
        MergeField generate = MergeQuantityGenerate.generate(records);
        records.forEach(r -> {
            r.setTotalProductLabel(generate.getProductLabelCount());
            r.setTotalOuterLabel(generate.getOuterLabelCount());
            r.setTotalPalletLabel(generate.getPalletLabelCount());
            r.setAllPalletCount(generate.getAllPalletCount());
            r.setSkuCount(generate.getTotalSkuCount());
            r.setAllLabelCount(generate.getAllLabelCount());
            Optional.ofNullable(supplerInfoByWarehouseCode).ifPresent(s -> {
                r.setServiceProvider(s.getSupplierName());
                r.setPayCompany(s.getPayCompanyName());
            });
        });
        // sku种类数
        StandardizedRecord firstRecord = records.get(0);
        firstRecord.setSkuCount(generate.getTotalSkuCount());
        List<String> issues = outboundFeeValidator.validate(firstRecord);
        if (!issues.isEmpty()) {
            firstRecord.getQualityIssues().addAll(issues);
            log.warn("出库费参数校验失败: sourceDetailId={}, issues={}",
                    firstRecord.getSourceDetailId(), issues);
            return records;
        }
        
        // 调用仓库价卡计算
        if (Objects.equals(BusinessTypeEnum.OUT_SCRAP.getCode(), firstRecord.getBusinessType())) {
            if (generate.getTotalQuantity() > 0) {
                records.forEach(r -> r.getQualityIssues().add("报废数量大于0，不计算出库费"));
                return records;
            } else {
                records.forEach(r -> r.setQuantity(r.getQuantity() * -1));
            }
        }
        
        // 调用仓库价卡多商品项计算出库费
        PriceCalculateWithItemsResponse response = warehousePriceCardWrapper.calculateWithItems(
                records, priceCardId, "出库费", generate);

        BigDecimal totalAmount = warehousePriceCardWrapper.getTotalAmountWithItems(response);
        
        // 存储原始响应信息到第一条记录
        firstRecord.getExtFields().put("outboundFeeResponse", response);
        firstRecord.getExtFields().put("outboundFeeAmount", totalAmount);

        // 使用新的分摊方法：按item匹配并分摊费用
        List<StandardizedRecord> expandedRecords = expandAndAllocateByFeeCategory(records, response);

        log.info("出库费计算完成: 原记录数={}, 展开后记录数={}, 总费用={}", 
                records.size(), expandedRecords.size(), totalAmount);

        return expandedRecords;
    }

    /**
     * 按费项分类和费用项名称展开记录并分摊费用
     * 
     * <p>处理逻辑：
     * <ul>
     *   <li>itemFeeResults - 按item匹配records，不分摊，直接取原有费用。每个费项明细生成一条record记录</li>
     *   <li>totalFeeCategoryResults - 按数量比例分摊到所有records，每个费项明细都需要分摊生成对应的record记录</li>
     * </ul>
     * 
     * @param records 原始明细记录
     * @param response 多商品项价卡计算响应
     * @return 展开后的记录列表
     */
    private List<StandardizedRecord> expandAndAllocateByFeeCategory(
            List<StandardizedRecord> records, PriceCalculateWithItemsResponse response) {
        
        List<StandardizedRecord> expandedRecords = new ArrayList<>();
        
        // 检查响应是否有效
        if (response == null) {
            log.warn("价卡响应为空，返回原始记录");
            return records;
        }

        // 收集所有费用项，用于批量查询费项分类映射
        Set<String> allFeeItems = collectAllFeeItems(response);
        log.debug("收集到的费用项列表: {}", allFeeItems);

        // 批量查询费项分类映射
        Map<String, FeeCategoryLevelDTO> categoryLevelMap = new HashMap<>();
        if (!CollectionUtils.isEmpty(allFeeItems)) {
            categoryLevelMap = feeMappingService.batchQueryFeeCategoryLevels("出库费", new ArrayList<>(allFeeItems));
            log.info("批量查询费项分类完成: 查询到 {}/{} 个映射", categoryLevelMap.size(), allFeeItems.size());
        }

        // 按item标识构建records的Map，用于快速匹配
        Map<String, StandardizedRecord> recordsByItem = new HashMap<>();
        for (StandardizedRecord record : records) {
            String itemId = warehousePriceCardWrapper.getItemIdentifier(record);
            recordsByItem.put(itemId, record);
        }

        // 1. 处理itemFeeResults - 按item匹配，不分摊，直接取原有费用
        if (response.getItemFeeResults() != null && !response.getItemFeeResults().isEmpty()) {
            List<StandardizedRecord> itemFeeRecords = processItemFeeResults(
                    response.getItemFeeResults(), recordsByItem, categoryLevelMap);
            expandedRecords.addAll(itemFeeRecords);
            log.info("处理itemFeeResults完成: 生成记录数={}", itemFeeRecords.size());
        }

        // 2. 处理totalFeeCategoryResults - 按数量分摊到所有records
        if (response.getTotalFeeCategoryResults() != null && !response.getTotalFeeCategoryResults().isEmpty()) {
            List<StandardizedRecord> totalFeeRecords = processTotalFeeCategoryResults(
                    response.getTotalFeeCategoryResults(), records, categoryLevelMap);
            expandedRecords.addAll(totalFeeRecords);
            log.info("处理totalFeeCategoryResults完成: 生成记录数={}", totalFeeRecords.size());
        }

        // 如果没有展开任何记录，返回原始记录
        if (expandedRecords.isEmpty()) {
            log.warn("费用项展开后无记录，返回原始记录");
            return records;
        }

        return expandedRecords;
    }

    /**
     * 收集所有费用项名称（用于批量查询费项分类映射）
     */
    private Set<String> collectAllFeeItems(PriceCalculateWithItemsResponse response) {
        Set<String> allFeeItems = new HashSet<>();
        
        // 从itemFeeResults收集
        if (response.getItemFeeResults() != null) {
            for (PriceCalculateWithItemsResponse.ItemFeeResult itemFeeResult : response.getItemFeeResults()) {
                if (itemFeeResult.getFeeCategoryResults() != null) {
                    for (org.bsq.tms.fee.modules.pricecard.domain.vo.FeeCategoryResult catResult : itemFeeResult.getFeeCategoryResults()) {
                        if (catResult.getFeeItems() != null) {
                            for (org.bsq.tms.fee.modules.pricecard.domain.vo.FeeItemResult feeItem : catResult.getFeeItems()) {
                                if (feeItem.getFeeItem() != null) {
                                    allFeeItems.add(feeItem.getFeeItem());
                                }
                            }
                        }
                    }
                }
            }
        }
        
        // 从totalFeeCategoryResults收集
        if (response.getTotalFeeCategoryResults() != null) {
            for (org.bsq.tms.fee.modules.pricecard.domain.vo.FeeCategoryResult catResult : response.getTotalFeeCategoryResults()) {
                if (catResult.getFeeItems() != null) {
                    for (org.bsq.tms.fee.modules.pricecard.domain.vo.FeeItemResult feeItem : catResult.getFeeItems()) {
                        if (feeItem.getFeeItem() != null) {
                            allFeeItems.add(feeItem.getFeeItem());
                        }
                    }
                }
            }
        }
        
        return allFeeItems;
    }

    /**
     * 处理itemFeeResults - 按item匹配records，不分摊，直接取原有费用
     * 每存在一个费项明细就生成一条record记录
     */
    private List<StandardizedRecord> processItemFeeResults(
            List<PriceCalculateWithItemsResponse.ItemFeeResult> itemFeeResults,
            Map<String, StandardizedRecord> recordsByItem,
            Map<String, FeeCategoryLevelDTO> categoryLevelMap) {
        
        List<StandardizedRecord> expandedRecords = new ArrayList<>();
        
        for (PriceCalculateWithItemsResponse.ItemFeeResult itemFeeResult : itemFeeResults) {
            String itemId = itemFeeResult.getItem();
            StandardizedRecord matchedRecord = recordsByItem.get(itemId);
            
            if (matchedRecord == null) {
                log.warn("未找到匹配的record: itemId={}", itemId);
                continue;
            }
            
            // 遍历该item的所有费项分类结果
            if (itemFeeResult.getFeeCategoryResults() == null) {
                continue;
            }
            
            for (org.bsq.tms.fee.modules.pricecard.domain.vo.FeeCategoryResult catResult : itemFeeResult.getFeeCategoryResults()) {
                if (catResult.getFeeItems() == null || catResult.getFeeItems().isEmpty()) {
                    continue;
                }
                
                // 每个费项明细生成一条record记录（不分摊，直接取原有费用）
                for (org.bsq.tms.fee.modules.pricecard.domain.vo.FeeItemResult feeItem : catResult.getFeeItems()) {
                    BigDecimal feeAmount = feeItem.getAmountLocal();
                    if (feeAmount == null || feeAmount.compareTo(BigDecimal.ZERO) <= 0) {
                        log.debug("费用项 {} 金额为0或null，跳过", feeItem.getFeeItem());
                        continue;
                    }
                    
                    // 复制原始记录
                    StandardizedRecord newRecord = copyStandardizedRecord(matchedRecord);
                    
                    // 设置费项分类和费用项
                    newRecord.setFeeDimension(feeItem.getFeeItem());
                    newRecord.getExtFields().put("feeCategory", catResult.getFeeCategory());
                    newRecord.getExtFields().put("feeItem", feeItem.getFeeItem());
                    newRecord.getExtFields().put("fromItemFee", true);
                    newRecord.getExtFields().put("itemId", itemId);
                    
                    // 设置三级分类
                    FeeCategoryLevelDTO levelDTO = categoryLevelMap.get(feeItem.getFeeItem());
                    if (levelDTO != null) {
                        newRecord.setFeeTypeLevel1(levelDTO.getLevel1());
                        newRecord.setFeeTypeLevel2(levelDTO.getLevel2());
                        newRecord.setFeeTypeLevel3(feeItem.getFeeItem());
                        newRecord.getExtFields().put("feeCategoryLevel", levelDTO);
                        newRecord.getExtFields().put("bsqFeeCode", levelDTO.getBsqFeeCode());
                    } else {
                        log.warn("未找到费项分类映射: feeCategory={}, feeItem={}", 
                                catResult.getFeeCategory(), feeItem.getFeeItem());
                    }
                    
                    // 存储费用（不分摊，直接取原有费用）
                    newRecord.getExtFields().put("allocatedOutboundFee", feeAmount);
                    newRecord.getExtFields().put("unitPrice", feeItem.getUnitPrice());
                    newRecord.getExtFields().put("feeItemAllocatedAmount", feeAmount);
                    
                    expandedRecords.add(newRecord);
                    
                    log.debug("创建item费用项记录: sourceDetailId={}, itemId={}, feeItem={}, amount={}", 
                            matchedRecord.getSourceDetailId(), itemId, feeItem.getFeeItem(), feeAmount);
                }
            }
        }
        
        return expandedRecords;
    }

    /**
     * 处理totalFeeCategoryResults - 按数量比例分摊到所有records
     * 每个总的费项明细都需要分摊到每条record上，生成对应的费项record记录
     */
    private List<StandardizedRecord> processTotalFeeCategoryResults(
            List<org.bsq.tms.fee.modules.pricecard.domain.vo.FeeCategoryResult> totalFeeCategoryResults,
            List<StandardizedRecord> records,
            Map<String, FeeCategoryLevelDTO> categoryLevelMap) {
        
        List<StandardizedRecord> expandedRecords = new ArrayList<>();
        
        // 计算总数量（用于分摊）
        int totalQuantity = records.stream()
                .mapToInt(r -> r.getQuantity() != null ? r.getQuantity() : 0)
                .sum();
        
        if (totalQuantity == 0) {
            log.warn("总数量为0，无法分摊总体费用项");
            return expandedRecords;
        }
        
        BigDecimal totalQtyDecimal = BigDecimal.valueOf(totalQuantity);
        
        // 遍历每个费项分类
        for (org.bsq.tms.fee.modules.pricecard.domain.vo.FeeCategoryResult catResult : totalFeeCategoryResults) {
            if (catResult.getFeeItems() == null || catResult.getFeeItems().isEmpty()) {
                continue;
            }
            
            // 遍历每个费用项
            for (org.bsq.tms.fee.modules.pricecard.domain.vo.FeeItemResult feeItem : catResult.getFeeItems()) {
                BigDecimal feeItemAmount = feeItem.getAmountLocal();
                if (feeItemAmount == null || feeItemAmount.compareTo(BigDecimal.ZERO) <= 0) {
                    log.debug("费用项 {} 金额为0或null，跳过", feeItem.getFeeItem());
                    continue;
                }
                
                // 分摊到每条record上
                BigDecimal allocatedTotal = BigDecimal.ZERO;
                
                for (int i = 0; i < records.size(); i++) {
                    StandardizedRecord originalRecord = records.get(i);
                    int qty = originalRecord.getQuantity() != null ? originalRecord.getQuantity() : 0;
                    
                    // 复制原始记录
                    StandardizedRecord newRecord = copyStandardizedRecord(originalRecord);
                    
                    // 设置费项分类和费用项
                    newRecord.setFeeDimension(feeItem.getFeeItem());
                    newRecord.getExtFields().put("feeCategory", catResult.getFeeCategory());
                    newRecord.getExtFields().put("feeItem", feeItem.getFeeItem());
                    newRecord.getExtFields().put("fromItemFee", false);
                    
                    // 设置三级分类
                    FeeCategoryLevelDTO levelDTO = categoryLevelMap.get(feeItem.getFeeItem());
                    if (levelDTO != null) {
                        newRecord.setFeeTypeLevel1(levelDTO.getLevel1());
                        newRecord.setFeeTypeLevel2(levelDTO.getLevel2());
                        newRecord.setFeeTypeLevel3(feeItem.getFeeItem());
                        newRecord.getExtFields().put("feeCategoryLevel", levelDTO);
                        newRecord.getExtFields().put("bsqFeeCode", levelDTO.getBsqFeeCode());
                    } else {
                        log.warn("未找到费项分类映射: feeCategory={}, feeItem={}", 
                                catResult.getFeeCategory(), feeItem.getFeeItem());
                    }
                    
                    // 计算分摊费用
                    BigDecimal allocatedFee;
                    if (i == records.size() - 1) {
                        // 最后一条记录：用总费用减去已分摊费用，确保分摊总额正确
                        allocatedFee = feeItemAmount.subtract(allocatedTotal);
                    } else {
                        // 按数量比例分摊
                        BigDecimal ratio = BigDecimal.valueOf(qty).divide(totalQtyDecimal, 6, java.math.RoundingMode.HALF_UP);
                        allocatedFee = feeItemAmount.multiply(ratio).setScale(10, java.math.RoundingMode.HALF_UP);
                        allocatedTotal = allocatedTotal.add(allocatedFee);
                    }
                    
                    // 存储分摊费用
                    newRecord.getExtFields().put("allocatedOutboundFee", allocatedFee);
                    newRecord.getExtFields().put("feeItemAllocatedAmount", allocatedFee);
                    newRecord.getExtFields().put("unitPrice", feeItem.getUnitPrice());
                    expandedRecords.add(newRecord);
                    
                    log.debug("创建总体费用项记录: sourceDetailId={}, feeItem={}, qty={}, allocatedFee={}", 
                            originalRecord.getSourceDetailId(), feeItem.getFeeItem(), qty, allocatedFee);
                }
            }
        }
        
        return expandedRecords;
    }

    /**
     * 复制StandardizedRecord
     * 
     * @param original 原始记录
     * @return 副本记录
     */
    private StandardizedRecord copyStandardizedRecord(StandardizedRecord original) {
        StandardizedRecord newRecord = new StandardizedRecord();
        BeanUtils.copyProperties(original, newRecord);
        
        // 重新初始化集合字段，避免引用问题
        newRecord.setQualityIssues(new ArrayList<>());
        newRecord.setExtFields(new HashMap<>());
        
        return newRecord;
    }


    /**
     * 计算TOB尾程费（TOB价卡）
     * 
     * <p>优化后的业务流程：
     * <ol>
     *   <li>从firstRecord获取ISA号</li>
     *   <li>根据ISA号查询warehouse_order和warehouse_order_detail表，获取订单明细</li>
     *   <li>根据firstRecord获取carrier，调用queryTobPriceCardId获取TOB价卡ID</li>
     *   <li>合并ISA订单记录（数量、体积）为1单</li>
     *   <li>调用TOB价卡：起始仓fcCode用仓库关联的，目的仓fcCode用firstRecord的fcCode</li>
     *   <li>返回的费用作为尾程费，按体积分摊到传入的records每一单</li>
     * </ol>
     * 
     * @param records 明细记录
     * @return 处理后的记录
     */
    private List<StandardizedRecord> calculateTobLogisticsFee(List<StandardizedRecord> records, String businessType) {
        log.debug("计算TOB尾程费（TOB价卡）: recordCount={}", records.size());

        // 1. 获取带有ISA号的firstRecord
        StandardizedRecord firstRecord = records.get(0);
        Map<String, List<StandardizedRecord>> itemRecordMap = records.stream()
                .collect(Collectors.groupingBy(r -> r.getItemCode() != null ?
                        r.getItemCode()+(StringUtils.isNotBlank(r.getOverseasSku()) ? r.getOverseasSku() : "UNKNOWN") : "UNKNOWN_WAREHOUSE_" + System.nanoTime()));
        // 7. 根据carrier获取TOB价卡ID（记录日志，但当前TOB价卡接口不需要指定价卡ID）
        CarrierInfoDTO tobPriceCardId = null;
        if (!Objects.equals(BusinessTypeEnum.OUT_O2O.getCode(), firstRecord.getBusinessType()) && !Objects.equals(BusinessTypeEnum.OUT_O2P.getCode(), firstRecord.getBusinessType())) {
            String carrier = firstRecord.getCarrier();
            if (StringUtils.isNotBlank(carrier)) {
                tobPriceCardId = priceCardLookupService.queryTobPriceCardId(carrier, "carrier");
                if (Objects.isNull(tobPriceCardId)) {
                    List<StandardizedRecord> finalTrialRecords =generateFinalTrialRecord(itemRecordMap, String.format("未根据carrier:%s获取到TOB价卡ID", carrier), null);
                    records.addAll(finalTrialRecords);
                    log.debug("未根据carrier获取到TOB价卡ID: carrier={}", carrier);
                    return records;
                }
            } else {
                List<StandardizedRecord> finalTrialRecords =generateFinalTrialRecord(itemRecordMap, "carrier参数不完整", null);
                records.addAll(finalTrialRecords);
                return records;
            }
        } else {
            String logisticsSupplier = firstRecord.getLogisticsSupplier();
            if (StringUtils.isNotBlank(logisticsSupplier)) {
                tobPriceCardId = priceCardLookupService.queryTobPriceCardId(logisticsSupplier, "logisticsSupplier");
                if (Objects.isNull(tobPriceCardId)) {
                    List<StandardizedRecord> finalTrialRecords =generateFinalTrialRecord(itemRecordMap, String.format("未根据logisticsSupplier:%s获取到TOB价卡ID", logisticsSupplier), null);
                    records.addAll(finalTrialRecords);
                    log.debug("未根据logisticsSupplier获取到TOB价卡ID: logisticsSupplier={}", logisticsSupplier);
                    return records;
                }
            } else {
                List<StandardizedRecord> finalTrialRecords =generateFinalTrialRecord(itemRecordMap, "logisticsSupplier参数不完整", null);
                records.addAll(finalTrialRecords);
                return records;
            }
        }
        String queryStr = null;
        Integer queryType = 1;

        if (Objects.equals(BusinessTypeEnum.OUT_O2P.getCode(), businessType) || Objects.equals(BusinessTypeEnum.OUT_O2O.getCode(), businessType)) {
            Optional<StandardizedRecord> any = records.stream().filter(e -> StringUtils.isNotBlank(e.getIsa())).findAny();
            if (any.isPresent()) {
                firstRecord = any.get();
            } else {
                List<StandardizedRecord> finalTrialRecords =generateFinalTrialRecord(itemRecordMap, "缺失ISA单号", tobPriceCardId);
                records.addAll(finalTrialRecords);
                log.warn("TOB尾程费参数校验失败: issues={}", "缺失ISA单号");
                return records;
            }
            queryType = 2;
            queryStr = firstRecord.getIsa();
        } else {
            Optional<StandardizedRecord> any = records.stream().filter(e -> StringUtils.isNotBlank(e.getTrackingNo())).findAny();
            if (any.isPresent()) {
                firstRecord = any.get();
            } else {
                List<StandardizedRecord> finalTrialRecords =generateFinalTrialRecord(itemRecordMap, "VCPO或WAT1P缺失跟踪号", tobPriceCardId);
                records.addAll(finalTrialRecords);
                log.warn("TOB尾程费参数校验失败: issues={}", "VCPO或WAT1P缺失跟踪号");
                return records;
            }
            queryStr = firstRecord.getTrackingNo();
        }




        // 2. 根据ISA号查询warehouse_order和warehouse_order_detail表
        List<IsaOrderDetailDTO> isaOrderDetails = warehouseOrderMapper.queryOrderDetailsByIsa(queryStr, queryType);
        if (CollectionUtils.isEmpty(isaOrderDetails)) {
            List<StandardizedRecord> finalTrialRecords =generateFinalTrialRecord(itemRecordMap, "未查询到订单明细: " + queryStr, tobPriceCardId);
            records.addAll(finalTrialRecords);
            log.warn("未查询到订单明细: isa={}", queryStr);
            return records;
        }
        log.info("查询到订单明细: isa={}, detailCount={}", queryStr, isaOrderDetails.size());

        // 3. 获取起始仓的fcCode（通过仓库代码关联查询）
        String warehouseCode = firstRecord.getStoreCode();
        String originFcCode = firstRecord.getStoreCode();
        if (StringUtils.isBlank(originFcCode)) {
            List<StandardizedRecord> finalTrialRecords =generateFinalTrialRecord(itemRecordMap, "根据仓库代码未查询到起始仓FC Code: "+warehouseCode, tobPriceCardId);
            records.addAll(finalTrialRecords);
            log.warn("根据仓库代码未查询到起始仓FC Code: warehouseCode={}", warehouseCode);
            return records;
        }
        log.debug("获取起始仓FC Code成功: warehouseCode={}, originFcCode={}", warehouseCode, originFcCode);

        // 4. 获取目的仓fcCode（使用firstRecord的fcCode）
        String destFcCode = firstRecord.getBusinessType() == BusinessTypeEnum.OUT_O2O.getCode() ? firstRecord.getDestinationStoreCode() : firstRecord.getFcCode();
        if (StringUtils.isBlank(destFcCode)) {
            List<StandardizedRecord> finalTrialRecords =generateFinalTrialRecord(itemRecordMap, "目的仓FC Code参数不完整", tobPriceCardId);
            records.addAll(finalTrialRecords);
            log.warn("目的仓FC Code参数不完整");
            return records;
        }

        // 5. 合并ISA订单记录（数量、体积）
        StandardizedRecord mergedRecord = buildMergedRecordForTobCalculation(
                firstRecord, isaOrderDetails, originFcCode, destFcCode);

        // 6. 参数校验
        List<String> issues = tobLogisticsFeeValidator.validate(mergedRecord);
        if (!issues.isEmpty()) {
            List<StandardizedRecord> finalTrialRecords =generateFinalTrialRecord(itemRecordMap, String.join(",", issues), tobPriceCardId);
            records.addAll(finalTrialRecords);
            log.warn("TOB尾程费参数校验失败: issues={}", issues);
            return records;
        }



        // 8. 调用TOB价卡计算
        Map<String, Object> totalTobFeeMap = tobPriceCardWrapper.calculate(mergedRecord, tobPriceCardId.getPriceCardId());

        if (totalTobFeeMap != null) {
            if (totalTobFeeMap.containsKey("tobLogisticsFee") && Objects.nonNull(totalTobFeeMap.get("tobLogisticsFee"))) {
                log.info("TOB尾程费计算成功: 跟踪号或isa={}, totalFee={} {}, provider={}",
                        queryStr, totalTobFeeMap.get("tobLogisticsFee"), totalTobFeeMap.get("localCurrency"), totalTobFeeMap.get("tobProviderName"));
            }
            BigDecimal totalTobFee = (BigDecimal) totalTobFeeMap.get("tobLogisticsFee");

            // 11. 按体积分摊尾程费到传入的records
            List<StandardizedRecord> newRecords = feeAllocationEngine.allocateByVolume(
                    totalTobFee, itemRecordMap, mergedRecord, "allocatedTobLogisticsFee");
            
            // 存储TOB尾程费信息
            CarrierInfoDTO finalTobPriceCardId = tobPriceCardId;
            newRecords.forEach(r -> {
                r.setFeeTypeLevel1("尾程费");
                r.setFeeTypeLevel2("尾程费");
                r.setFeeDimension("基础运费");
                r.setFeeTypeLevel3("基础运费");
                r.getExtFields().put("tobLogisticsFee", totalTobFee);
                if (totalTobFeeMap.containsKey("tobProviderName")) {
                    r.getExtFields().put("tobProviderName", totalTobFeeMap.get("tobProviderName"));
                }
                if (totalTobFeeMap.containsKey("tobPriceCardId")) {
                    r.getExtFields().put("tobPriceCardId", totalTobFeeMap.get("tobPriceCardId"));
                }
                if (totalTobFeeMap.containsKey("unitPrice")) {
                    r.getExtFields().put("unitPrice", totalTobFeeMap.get("unitPrice"));
                }
                if (Objects.nonNull(finalTobPriceCardId)) {
                    r.setServiceProvider(finalTobPriceCardId.getSupplierName());
                    r.setPayCompany(finalTobPriceCardId.getPayCompanyName());
                    r.setPriceTableId(finalTobPriceCardId.getPriceCardId().toString());
                }
                r.getExtFields().put("tobOriginFcCode", originFcCode);
                r.getExtFields().put("tobDestFcCode", destFcCode);
                r.getExtFields().put("tobIsaDetailCount", isaOrderDetails.size());
            });
            records.addAll(newRecords);
        } else {
            List<StandardizedRecord> finalTrialRecords =generateFinalTrialRecord(itemRecordMap, "TOB尾程费计算失败: 未找到有效的价卡结果", tobPriceCardId);
            records.addAll(finalTrialRecords);
            log.warn("TOB尾程费计算失败: 未找到有效的价卡结果");
        }

        return records;
    }

    private List<StandardizedRecord> generateFinalTrialRecord(Map<String, List<StandardizedRecord>> recordMap, String issueDesc, CarrierInfoDTO tobPriceCardId) {
        List<StandardizedRecord> finalRecords = new ArrayList<>();
        for (Map.Entry<String, List<StandardizedRecord>> entry : recordMap.entrySet()) {
            String itemCode = entry.getKey();
            List<StandardizedRecord> records = entry.getValue();
            StandardizedRecord standardizedRecord = records.get(0);
            StandardizedRecord finalTrialRecord = new StandardizedRecord();
            BeanUtils.copyProperties(standardizedRecord, finalTrialRecord);
            Map<String, Object> extFields = new HashMap<>();
            extFields.put("allocatedTobLogisticsFee", BigDecimal.ZERO);
            finalTrialRecord.setExtFields(extFields);
            finalTrialRecord.getQualityIssues().add(issueDesc);
            if (Objects.nonNull(tobPriceCardId)) {
                finalTrialRecord.setServiceProvider(tobPriceCardId.getSupplierName());
                finalTrialRecord.setPayCompany(tobPriceCardId.getPayCompanyName());
            }
            finalTrialRecord.setFeeTypeLevel1("尾程费");
            finalTrialRecord.setFeeTypeLevel2("尾程费");
            finalTrialRecord.setFeeDimension("基础运费");
            finalTrialRecord.setAmount(BigDecimal.ZERO);
            finalRecords.add(finalTrialRecord);
        }
        return finalRecords;
    }

    /**
     * 构建合并后的StandardizedRecord用于TOB价卡计算
     * 根据ISA订单明细合并数量和体积，设置起始仓和目的仓的FC Code
     *
     * @param firstRecord    原始firstRecord
     * @param isaOrderDetails ISA订单明细列表
     * @param originFcCode   起始仓FC Code（仓库关联）
     * @param destFcCode     目的仓FC Code（来自firstRecord）
     * @return 合并后的StandardizedRecord
     */
    private StandardizedRecord buildMergedRecordForTobCalculation(
            StandardizedRecord firstRecord,
            List<IsaOrderDetailDTO> isaOrderDetails,
            String originFcCode,
            String destFcCode) {

        // 复制firstRecord作为基础
        StandardizedRecord mergedRecord = new StandardizedRecord();
        BeanUtils.copyProperties(firstRecord, mergedRecord);
        mergedRecord.setQualityIssues(new ArrayList<>(firstRecord.getQualityIssues()));
        mergedRecord.setExtFields(new HashMap<>(firstRecord.getExtFields()));

        // 合并数量
        int totalQuantity = isaOrderDetails.stream()
                .filter(d -> d.getQuantity() != null)
                .mapToInt(d -> d.getQuantity().intValue())
                .sum();
        mergedRecord.setQuantity(totalQuantity);

        // 合并体积（用于分摊）
        BigDecimal totalVolume = isaOrderDetails.stream()
                .filter(d -> d.getVolumeCbm() != null && d.getQuantity() != null)
                .map(d -> d.getVolumeCbm().multiply(d.getQuantity()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        mergedRecord.setVolumeCbm(totalVolume);

        // 合并重量
        BigDecimal totalWeight = isaOrderDetails.stream()
                .filter(d -> d.getWeightKg() != null && d.getQuantity() != null)
                .map(d -> d.getWeightKg().multiply(d.getQuantity()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        mergedRecord.setWeightKg(totalWeight);

        // 设置起始仓FC Code（用于TOB价卡请求的originFcCode）
        // 注意：TobPriceCardWrapper使用warehouseCode作为originFcCode
        // 这里我们需要设置实际的fcCode
        mergedRecord.setOriginFcCode(originFcCode);  // 起始仓FC Code

        // 设置目的仓FC Code
        mergedRecord.setFcCode(destFcCode);
        int palletQty = isaOrderDetails.stream().filter(i -> Objects.nonNull(i.getPalletQty())).mapToInt(IsaOrderDetailDTO::getPalletQty).sum();
        int extraPalletQty = isaOrderDetails.stream().filter(i -> Objects.nonNull(i.getExtraPalletQty())).mapToInt(IsaOrderDetailDTO::getExtraPalletQty).sum();
        // 存储合并信息到扩展字段
        mergedRecord.getExtFields().put("palletType", "standard_pallet");
        // tob价卡计算，超长托数*1.5 转换为标准托
        mergedRecord.setTobPalletQuantity(palletQty + extraPalletQty * 1.5);
        mergedRecord.getExtFields().put("isaDetailCount", isaOrderDetails.size());
        mergedRecord.getExtFields().put("totalQuantity", totalQuantity);
        mergedRecord.getExtFields().put("totalVolume", totalVolume);
        mergedRecord.getExtFields().put("totalWeight", totalWeight);

        log.debug("构建合并记录完成: isa={}, detailCount={}, totalQty={}, totalVolume={}, totalWeight={}, originFcCode={}, destFcCode={}",
                firstRecord.getIsa(), isaOrderDetails.size(), totalQuantity, totalVolume, totalWeight, originFcCode, destFcCode);

        return mergedRecord;
    }

    /**
     * 计算易仓尾程费（易仓接口）
     * 
     * <p>优化后的业务流程：
     * <ol>
     *   <li>根据firstRecord的warehouseCode查询易仓渠道列表</li>
     *   <li>通过warehouseCode获取发件人地址信息</li>
     *   <li>通过fcCode获取收件人地址信息</li>
     *   <li>取firstRecord的海外仓SKU、长宽高、体积、合并后的重量和数量</li>
     *   <li>对每个易仓渠道调用接口，选择最低价格</li>
     *   <li>返回的费用明细映射到feeTypeLevel1/2/3和feeDimension</li>
     *   <li>根据费用明细分组均摊价格到每条记录</li>
     * </ol>
     * 
     * @param records 明细记录
     * @return 处理后的记录
     */
    private List<StandardizedRecord> calculateEcangLogisticsFee(List<StandardizedRecord> records, String businessType) {
        log.debug("计算易仓尾程费（易仓接口）: recordCount={}", records.size());

        // 取第一条记录计算整单尾程费
        StandardizedRecord firstRecord = records.get(0);
        Map<String, List<StandardizedRecord>> itemRecords = records.stream()
                .collect(Collectors.groupingBy(r -> r.getItemCode() != null ?
                        r.getItemCode() : "UNKNOWN_" + System.nanoTime()));
        // 2. 根据warehouseCode查询易仓渠道列表
        String warehouseCode = firstRecord.getWarehouseCode();
        String carrier = firstRecord.getCarrier();
        CarrierInfoDTO carrierInfoDTO = null;
        if (StringUtils.isNotBlank(carrier)) {
            carrierInfoDTO = priceCardLookupService.queryCarrierInfoDTO(carrier);
        }
        LambdaQueryWrapper<BaseWarehouse> warehouseWrapper = new LambdaQueryWrapper<>();
        warehouseWrapper
                .eq(BaseWarehouse::getIsDeleted, 0)
                .and(w -> w.eq(BaseWarehouse::getStoreCode, warehouseCode)
                        .or()
                        .eq(BaseWarehouse::getWarehouseCode, warehouseCode))
                .last("LIMIT 1");

        BaseWarehouse warehouse = baseWarehouseMapper.selectOne(warehouseWrapper);

        if (warehouse == null) {
            List<StandardizedRecord> finalTrialRecords =generateFinalTrialRecord(itemRecords, "未找到仓库: " + warehouseCode, carrierInfoDTO);
            records.addAll(finalTrialRecords);
            log.warn("未找到仓库: warehouseCode={}", warehouseCode);
            return records;
        }
        LambdaQueryWrapper<BaseCountry> countryWrapper = new LambdaQueryWrapper<>();
        countryWrapper.eq(BaseCountry::getCountryIso2, warehouse.getCountryCode()).last("limit 1");
        BaseCountry baseCountry = baseCountryMapper.selectOne(countryWrapper);
        if (baseCountry != null) {
            if (baseCountry.getCurrencyCode() != null) {
                records.forEach(r -> r.setCurrency(baseCountry.getCurrencyCode()));
            } else {
                records.forEach(r -> r.setCurrency("USD"));
            }
        } else {
            records.forEach(r -> r.setCurrency("USD"));
        }
        // 1. 查询仓库ID
        List<String> ecChannels = new ArrayList<>();
        if (Objects.equals(BusinessTypeEnum.OUT_O2O.getCode(), businessType) || Objects.equals(BusinessTypeEnum.OUT_O2P.getCode(), businessType)) {
            if (StringUtils.isBlank(carrier)) {
                List<StandardizedRecord> finalTrialRecords =generateFinalTrialRecord(itemRecords, "调拨单缺失carrier", carrierInfoDTO);
                records.addAll(finalTrialRecords);
                log.warn("调拨单缺失carrier");
                return records;
            }
            ecChannels = ecChannelWarehouseBindService.getEcChannelsByWarehouseCode(warehouse.getWarehouseCode(), carrier);
            if (CollectionUtils.isEmpty(ecChannels)) {
                List<StandardizedRecord> finalTrialRecords =generateFinalTrialRecord(itemRecords, "未找到仓库对应的易仓渠道配置: " + warehouseCode , carrierInfoDTO);
                records.addAll(finalTrialRecords);
                log.warn("未找到仓库对应的易仓渠道配置: warehouseCode={}", warehouseCode);
                return records;
            }
            log.info("查询到易仓渠道: warehouseCode={}, channelCount={}, channels={}",
                    warehouseCode, ecChannels.size(), ecChannels);
        } else {
            String channelCode = records.get(0).getShippingChannel();
            if (StringUtils.isNotBlank(channelCode)) {
                ecChannels.add(channelCode);
            } else {
                List<StandardizedRecord> finalTrialRecords =generateFinalTrialRecord(itemRecords, "未找到仓库对应的易仓渠道配置: " + warehouseCode, carrierInfoDTO);
                records.addAll(finalTrialRecords);
                log.warn("未找到仓库对应的易仓渠道配置: warehouseCode={}", warehouseCode);
                return records;
            }
        }


        // 3. 通过warehouseCode获取发件人地址信息
        BaseWarehouseFcCode shipperAddress = baseWarehouseFcCodeService.getAddressByWarehouseCode(warehouse.getWarehouseCode());
        if (shipperAddress == null) {
            log.warn("未找到仓库对应的发件人地址信息: warehouseCode={}", warehouseCode);
            List<StandardizedRecord> finalTrialRecords =generateFinalTrialRecord(itemRecords, "未找到仓库对应的发件人地址信息: " + warehouseCode, carrierInfoDTO);
            records.addAll(finalTrialRecords);
            return records;
        }

        // 4. 通过fcCode获取收件人地址信息
        String fcCode = firstRecord.getFcCode();
        BaseWarehouseFcCode consigneeAddress = null;
        if (StringUtils.isNotBlank(fcCode)) {
            consigneeAddress = baseWarehouseFcCodeService.getAddressByFcCode(fcCode);
            if (consigneeAddress == null) {
                log.warn("未找到fcCode对应的收件人地址信息: fcCode={}", fcCode);
                List<StandardizedRecord> finalTrialRecords =generateFinalTrialRecord(itemRecords, "未找到fcCode对应的收件人地址信息: fcCode= " + fcCode, carrierInfoDTO);
                records.addAll(finalTrialRecords);
                return records;
            }
        }
        List<StandardizedRecord> expandedRecords = new ArrayList<>();
        expandedRecords.addAll(records);
        for (Map.Entry<String, List<StandardizedRecord>> entry : itemRecords.entrySet()) {
            String item = entry.getKey();
            List<StandardizedRecord> itemRecordsList = entry.getValue();
            StandardizedRecord itemFirstRecord = itemRecordsList.get(0);
            // 1. 参数校验
            List<String> issues = ecangApiValidator.validateEcangLogistics(itemFirstRecord);
            if (!issues.isEmpty()) {
                log.warn("易仓尾程费参数校验失败: issues={}", issues);
                List<StandardizedRecord> finalTrialRecords =generateFinalTrialRecord(itemRecords, String.join(",", issues), carrierInfoDTO);
                records.addAll(finalTrialRecords);
                return records;
            }
            // 6. 多渠道调用易仓接口，选择最低价格
            LogisticsTrialResponseDTO response = ecangLogisticsWrapper.calculateWithMultiChannel(
                    itemFirstRecord, ecChannels, shipperAddress, consigneeAddress);
            // 7. 选择最优渠道
            LogisticsTrialResponseDTO.PriceResultDTO bestChannel = ecangLogisticsWrapper.selectBestChannel(response);

            if (bestChannel == null || bestChannel.getTotalPrice() == null) {
                log.warn("易仓尾程费计算失败: 未找到有效的渠道");
                List<StandardizedRecord> finalTrialRecords =generateFinalTrialRecord(itemRecords, "易仓尾程费计算失败: 未找到有效的渠道", carrierInfoDTO);
                records.addAll(finalTrialRecords);
                return records;
            }
            int itemQuantity = Objects.nonNull(itemFirstRecord.getQuantity()) ? itemFirstRecord.getQuantity() : 1;
            Double totalEcangFee = bestChannel.getTotalPrice() * itemQuantity;
            String currency = bestChannel.getCurrencyCode();
            log.info("易仓尾程费计算成功: totalFee={} {}, channel={}",
                    totalEcangFee, currency, bestChannel.getProductCode());
            // 8. 获取费用明细列表
            List<LogisticsTrialResponseDTO.FeeItemDTO> feeList = bestChannel.getFeeList();

            if (CollectionUtils.isEmpty(feeList)) {
                // 没有费用明细，按原逻辑按件数分摊
                log.debug("无费用明细，按件数分摊总费用");
                itemRecordsList = feeAllocationEngine.allocateByPcs(
                        new BigDecimal(totalEcangFee), itemRecordsList, "allocatedEcangLogisticsFee");

                CarrierInfoDTO finalCarrierInfoDTO = carrierInfoDTO;
                itemRecordsList.forEach(r -> {
                    r.setFeeTypeLevel1("尾程费");
                    r.setFeeTypeLevel2("尾程费");
                    r.setFeeTypeLevel3("尾程费");
                    r.setFeeDimension("尾程费");
                    if (Objects.nonNull(finalCarrierInfoDTO)) {
                        r.setServiceProvider(finalCarrierInfoDTO.getSupplierName());
                        r.setPayCompany(finalCarrierInfoDTO.getPayCompanyName());
                    }
                    r.getExtFields().put("ecangLogisticsFee", totalEcangFee);
                    r.getExtFields().put("ecangChannelName", bestChannel.getProductCode());
                    r.getExtFields().put("ecangChannelCode", bestChannel.getProductCode());
                    r.getExtFields().put("ecangCurrency", currency);
                });
                expandedRecords.addAll(itemRecordsList);
                return itemRecordsList;
            }

            // 9. 有费用明细，按费用明细分组均摊
            log.info("费用明细数量: {}, 记录数量: {}", feeList.size(), records.size());

            // 收集所有费用项名称，用于批量查询费项分类
            List<String> feeItemNames = feeList.stream()
                    .map(LogisticsTrialResponseDTO.FeeItemDTO::getExpenseType_dictText)
                    .filter(Objects::nonNull)
                    .distinct()
                    .collect(Collectors.toList());

            // 批量查询费项分类（feeCategory固定为"尾程费"）
            Map<String, FeeCategoryLevelDTO> categoryMap = new HashMap<>();
            if (!CollectionUtils.isEmpty(feeItemNames)) {
                categoryMap = feeMappingService.batchQueryFeeCategoryLevels("尾程费", feeItemNames);
                log.info("批量查询费项分类完成: categoryMapSize={}/{}", categoryMap.size(), feeItemNames.size());
            }

            // 10. 根据费用明细展开记录并分摊费用


            for (LogisticsTrialResponseDTO.FeeItemDTO feeItem : feeList) {
                String expenseTypeDictText = feeItem.getExpenseType_dictText();
                Double expenseAmount = feeItem.getExpenseAmount() * itemQuantity;

                if (expenseAmount == null || expenseAmount <= 0) {
                    log.debug("费用项金额为0或null，跳过: {}", expenseTypeDictText);
                    continue;
                }

                // 获取该费用项的分类信息
                FeeCategoryLevelDTO levelDTO = categoryMap.get(expenseTypeDictText);

                // 为该费用项创建记录副本并分摊费用
                StandardizedRecord feeItemRecord = createRecordsForEcangFeeItem(
                        itemRecordsList.get(0),
                        expenseTypeDictText,
                        new BigDecimal(expenseAmount),
                        levelDTO,
                        bestChannel,
                        feeItem);

                expandedRecords.add(feeItemRecord);

                log.debug("费用项展开完成: expenseTypeDictText={}, amount={}",
                        expenseTypeDictText, expenseAmount);
            }
            // 如果没有展开任何记录，返回原始记录
            if (expandedRecords.isEmpty()) {
                log.warn("费用项展开后无记录，按原逻辑按件数分摊");
                itemRecordsList = feeAllocationEngine.allocateByPcs(
                        new BigDecimal(totalEcangFee), itemRecordsList, "allocatedEcangLogisticsFee");

                itemRecordsList.forEach(r -> {
                    r.setFeeTypeLevel1("尾程费");
                    r.setFeeTypeLevel2("尾程费");
                    r.setFeeTypeLevel3("尾程费");
                    r.setFeeDimension("尾程费");
                    r.getExtFields().put("ecangLogisticsFee", totalEcangFee);
                    r.getExtFields().put("ecangChannelName", bestChannel.getProductCode());
                    r.getExtFields().put("ecangChannelCode", bestChannel.getProductCode());
                    r.getExtFields().put("ecangCurrency", currency);
                });
                expandedRecords.addAll(itemRecordsList);
                return expandedRecords;
            }

            log.info("易仓尾程费计算完成: 原记录数={}, 展开后记录数={}, 总费用={} {}",
                    records.size(), expandedRecords.size(), totalEcangFee, currency);
        }
        return expandedRecords;
    }

    /**
     * 为单个易仓费用项创建记录副本并分摊费用
     * 
     * @param expenseTypeDictText 费用项名称
     * @param feeItemAmount 费用项金额
     * @param levelDTO 三级分类DTO（可能为null）
     * @param bestChannel 最优渠道信息
     * @param feeItem 费用明细项
     * @return 该费用项对应的记录列表（已分摊费用）
     */
    private StandardizedRecord createRecordsForEcangFeeItem(
            StandardizedRecord originalRecord,
            String expenseTypeDictText,
            BigDecimal feeItemAmount,
            FeeCategoryLevelDTO levelDTO,
            LogisticsTrialResponseDTO.PriceResultDTO bestChannel,
            LogisticsTrialResponseDTO.FeeItemDTO feeItem) {

        // 复制原始记录
        StandardizedRecord newRecord = copyStandardizedRecord(originalRecord);

        // 设置费用维度和费项分类
        newRecord.setFeeDimension(expenseTypeDictText);
        newRecord.getExtFields().put("expenseTypeDictText", expenseTypeDictText);
        newRecord.getExtFields().put("expenseType", feeItem.getExpenseType());

        // 设置三级分类
        if (levelDTO != null) {
            newRecord.setFeeTypeLevel1(levelDTO.getLevel1());
            newRecord.setFeeTypeLevel2(levelDTO.getLevel2());
            newRecord.setFeeTypeLevel3(levelDTO.getLevel3());
            newRecord.getExtFields().put("feeCategoryLevel", levelDTO);
            newRecord.getExtFields().put("bsqFeeCode", levelDTO.getBsqFeeCode());
        } else {
            // 未找到映射，使用默认值
            newRecord.setFeeTypeLevel1("尾程费");
            newRecord.setFeeTypeLevel2("尾程费");
            newRecord.setFeeTypeLevel3(expenseTypeDictText);
//                newRecord.getQualityIssues().add("未找到费项分类映射: " + expenseTypeDictText);
            log.warn("未找到费项分类映射: expenseTypeDictText={}", expenseTypeDictText);
        }

        // 存储分摊费用和易仓相关信息
        newRecord.getExtFields().put("allocatedEcangLogisticsFee", feeItemAmount);
        newRecord.getExtFields().put("feeItemAllocatedAmount", feeItemAmount);
        newRecord.getExtFields().put("ecangLogisticsFee", bestChannel.getTotalPrice());
        newRecord.getExtFields().put("ecangChannelName", bestChannel.getProductCode());
        newRecord.getExtFields().put("ecangChannelCode", bestChannel.getProductCode());
        newRecord.getExtFields().put("ecangCurrency", bestChannel.getCurrencyCode());
        newRecord.getExtFields().put("unitPrice", feeItem.getUnitPrice());
        newRecord.getExtFields().put("currencyRate", feeItem.getCurrencyRate());
        newRecord.getExtFields().put("rmbAmount", feeItem.getRmbAmount());


        log.debug("创建易仓费用项记录: expenseTypeDictText={}, feeItemAmount={}"
                , expenseTypeDictText, feeItemAmount);
        
        return newRecord;
    }


}
