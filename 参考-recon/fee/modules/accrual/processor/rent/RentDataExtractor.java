package org.bsq.tms.fee.modules.accrual.processor.rent;

import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.StrUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.bsq.tms.fee.modules.accrual.domain.dto.AccrualTaskContext;
import org.bsq.tms.fee.modules.accrual.domain.entity.FeeAccrualFeeMapping;
import org.bsq.tms.fee.modules.accrual.service.IFeeMappingService;
import org.bsq.tms.fee.job.dto.JobConditionParam;
import org.bsq.tms.fee.modules.base.domain.entity.*;
import org.bsq.tms.fee.modules.base.domain.vo.WarehouseOverseasSkuPair;
import org.bsq.tms.fee.modules.base.mapper.BaseWarehouseMapper;
import org.bsq.tms.fee.modules.inventoryage.domain.entity.InventoryAgeDailyReport;
import org.bsq.tms.fee.modules.storage.domain.entity.StorageBillRentWide;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 仓租数据抽取器
 * 负责从不同数据源抽取仓租相关数据
 *
 * <p>支持三个场景的数据抽取：
 * <ul>
 *   <li>场景1&2：storage_bill_rent_wide + inventory_age_daily_report + mapping</li>
 *   <li>场景3：base_warehouse_daily_inventory（AUSLAX01仓库）</li>
 * </ul>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RentDataExtractor {

    private static final String STORAGE_FEE_BSQ_CODE = "STORAGE_FEE_BASE_FEE";

    private final RentDimensionQueryService rentDimensionQueryService;
    private final BaseWarehouseMapper baseWarehouseMapper;
    private final RentDataAssembler rentDataAssembler;
    private final IFeeMappingService feeMappingService;

    /**
     * 抽取仓租数据
     *
     * @param context 任务上下文
     * @return 原始数据记录列表
     */
    public List<Map<String, Object>> extractRentData(AccrualTaskContext context) {
        log.info("开始抽取仓租数据: taskId={}, dateRange={}~{}, warehouse={}",
                context.getTaskId(),
                context.getBillingDateStart(),
                context.getBillingDateEnd(),
                context.getWarehouseCode());

        List<Map<String, Object>> allData = new ArrayList<>();

        try {
            // 场景1&2：非自营仓和配件场景
            List<Map<String, Object>> selfOperatedData = extractSelfOperatedRentData(context);
            allData.addAll(selfOperatedData);
            log.info("非自营仓/配件数据抽取完成: recordCount={}", selfOperatedData.size());

            // 场景3：自营仓（AUSLAX01）场景
            List<Map<String, Object>> nonSelfOperatedData = extractNonSelfOperatedRentData(context);
            allData.addAll(nonSelfOperatedData);
            log.info("自营仓数据抽取完成: recordCount={}", nonSelfOperatedData.size());

        } catch (Exception e) {
            log.error("仓租数据抽取失败: taskId={}", context.getTaskId(), e);
            throw new RuntimeException("仓租数据抽取失败: " + e.getMessage(), e);
        }

        log.info("仓租数据抽取完成: taskId={}, totalRecordCount={}",
                context.getTaskId(), allData.size());
        return allData;
    }

    /**
     * 抽取自营仓和配件数据（场景1&2）
     *
     * <p>分步查询策略：
     * <ol>
     *   <li>查询主表：storage_bill_rent_wide</li>
     *   <li>批量查询维表：海外仓SKU映射、库龄日报、仓库、服务商、商品</li>
     *   <li>内存组装：将主表数据与维表数据进行匹配组装</li>
     * </ol>
     */
    private List<Map<String, Object>> extractSelfOperatedRentData(AccrualTaskContext context) {
        log.info("抽取非自营仓/配件仓租数据: dateRange={}~{}",
                context.getBillingDateStart(), context.getBillingDateEnd());

        // 从扩展参数中获取条件参数
        JobConditionParam conditionParam = null;
        if (context.getExtParams() != null && context.getExtParams().containsKey("conditionParam")) {
            Object paramObj = context.getExtParams().get("conditionParam");
            if (paramObj instanceof JobConditionParam) {
                conditionParam = (JobConditionParam) paramObj;
            }
        }

        // 1. 查询主表数据
        List<StorageBillRentWide> mainRecords = rentDimensionQueryService.queryStorageBillRentWideMainData(
                context.getBillingDateStart(),
                context.getBillingDateEnd(),
                context.getWarehouseCode(),
                conditionParam
        );

        if (CollectionUtils.isEmpty(mainRecords)) {
            log.info("未查询到仓租主表数据");
            return Collections.emptyList();
        }

        // 2. 提取关联字段
        List<String> overseasSkus = extractOverseasSkus(mainRecords);
        List<String> warehouseNames = extractWarehouseNames(mainRecords);
        List<String> billingDates = extractBillingDates(mainRecords);

        // 3. 批量查询维表数据
        List<BaseOverseasSku> skuMappings = rentDimensionQueryService.batchQuerySkuMappingsByWarehouseAndOverseasSkus(overseasSkus);
        List<String> items = extractItemsFromMappings(skuMappings);

        List<InventoryAgeDailyReport> inventoryReports = queryInventoryReportsForDateRange(billingDates, warehouseNames, items);
        List<BaseWarehouse> warehouses = baseWarehouseMapper.queryWarehouseList(StrUtil.EMPTY);
        Map<String, FeeAccrualFeeMapping> feeTypeMappings = buildStorageFeeMappings(warehouses, warehouseNames);
        List<String> spCodes = extractSpCodesFromWarehouses(warehouses);
        List<BaseSupplier> suppliers = rentDimensionQueryService.batchQuerySuppliers(spCodes);
        List<BaseSystemGoods> systemGoods = rentDimensionQueryService.batchQuerySystemGoods(items);

        // 4. 数据组装
        return rentDataAssembler.assembleSelfOperatedData(
                mainRecords, skuMappings, inventoryReports,
                warehouses, suppliers, systemGoods, feeTypeMappings);
    }

    /**
     * 抽取非自营仓数据（场景3：AUSLAX01）
     *
     * <p>分步查询策略：
     * <ol>
     *   <li>查询主表：base_warehouse_daily_inventory</li>
     *   <li>批量查询维表：海外仓SKU映射、仓库、服务商、商品</li>
     *   <li>内存组装：将主表数据与维表数据进行匹配组装</li>
     * </ol>
     */
    private List<Map<String, Object>> extractNonSelfOperatedRentData(AccrualTaskContext context) {
        log.info("抽取自营仓仓租数据: dateRange={}~{}",
                context.getBillingDateStart(), context.getBillingDateEnd());

        // 只查询AUSLAX01仓库的数据
        String targetWarehouse = "AUSLAX01";
        String warehouseFilter = context.getWarehouseCode();

        // 如果指定了仓库且不是AUSLAX01，则跳过
        if (warehouseFilter != null && !targetWarehouse.equals(warehouseFilter)) {
            log.info("指定仓库{}不是AUSLAX01，跳过自营仓数据抽取", warehouseFilter);
            return Collections.emptyList();
        }

        // 1. 查询主表数据
        List<BaseWarehouseDailyInventory> mainRecords = rentDimensionQueryService.queryWarehouseDailyInventoryMainData(
                context.getBillingDateStart(),
                context.getBillingDateEnd(),
                targetWarehouse
        );

        if (CollectionUtils.isEmpty(mainRecords)) {
            log.info("未查询到WMS库存主表数据");
            return Collections.emptyList();
        }

        // 2. 提取关联字段
        List<String> overseasSkus =   mainRecords.stream()
                .map(BaseWarehouseDailyInventory::getOverseasWarehouseSku)
                .filter(sku -> sku != null && !sku.trim().isEmpty())
                .distinct()
                .collect(Collectors.toList());
        List<String> warehouseCodes = extractWarehouseCodesFromInventory(mainRecords);
        List<String> billingDates = mainRecords.stream()
                .map(BaseWarehouseDailyInventory::getSyncDate)
                .filter(Objects::nonNull)
                .map(LocalDate::toString)
                .distinct()
                .collect(Collectors.toList());

        // 3. 批量查询维表数据
        // 构建仓库代码和海外仓SKU的组合
        List<BaseOverseasSku> skuMappings = rentDimensionQueryService.batchQuerySkuMappingsByWarehouseAndOverseasSkus(overseasSkus);
        List<String> skus = skuMappings.stream().map(BaseOverseasSku::getItem).distinct().collect(Collectors.toList());
        List<InventoryAgeDailyReport> inventoryReports = queryInventoryReportsForDateRange(
                billingDates,
                Collections.singletonList(targetWarehouse),
                skus);
        List<BaseWarehouse> warehouses = baseWarehouseMapper.queryWarehouseList(StrUtil.EMPTY);
        Map<String, FeeAccrualFeeMapping> feeTypeMappings = buildStorageFeeMappings(warehouses, warehouseCodes);
        List<String> spCodes = extractSpCodesFromWarehouses(warehouses);
        List<BaseSupplier> suppliers = rentDimensionQueryService.batchQuerySuppliers(spCodes);
        List<BaseSystemGoods> systemGoods = rentDimensionQueryService.batchQuerySystemGoods(skus);

        // 4. 数据组装
        return rentDataAssembler.assembleNonSelfOperatedData(
                mainRecords, skuMappings, inventoryReports, warehouses,
                suppliers, systemGoods, feeTypeMappings);
    }

    /**
     * 提取海外仓SKU列表
     */
    private List<String> extractOverseasSkus(List<StorageBillRentWide> records) {
        return records.stream()
                .map(StorageBillRentWide::getOverseasSku)
                .filter(sku -> sku != null && !sku.trim().isEmpty())
                .distinct()
                .collect(Collectors.toList());
    }

    /**
     * 提取仓库名称列表
     */
    private List<String> extractWarehouseNames(List<StorageBillRentWide> records) {
        return records.stream()
                .map(StorageBillRentWide::getWarehouseName)
                .filter(name -> name != null && !name.trim().isEmpty())
                .distinct()
                .collect(Collectors.toList());
    }

    /**
     * 提取计费日期列表
     */
    private List<String> extractBillingDates(List<StorageBillRentWide> records) {
        return records.stream()
                .map(StorageBillRentWide::getBillingDate)
                .filter(Objects::nonNull)
                .map(date -> DateUtil.format(date, "yyyy-MM-dd"))
                .distinct()
                .collect(Collectors.toList());
    }

    /**
     * 从SKU映射中提取Item列表
     */
    private List<String> extractItemsFromMappings(List<BaseOverseasSku> mappings) {
        return mappings.stream()
                .map(BaseOverseasSku::getItem)
                .filter(item -> item != null && !item.trim().isEmpty())
                .distinct()
                .collect(Collectors.toList());
    }

    /**
     * 构建仓库代码和海外仓SKU的组合列表
     */
    private List<WarehouseOverseasSkuPair> buildWarehouseOverseasSkuPairs(List<BaseWarehouseDailyInventory> records) {
        return records.stream()
                .filter(record -> StringUtils.isNotBlank(record.getWarehouseCode()) && StringUtils.isNotBlank(record.getSku()))
                .map(record -> new WarehouseOverseasSkuPair(record.getWarehouseCode(), record.getSku()))
                .distinct()
                .collect(Collectors.toList());
    }

    /**
     * 从仓库信息中提取服务商代码列表
     */
    private List<String> extractSpCodesFromWarehouses(List<BaseWarehouse> warehouses) {
        return warehouses.stream()
                .map(BaseWarehouse::getWarehouseService)
                .filter(spCode -> spCode != null && !spCode.trim().isEmpty())
                .distinct()
                .collect(Collectors.toList());
    }

    /**
     * 从库存记录中提取SKU列表
     */
    private List<String> extractSkusFromInventory(List<BaseWarehouseDailyInventory> records) {
        return records.stream()
                .map(BaseWarehouseDailyInventory::getSku)
                .filter(sku -> sku != null && !sku.trim().isEmpty())
                .distinct()
                .collect(Collectors.toList());
    }

    /**
     * 从库存记录中提取仓库代码列表
     */
    private List<String> extractWarehouseCodesFromInventory(List<BaseWarehouseDailyInventory> records) {
        return records.stream()
                .map(BaseWarehouseDailyInventory::getWarehouseCode)
                .filter(code -> code != null && !code.trim().isEmpty())
                .distinct()
                .collect(Collectors.toList());
    }

    /**
     * 查询日期范围内的库龄报表数据
     */
    private List<InventoryAgeDailyReport> queryInventoryReportsForDateRange(List<String> billingDates,
                                                                            List<String> warehouseNames,
                                                                            List<String> items) {
        List<InventoryAgeDailyReport> allReports = new ArrayList<>();

        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");

        for (String billingDateStr : billingDates) {
            try {
                LocalDate billingDate = LocalDate.parse(billingDateStr, formatter);
                List<InventoryAgeDailyReport> reports = rentDimensionQueryService.batchQueryInventoryAgeReports(
                        billingDate, warehouseNames, items);
                allReports.addAll(reports);
            } catch (Exception e) {
                log.warn("查询库龄报表失败: billingDate={}, error={}", billingDateStr, e.getMessage());
                // 继续处理其他日期
            }
        }

        return allReports;
    }

    private Map<String, FeeAccrualFeeMapping> buildStorageFeeMappings(List<BaseWarehouse> warehouses,
                                                                      Collection<String> targetWarehouseIdentifiers) {
        if (CollectionUtils.isEmpty(warehouses) || CollectionUtils.isEmpty(targetWarehouseIdentifiers)) {
            return Collections.emptyMap();
        }

        Set<String> identifiers = targetWarehouseIdentifiers.stream()
                .filter(StringUtils::isNotBlank)
                .collect(Collectors.toSet());
        if (identifiers.isEmpty()) {
            return Collections.emptyMap();
        }

        List<String> spCodes = warehouses.stream()
                .filter(Objects::nonNull)
                .filter(warehouse -> matchesWarehouseIdentifier(warehouse, identifiers))
                .map(BaseWarehouse::getWarehouseService)
                .filter(StringUtils::isNotBlank)
                .distinct()
                .collect(Collectors.toList());

        if (CollectionUtils.isEmpty(spCodes)) {
            return Collections.emptyMap();
        }

        List<FeeAccrualFeeMapping> feeMappings = feeMappingService.getListBySpCode(spCodes);
        if (CollectionUtils.isEmpty(feeMappings)) {
            return Collections.emptyMap();
        }

        return feeMappings.stream()
                .filter(mapping -> STORAGE_FEE_BSQ_CODE.equals(mapping.getBsqFeeCode()))
                .collect(Collectors.toMap(
                        FeeAccrualFeeMapping::getSpCode,
                        mapping -> mapping,
                        (existing, replacement) -> existing));
    }

    private boolean matchesWarehouseIdentifier(BaseWarehouse warehouse, Set<String> identifiers) {
        if (warehouse == null || identifiers.isEmpty()) {
            return false;
        }
        return identifiers.contains(warehouse.getWarehouseCode())
                || identifiers.contains(warehouse.getWarehouseDesc());
    }
}
