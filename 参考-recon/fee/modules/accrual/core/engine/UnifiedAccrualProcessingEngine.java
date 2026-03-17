package org.bsq.tms.fee.modules.accrual.core.engine;

import cn.hutool.core.collection.CollUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.fee.modules.accrual.core.lookup.PriceCardLookupService;
import org.bsq.tms.fee.modules.accrual.core.router.BusinessTypeRouter;
import org.bsq.tms.fee.modules.accrual.domain.dto.StandardizedRecord;
import org.bsq.tms.fee.modules.accrual.enums.BusinessTypeEnum;
import org.bsq.tms.fee.modules.pricecard.domain.entity.PriceCard;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 统一计提处理引擎
 * 整合入库和出库费用计算逻辑
 * 
 * <p>核心功能：
 * <ul>
 *   <li>统一处理出库费和入库费</li>
 *   <li>自动识别业务类型</li>
 *   <li>价卡缺失容错（继续处理其他费用）</li>
 *   <li>返回统一的处理结果</li>
 * </ul>
 * 
 * <p>处理流程：
 * <ol>
 *   <li>按单据分组</li>
 *   <li>识别业务类型（出库/入库/混合）</li>
 *   <li>查询仓库价卡（可选）</li>
 *   <li>处理出库费（如果需要）</li>
 *   <li>处理入库费（如果需要）</li>
 *   <li>返回处理后的记录</li>
 * </ol>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class UnifiedAccrualProcessingEngine {

    private final InboundProcessingEngine inboundProcessingEngine;
    private final OutboundProcessingEngine outboundProcessingEngine;
    private final BusinessTypeRouter businessTypeRouter;
    private final PriceCardLookupService priceCardLookupService;
    private final org.bsq.tms.fee.modules.accrual.service.IFeeAccrualFeeMappingCategoryService categoryService;

    /**
     * 批量处理计提任务（按单据分组，逐单处理）
     *
     * @param allRecords 所有记录
     * @return 处理后的记录
     */
    public List<StandardizedRecord> batchProcess(List<StandardizedRecord> allRecords) {
        log.info("开始统一处理计提任务: totalRecords={}", allRecords.size());

        // 按单据号分组
        Map<String, List<StandardizedRecord>> groupedRecords = allRecords.stream()
                .collect(Collectors.groupingBy(r -> {
                    if (r.getBusinessCode() != null && (r.getBusinessType().equals("IN_D2O") || r.getBusinessType().equals("IN_S2O"))) {
                        return r.getBusinessCode();
                    } else if (r.getBusinessCode() != null && !r.getBusinessType().equals("IN_D2O") && !r.getBusinessType().equals("IN_S2O")) {
                        return r.getBusinessCode() + ":" + r.getBusinessType();
                    } else {
                        return "UNKNOWN_" + System.nanoTime();
                    }}));

        List<StandardizedRecord> processedRecords = new ArrayList<>();
        int successCount = 0;
        int failureCount = 0;

        // 逐单处理
        for (Map.Entry<String, List<StandardizedRecord>> entry : groupedRecords.entrySet()) {
            String businessCode = entry.getKey();
            List<StandardizedRecord> orderRecords = entry.getValue();

            log.info("处理单据: businessCode:businessType={}, recordCount={}", businessCode, orderRecords.size());
            orderRecords.forEach(r -> r.setOrderQuantity(orderRecords.size()));
            try {
                // 统一处理（同时处理出库费和入库费）
                List<StandardizedRecord> processed = process(orderRecords);
                if(!processed.get(0).getQualityIssues().contains("无法识别的业务类型")) {
                    processedRecords.addAll(processed);
                }
                // 检查是否有质量问题
                boolean hasIssues = processed.stream()
                        .anyMatch(r -> !r.getQualityIssues().isEmpty());
                
                if (hasIssues) {
                    failureCount++;
                } else {
                    successCount++;
                }
            } catch (Exception e) {
                log.error("处理单据失败: businessCode:businessType={}, exception={}", businessCode, e);
                orderRecords.forEach(r -> r.getQualityIssues().add("处理失败: " + e.getMessage()));
                processedRecords.addAll(orderRecords);
                failureCount++;
            }
        }

        log.info("统一处理完成: totalOrders={}, success={}, failure={}", 
                groupedRecords.size(), successCount, failureCount);

        return processedRecords;
    }

    /**
     * 统一处理单据（同时处理出库费和入库费）
     *
     * @param records 同一单据的所有明细记录
     * @return 处理后的记录
     */
    public List<StandardizedRecord> process(List<StandardizedRecord> records) {
        if (records == null || records.isEmpty()) {
            log.warn("明细记录为空");
            return new ArrayList<>();
        }
        List<StandardizedRecord> result = new ArrayList<>();
        // 取第一条记录识别业务类型
        StandardizedRecord firstRecord = records.get(0);
        BusinessTypeEnum businessType = businessTypeRouter.determineBusinessType(firstRecord);

        if (businessType == null || businessType == BusinessTypeEnum.OTHER) {
            log.error("无法识别的业务类型: businessType={}, businessCode={}", 
                    firstRecord.getBusinessType(), firstRecord.getBusinessCode());
            records.forEach(r -> r.getQualityIssues().add("无法识别的业务类型"));
            return records;
        }

        log.debug("识别到业务类型: businessType={}, businessCode={}", 
                businessType, firstRecord.getBusinessCode());

        Map<String, List<StandardizedRecord>> warehouseRecords = records.stream()
                .collect(Collectors.groupingBy(r -> r.getWarehouseCode() != null ?
                        r.getWarehouseCode() : "UNKNOWN_WAREHOUSE_" + System.nanoTime()));
        // 映射业务分类到三级分类（bizTypeLevel1/2/3）
        mapBusinessTypeCategories(records, businessType);
        boolean needInbound = isInboundBusiness(businessType);
        List<Long> priceCardIdList = new ArrayList<>();
        // 明细多仓为散货
        Boolean isMultiWarehouse = warehouseRecords.size() > 1;
        for (Map.Entry<String, List<StandardizedRecord>> entry : warehouseRecords.entrySet()) {
            String warehouseCode = entry.getKey();
            List<StandardizedRecord> warehouseRecordsList = entry.getValue();
            // 查询仓库价卡（尝试查询，失败不阻塞）
            PriceCard priceCard = tryQueryPriceCard(warehouseCode);
            Long priceCardId = Optional.ofNullable(priceCard).map(PriceCard::getId).orElse(null);
            priceCardIdList.add(priceCardId);


            // 处理入库费
            if (needInbound) {
                warehouseRecordsList = processInboundFees(warehouseRecordsList, priceCardId, businessType, isMultiWarehouse);
                result.addAll(warehouseRecordsList);
            }
        }
        if (needInbound) {
            return result;
        }


        // 判断需要处理哪些费用类型
        boolean needOutbound = isOutboundBusiness(businessType);


        log.debug("费用处理类型: businessType={}, needOutbound={}, needInbound={}", 
                businessType, needOutbound, needInbound);

        // 处理出库费
        if (needOutbound) {
            records = processOutboundFees(records, CollUtil.isNotEmpty(priceCardIdList) ? priceCardIdList.get(0) : null, businessType);
        }



        // 如果都不需要处理，记录警告
        if (!needOutbound && !needInbound) {
            log.warn("该业务类型不需要处理费用: businessType={}", businessType);
            records.forEach(r -> r.getQualityIssues().add("该业务类型不需要处理费用"));
        }

        return records;
    }

    /**
     * 尝试查询仓库价卡（失败不阻塞）
     *
     * @param warehouseCode 仓库代码
     * @return 价卡ID，失败返回null
     */
    private PriceCard tryQueryPriceCard(String warehouseCode) {
        try {
            PriceCard priceCard = priceCardLookupService.queryWarehousePriceCardId(warehouseCode);
            if (priceCard == null) {
                log.warn("未找到仓库价卡，部分费用计算可能失败: warehouseCode={}", warehouseCode);
            } else {
                log.debug("查询到仓库价卡: warehouseCode={}, priceCardId={}", warehouseCode, priceCard.getId());
            }
            return priceCard;
        } catch (Exception e) {
            log.error("查询仓库价卡异常: warehouseCode={}", warehouseCode, e);
            return null;
        }
    }

    /**
     * 判断是否为出库业务
     *
     * @param businessType 业务类型
     * @return 是否需要处理出库费
     */
    private boolean isOutboundBusiness(BusinessTypeEnum businessType) {
        return businessType == BusinessTypeEnum.OUT_O2O ||
               businessType == BusinessTypeEnum.OUT_O2P ||
               businessType == BusinessTypeEnum.OUT_VCPO ||
               businessType == BusinessTypeEnum.OUT_WMT1P ||
               businessType == BusinessTypeEnum.OUT_SALES_2B ||
               businessType == BusinessTypeEnum.OUT_VC_DF ||
               businessType == BusinessTypeEnum.OUT_SALES_1D ||
               businessType == BusinessTypeEnum.OUT_REISSUE ||
               businessType == BusinessTypeEnum.OUT_SCRAP;
    }

    /**
     * 判断是否为入库业务
     *
     * @param businessType 业务类型
     * @return 是否需要处理入库费
     */
    private boolean isInboundBusiness(BusinessTypeEnum businessType) {
        return businessType == BusinessTypeEnum.IN_D2O ||
               businessType == BusinessTypeEnum.IN_S2O ||
               businessType == BusinessTypeEnum.IN_O2O ||
               businessType == BusinessTypeEnum.IN_RETURN;
    }

    /**
     * 处理出库费用
     *
     * @param records 记录列表
     * @param priceCardId 价卡ID（可能为null）
     * @param businessType 业务类型
     * @return 处理后的记录
     */
    private List<StandardizedRecord> processOutboundFees(List<StandardizedRecord> records, 
                                                          Long priceCardId, 
                                                          BusinessTypeEnum businessType) {
        log.debug("开始处理出库费用: businessType={}, recordCount={}, hasPriceCard={}", 
                businessType, records.size(), priceCardId != null);

        try {
            // 调用出库引擎处理
            if (priceCardId != null) {
                // 有价卡，正常处理
                records = outboundProcessingEngine.processWithPriceCardId(records, priceCardId, businessType);
            } else {
                // 无价卡，尝试处理（部分功能可能失败）
                log.warn("出库费用处理无价卡: businessType={}", businessType);
                records = outboundProcessingEngine.processWithPriceCardId(records, null, businessType);
                // 对于需要价卡但缺失的情况，引擎内部会记录质量问题
            }
        } catch (Exception e) {
            log.error("处理出库费用失败: businessType={}", businessType, e);
            records.forEach(r -> r.getQualityIssues().add("出库费用处理失败: " + e.getMessage()));
        }

        return records;
    }

    /**
     * 处理入库费用
     *
     * @param records 记录列表
     * @param priceCardId 价卡ID（可能为null）
     * @param businessType 业务类型
     * @return 处理后的记录
     */
    private List<StandardizedRecord> processInboundFees(List<StandardizedRecord> records, 
                                                         Long priceCardId, 
                                                         BusinessTypeEnum businessType,Boolean isMultiWarehouse) {
        log.debug("开始处理入库费用: businessType={}, recordCount={}, hasPriceCard={}", 
                businessType, records.size(), priceCardId != null);

        try {
            // 调用入库引擎处理
            if (priceCardId != null) {
                // 有价卡，正常处理
                records = inboundProcessingEngine.processWithPriceCardId(records, priceCardId, businessType, isMultiWarehouse);
            } else {
                // 无价卡，尝试处理（部分功能可能失败）
                log.warn("入库费用处理无价卡: businessType={}", businessType);
                records = inboundProcessingEngine.processWithPriceCardId(records, null, businessType, isMultiWarehouse);
                // 对于需要价卡但缺失的情况，引擎内部会记录质量问题
            }
        } catch (Exception e) {
            log.error("处理入库费用失败: businessType={}", businessType, e);
            records.forEach(r -> r.getQualityIssues().add("入库费用处理失败: " + e.getMessage()));
        }

        return records;
    }

    /**
     * 映射业务类型到三级分类
     * 根据 businessType 查询 fee_accrual_fee_mapping_category 表（category_type='BIZ'）
     * 将分类路径解析为 bizTypeLevel1/2/3，设置到每个 StandardizedRecord
     *
     * @param records 记录列表
     * @param businessType 业务类型枚举
     */
    public void mapBusinessTypeCategories(List<StandardizedRecord> records, BusinessTypeEnum businessType) {
        try {
            // 使用业务类型的 code 作为 category_code
            String categoryCode = businessType.getCode();
            
            log.debug("开始映射业务分类: businessType={}, categoryCode={}", businessType, categoryCode);

            // 查询业务分类信息
            com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<org.bsq.tms.fee.modules.accrual.domain.entity.FeeAccrualFeeMappingCategory> queryWrapper = 
                    new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<>();
            queryWrapper.eq(org.bsq.tms.fee.modules.accrual.domain.entity.FeeAccrualFeeMappingCategory::getCategoryCode, categoryCode)
                    .eq(org.bsq.tms.fee.modules.accrual.domain.entity.FeeAccrualFeeMappingCategory::getCategoryType, "BIZ")
                    .eq(org.bsq.tms.fee.modules.accrual.domain.entity.FeeAccrualFeeMappingCategory::getStatus, 1)
                    .eq(org.bsq.tms.fee.modules.accrual.domain.entity.FeeAccrualFeeMappingCategory::getIsDeleted, 0)
                    .last("LIMIT 1");
            
            org.bsq.tms.fee.modules.accrual.domain.entity.FeeAccrualFeeMappingCategory category = categoryService.getOne(queryWrapper);
            
            if (category == null || category.getCategoryPath() == null || category.getCategoryPath().isEmpty()) {
                log.warn("未找到业务分类映射: categoryCode={}", categoryCode);
                records.forEach(e -> e.setBizTypeLevel3(businessType.getCode()));
                return;
            }

            // 解析分类路径（格式：level1/level2/level3）
            String categoryPath = category.getCategoryPath();
            String[] levels = categoryPath.split("/");
            
            String bizTypeLevel1 = levels.length >= 1 ? levels[0].trim() : null;
            String bizTypeLevel2 = levels.length >= 2 ? levels[1].trim() : null;
            String bizTypeLevel3 = levels.length >= 3 ? levels[2].trim() : null;

            log.debug("业务分类映射成功: categoryCode={}, level1={}, level2={}, level3={}", 
                    categoryCode, bizTypeLevel1, bizTypeLevel2, bizTypeLevel3);

            // 设置到每个 StandardizedRecord 的 bizTypeLevel 字段
            for (org.bsq.tms.fee.modules.accrual.domain.dto.StandardizedRecord record : records) {
                record.setBizTypeLevel1(bizTypeLevel1);
                record.setBizTypeLevel2(bizTypeLevel2);
                record.setBizTypeLevel3(Objects.nonNull(bizTypeLevel3) ? bizTypeLevel3 : businessType.getCode());
            }
            
        } catch (Exception e) {
            log.error("映射业务分类失败: businessType={}", businessType, e);
            // 不影响主流程，继续执行
        }
    }
}

