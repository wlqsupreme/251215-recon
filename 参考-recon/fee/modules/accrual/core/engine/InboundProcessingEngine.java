package org.bsq.tms.fee.modules.accrual.core.engine;

import cn.hutool.core.collection.CollUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.fee.modules.accrual.core.allocator.FeeAllocationEngine;
import org.bsq.tms.fee.modules.accrual.core.calculate.WarehousePriceCardWrapper;
import org.bsq.tms.fee.modules.accrual.core.classifier.ContainerTypeClassifier;
import org.bsq.tms.fee.modules.accrual.core.matcher.EcangOrderPriceMatcherService;
import org.bsq.tms.fee.modules.accrual.core.router.BusinessTypeRouter;
import org.bsq.tms.fee.modules.accrual.core.validator.InboundFeeValidator;
import org.bsq.tms.fee.modules.accrual.core.validator.QualityTagService;
import org.bsq.tms.fee.modules.accrual.domain.dto.CarrierInfoDTO;
import org.bsq.tms.fee.modules.accrual.domain.dto.OrderFeeDetailMatchDTO;
import org.bsq.tms.fee.modules.accrual.enums.BusinessTypeEnum;
import org.bsq.tms.fee.modules.accrual.core.lookup.PriceCardLookupService;
import org.bsq.tms.fee.modules.accrual.domain.dto.StandardizedRecord;
import org.bsq.tms.fee.modules.base.mapper.BaseWarehouseMapper;
import org.bsq.tms.fee.modules.pricecard.domain.vo.PriceCalculateWithItemsResponse;
import org.bsq.tms.fee.modules.warehouseOrder.mapper.WarehouseOrderMapper;
import org.springframework.stereotype.Component;

import org.bsq.tms.fee.modules.accrual.domain.dto.FeeCategoryLevelDTO;
import org.springframework.beans.BeanUtils;
import org.springframework.util.CollectionUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 入库业务处理引擎
 * 整合4种入库业务类型的费用计算逻辑
 * 
 * <p>支持的入库业务类型：
 * <ul>
 *   <li>IN_D2O - 国内发海外仓</li>
 *   <li>IN_S2O - 供应商发海外仓</li>
 *   <li>IN_O2O - 海外仓转海外仓</li>
 *   <li>IN_RETURN - 退件入库</li>
 * </ul>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class InboundProcessingEngine {

    private final ContainerTypeClassifier containerTypeClassifier;
    
    // 参数校验器
    private final InboundFeeValidator inboundFeeValidator;

    // 价卡计算服务
    private final WarehousePriceCardWrapper warehousePriceCardWrapper;


    private final org.bsq.tms.fee.modules.accrual.service.IFeeMappingService feeMappingService;

    private final WarehouseOrderMapper warehouseOrderMapper;

    private final EcangOrderPriceMatcherService ecangOrderPriceMatcherService;


    /**
     * 处理入库业务（旧接口 - 保留向后兼容）
     * 根据业务类型路由到不同的处理分支
     *
     * @param records      同一单据的所有明细记录
     * @param priceCardId  仓库价卡ID
     * @return 处理结果列表
     */
    public List<StandardizedRecord> processWithPriceCardId(List<StandardizedRecord> records, Long priceCardId, BusinessTypeEnum businessType, Boolean isMultiWarehouse) {
        if (records == null || records.isEmpty()) {
            log.warn("入库明细记录为空");
            return new ArrayList<>();
        }

        // 取第一条记录的业务类型（同一单据业务类型相同）
        StandardizedRecord firstRecord = records.get(0);
        log.info("开始处理入库业务: businessType={}, recordCount={}", businessType, records.size());
        CarrierInfoDTO supplerInfoByWarehouseCode = warehouseOrderMapper.getSupplerInfoByWarehouseCode(firstRecord.getWarehouseCode());


        // 1. 判断整柜/散货（所有入库业务共同逻辑）
        ContainerTypeClassifier.ContainerDetail containerDetail = 
                containerTypeClassifier.classifyDetail(
                        firstRecord.getContainerType(),firstRecord.getContainerCount(),
                        records.stream().map(StandardizedRecord::getWarehouseCode).collect(Collectors.toList()));

        log.debug("整柜/散货判断: category={}, isFullContainer={}, isLCL={}, isMultiWarehouse={}", 
                containerDetail.getCategory(), 
                containerDetail.isFullContainer(), 
                containerDetail.isLcl(), 
                containerDetail.isMultiWarehouse());

        // 2. 设置入库方式（整柜按箱，散货按托）
        ContainerTypeClassifier.InboundMethod inboundMethod = 
                containerTypeClassifier.getInboundMethod(firstRecord.getTransportMode());
        
        records.forEach(r -> {
            Optional.ofNullable(supplerInfoByWarehouseCode).ifPresent(s -> {
                r.setServiceProvider(supplerInfoByWarehouseCode.getSupplierName());
                r.setPayCompany(supplerInfoByWarehouseCode.getPayCompanyName());
            });
            r.getExtFields().put("isMultiWarehouse", isMultiWarehouse);
            r.getExtFields().put("containerCategory", containerDetail.getCategory().name());
            r.getExtFields().put("inboundMethod", inboundMethod.name());
            r.getExtFields().put("isFullContainer", containerDetail.isFullContainer());
            r.getExtFields().put("isLCL", containerDetail.isLcl());
        });

        // 3. 根据业务类型处理
        switch (businessType) {
            case IN_D2O:
                return processD2O(records, priceCardId);
            case IN_S2O:
                return processS2O(records, priceCardId);
            case IN_O2O:
                return processInboundO2O(records, priceCardId);
            case IN_RETURN:
                return processReturn(records, priceCardId, businessType);
            default:
                log.error("未实现的入库业务类型: {}", businessType);
                records.forEach(r -> r.getQualityIssues().add("未实现的业务类型"));
                return records;
        }
    }

    /**
     * 处理国内发海外仓（IN_D2O）
     * 流程：计算入库费（仓库价卡） → 按数量分摊
     */
    private List<StandardizedRecord> processD2O(List<StandardizedRecord> records, Long priceCardId) {
        log.debug("处理国内发海外仓业务: recordCount={}", records.size());
        return calculateInboundWarehouseFee(records, priceCardId);
    }

    /**
     * 处理供应商发海外仓（IN_S2O）
     * 流程：计算入库费（仓库价卡） → 按数量分摊
     */
    private List<StandardizedRecord> processS2O(List<StandardizedRecord> records, Long priceCardId) {
        log.debug("处理供应商发海外仓业务: recordCount={}", records.size());
        return calculateInboundWarehouseFee(records, priceCardId);
    }

    /**
     * 处理海外仓转海外仓（IN_O2O）
     * 流程：计算入库费（仓库价卡） → 按数量分摊
     */
    private List<StandardizedRecord> processInboundO2O(List<StandardizedRecord> records, Long priceCardId) {
        log.debug("处理海外仓转海外仓入库业务: recordCount={}", records.size());
        return calculateInboundWarehouseFee(records, priceCardId);
    }

    /**
     * 处理退件入库（IN_RETURN）
     * 流程：计算入库费（仓库价卡） → 按数量分摊
     */
    private List<StandardizedRecord> processReturn(List<StandardizedRecord> records, Long priceCardId, BusinessTypeEnum businessType) {
        log.debug("处理退件入库业务: recordCount={}", records.size());
        List<StandardizedRecord> result = calculateInboundWarehouseFee(records, priceCardId);
        result.addAll(processEcangFulfillment(records, businessType));
        return result;
    }

    /**
     * 处理易仓履约业务（退件入库）
     * 新逻辑：批量查询订单费用明细 → 根据费用明细拆分记录 → 批量映射费项分类
     */
    private List<StandardizedRecord> processEcangFulfillment(
            List<StandardizedRecord> records, BusinessTypeEnum businessType) {

        log.info("处理易仓履约业务: businessType={}, recordCount={}", businessType, records.size());

        try {
            // 1. 批量查询订单费用明细（三表关联）
            Map<String, List<OrderFeeDetailMatchDTO>> feeDetailsMap =
                    ecangOrderPriceMatcherService.batchQueryOrderFeeDetails(records);

            log.info("批量查询订单费用明细完成: feeDetailsMapSize={}", feeDetailsMap.size());

            Map<String, List<StandardizedRecord>> groupedRecords = records.stream()
                    .collect(Collectors.groupingBy(r -> {return r.getBusinessCode() + ":" + r.getItemCode();}));

            // 2. 拆分记录：根据费用明细拆分为多条StandardizedRecord
            List<StandardizedRecord> expandedRecords = new ArrayList<>();
            int matchedCount = 0;
            int unmatchedCount = 0;
            Double totalVolume = records.stream().filter(a -> Objects.nonNull(a.getVolumeCbm())).mapToDouble(e -> e.getVolumeCbm().multiply(new BigDecimal(e.getQuantity())).doubleValue()).sum();
            for(Map.Entry<String, List<StandardizedRecord>> entry : groupedRecords.entrySet()) {
                String key = entry.getKey();
                List<StandardizedRecord> groupRecords = entry.getValue();
                StandardizedRecord originalRecord = groupRecords.get(0);

                String mapKey = ecangOrderPriceMatcherService.buildMapKey(originalRecord);
                List<OrderFeeDetailMatchDTO> feeDetails = feeDetailsMap.get(mapKey);
                StandardizedRecord newRecord = new StandardizedRecord();
                BeanUtils.copyProperties(originalRecord, newRecord);
                newRecord.setExtFields(new HashMap<>());
                newRecord.setQualityIssues(new ArrayList<>());
                newRecord.setAmount(BigDecimal.ZERO);
                if (!CollectionUtils.isEmpty(feeDetails)) {
                    // 有费用明细，拆分记录
                    List<StandardizedRecord> splitRecords = splitRecordByFeeDetails(newRecord, feeDetails, totalVolume);
                    expandedRecords.addAll(splitRecords);
                    matchedCount++;
                    log.debug("记录匹配到费用明细: sourceDetailId={}, feeDetailCount={}, splitRecordCount={}",
                            newRecord.getSourceDetailId(), feeDetails.size(), splitRecords.size());
                } else {
                    // 未匹配到费用明细
//                    newRecord.getQualityIssues().add("未匹配到易仓订单费用明细");
//                    newRecord.getExtFields().put("ecangMatched", false);
//                    newRecord.setFeeTypeLevel1("尾程费");
//                    newRecord.setFeeTypeLevel2("尾程费");
//                    expandedRecords.add(newRecord);
                    unmatchedCount++;
                    log.warn("未匹配到易仓订单费用明细: sourceDetailId={}, businessCode={}, itemCode={}",
                            newRecord.getSourceDetailId(), newRecord.getBusinessCode(), newRecord.getItemCode());
                    continue;
                }
            }
            if (CollUtil.isEmpty(expandedRecords)) {
                return expandedRecords;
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
                categoryMap = feeMappingService.batchQueryFeeCategoryLevels("尾程费", allFeeItems);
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
            return expandedRecords;
        } catch (Exception e) {
            log.error("处理易仓履约业务失败: businessType={}", businessType, e);
            records.forEach(r -> {
                r.getExtFields().put("ecangMatched", false);
                r.setFeeTypeLevel1("尾程费");
                r.setFeeTypeLevel2("尾程费");
                r.getQualityIssues().add("处理易仓履约业务失败: " + e.getMessage());
            });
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
            Double totalVolume) {

        if (CollectionUtils.isEmpty(feeDetails)) {
            log.debug("费用明细为空，不进行拆分: sourceDetailId={}", originalRecord.getSourceDetailId());
            return List.of(originalRecord);
        }

        List<StandardizedRecord> splitRecords = new ArrayList<>();

        for (OrderFeeDetailMatchDTO feeDetail : feeDetails) {
            // 复制原始记录
            if (feeDetail.getFeeType() == 2) {
                StandardizedRecord newRecord = new StandardizedRecord();
                BeanUtils.copyProperties(originalRecord, newRecord);

                // 重新初始化集合字段
                newRecord.setQualityIssues(new ArrayList<>(originalRecord.getQualityIssues()));
                newRecord.setExtFields(new java.util.HashMap<>(originalRecord.getExtFields()));
                BigDecimal multiply = null;
                multiply = feeDetail.getExpenseAmount().multiply(new BigDecimal(originalRecord.getVolumeCbm().multiply(new BigDecimal(originalRecord.getQuantity())).doubleValue()).divide(new BigDecimal(totalVolume), 10, RoundingMode.HALF_UP)).setScale(6, RoundingMode.HALF_UP);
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

        }

        log.info("记录拆分完成: sourceDetailId={}, 原记录数=1, 拆分后记录数={}",
                originalRecord.getSourceDetailId(), splitRecords.size());

        return splitRecords;
    }

    /**
     * 计算入库费（仓库价卡）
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
     * @return 处理后的记录（按费用项展开后的记录列表）
     */
    private List<StandardizedRecord> calculateInboundWarehouseFee(
            List<StandardizedRecord> records, Long priceCardId) {
        
        log.debug("计算入库费（仓库价卡）: recordCount={}, priceCardId={}", records.size(), priceCardId);

        // 如果价卡为空，记录错误并返回
        if (priceCardId == null) {
            String issue = "计算入库费失败：未找到仓库价卡";
            records.forEach(r -> r.getQualityIssues().add(issue));
            log.warn("入库费计算失败：价卡缺失，recordCount={}", records.size());
            return records;
        }
        
        MergeField generate = MergeQuantityGenerate.generate(records);
        records.forEach(r -> {
            r.setTotalProductLabel(generate.getProductLabelCount());
            r.setTotalOuterLabel(generate.getOuterLabelCount());
            r.setTotalPalletLabel(generate.getPalletLabelCount());
            r.setAllPalletCount(generate.getAllPalletCount());
            r.setSkuCount(generate.getTotalSkuCount());
        });
        // 合并一单做计算
        StandardizedRecord firstRecord = records.get(0);
        firstRecord.setSkuCount(generate.getTotalSkuCount());
        List<String> issues = inboundFeeValidator.validate(firstRecord, generate);
        if (!issues.isEmpty()) {
            firstRecord.getQualityIssues().addAll(issues);
            log.warn("入库费参数校验失败: sourceDetailId={}, issues={}",
                    firstRecord.getSourceDetailId(), issues);
            return records;
        }

        // 调用仓库价卡多商品项计算入库费
        PriceCalculateWithItemsResponse response = warehousePriceCardWrapper.calculateWithItems(
                records, priceCardId, "入库费", generate);

        BigDecimal totalAmount = warehousePriceCardWrapper.getTotalAmountWithItems(response);

        if (totalAmount.compareTo(BigDecimal.ZERO) <= 0) {
            String issue = "入库费计算失败：计算结果为0";
            firstRecord.getQualityIssues().add(issue);
            log.warn("入库费计算失败: sourceDetailId={}", firstRecord.getSourceDetailId());
            return records;
        }

        // 存储原始响应信息到第一条记录
        firstRecord.getExtFields().put("inboundFeeResponse", response);
        firstRecord.getExtFields().put("inboundFeeAmount", totalAmount);

        // 使用新的分摊方法：按item匹配并分摊费用
        List<StandardizedRecord> expandedRecords = expandAndAllocateByFeeCategory(records, response);

        log.info("入库费计算完成: 原记录数={}, 展开后记录数={}, 总费用={}", 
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
            categoryLevelMap = feeMappingService.batchQueryFeeCategoryLevels("入库费", new ArrayList<>(allFeeItems));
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
                    // 设置币种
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
                    newRecord.getExtFields().put("allocatedInboundFee", feeAmount);
                    newRecord.getExtFields().put("feeItemAllocatedAmount", feeAmount);
                    newRecord.getExtFields().put("unitPrice", feeItem.getUnitPrice());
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
                    newRecord.getExtFields().put("allocatedInboundFee", allocatedFee);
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
        newRecord.setQualityIssues(new ArrayList<>(original.getQualityIssues()));
        newRecord.setExtFields(new HashMap<>(original.getExtFields()));
        
        return newRecord;
    }

}
