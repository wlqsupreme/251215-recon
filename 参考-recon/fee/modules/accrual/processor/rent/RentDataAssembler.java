package org.bsq.tms.fee.modules.accrual.processor.rent;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.bsq.tms.fee.modules.accrual.domain.entity.FeeAccrualFeeMapping;
import org.bsq.tms.fee.modules.base.domain.entity.BaseOverseasSku;
import org.bsq.tms.fee.modules.base.domain.entity.BaseWarehouse;
import org.bsq.tms.fee.modules.base.domain.entity.BaseSupplier;
import org.bsq.tms.fee.modules.base.domain.entity.BaseBestqiSupplier;
import org.bsq.tms.fee.modules.base.domain.entity.BaseSystemGoods;
import org.bsq.tms.fee.modules.base.domain.entity.BaseWarehouseDailyInventory;
import org.bsq.tms.fee.modules.inventoryage.domain.entity.InventoryAgeDailyReport;
import org.bsq.tms.fee.modules.storage.domain.entity.StorageBillRentWide;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 仓租数据组装器
 * 负责将主表数据与各维表数据进行组装
 *
 * <p>组装策略：
 * <ul>
 *   <li>将各维表数据构建为Map，提高匹配效率</li>
 *   <li>遍历主表数据，根据关联字段匹配维表数据</li>
 *   <li>组装成统一的Map结构供后续处理</li>
 * </ul>
 *
 * @author system
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RentDataAssembler {

    /**
     * 组装自营仓/配件场景数据
     *
     * @param mainRecords      主表数据列表
     * @param skuMappings      海外仓SKU映射数据
     * @param inventoryReports 库龄日报数据
     * @param warehouses       仓库数据
     * @param suppliers        服务商数据
     * @param systemGoods      商品数据
     * @return 组装后的数据列表
     */
    public List<Map<String, Object>> assembleSelfOperatedData(
            List<StorageBillRentWide> mainRecords,
            List<BaseOverseasSku> skuMappings,
            List<InventoryAgeDailyReport> inventoryReports,
            List<BaseWarehouse> warehouses,
            List<BaseSupplier> suppliers,
            List<BaseSystemGoods> systemGoods,
            Map<String, FeeAccrualFeeMapping> feeMappingMap) {

        log.info("开始组装自营仓/配件数据: mainRecords={}, skuMappings={}, inventoryReports={}",
                mainRecords.size(), skuMappings.size(), inventoryReports.size());

        // 构建关联数据Map
        Map<String, BaseOverseasSku> skuMappingMap = buildSkuMappingMap(skuMappings);
        Map<String, List<InventoryAgeDailyReport>> inventoryReportMap = buildInventoryReportMap(inventoryReports);
        Map<String, BaseWarehouse> warehouseMap = buildWarehouseMap(warehouses);
        Map<String, BaseSupplier> supplierMap = buildSupplierMap(suppliers);
        Map<String, BaseSystemGoods> systemGoodsMap = buildSystemGoodsMap(systemGoods);

        List<Map<String, Object>> assembledData = new ArrayList<>();

        // 组装数据
        for (StorageBillRentWide mainRecord : mainRecords) {
            try {
                List<Map<String, Object>> recordData = assembleSingleSelfOperatedRecord(
                        mainRecord, skuMappingMap, inventoryReportMap, warehouseMap,
                        supplierMap, systemGoodsMap, feeMappingMap);
                assembledData.addAll(recordData);
            } catch (Exception e) {
                log.warn("组装单条自营仓数据失败: id={}, error={}", mainRecord.getId(), e.getMessage());
                // 继续处理其他数据
            }
        }

        log.info("自营仓/配件数据组装完成: assembledCount={}", assembledData.size());
        return assembledData;
    }

    /**
     * 组装非自营仓场景数据
     *
     * @param mainRecords     主表数据列表
     * @param skuMappings     海外仓SKU映射数据
     * @param warehouses      仓库数据
     * @param suppliers       服务商数据
     * @param systemGoods     商品数据
     * @return 组装后的数据列表
     */
    public List<Map<String, Object>> assembleNonSelfOperatedData(
            List<BaseWarehouseDailyInventory> mainRecords,
            List<BaseOverseasSku> skuMappings,
            List<InventoryAgeDailyReport> inventoryReports,
            List<BaseWarehouse> warehouses,
            List<BaseSupplier> suppliers,
            List<BaseSystemGoods> systemGoods,
            Map<String, FeeAccrualFeeMapping> feeMappingMap) {

        log.info("开始组装非自营仓数据: mainRecords={}, skuMappings={}",
                mainRecords.size(), skuMappings.size());

        // 构建关联数据Map
        Map<String, BaseOverseasSku> skuMappingMap = buildSkuMappingMap(skuMappings);
        Map<String, List<InventoryAgeDailyReport>> inventoryReportMap = buildInventoryReportMap(inventoryReports);
        Map<String, BaseWarehouse> warehouseMap = buildWarehouseMap(warehouses);
        Map<String, BaseSupplier> supplierMap = buildSupplierMap(suppliers);
        Map<String, BaseSystemGoods> systemGoodsMap = buildSystemGoodsMap(systemGoods);

        List<Map<String, Object>> assembledData = new ArrayList<>();

        // 组装数据
        for (BaseWarehouseDailyInventory mainRecord : mainRecords) {
            try {
                List<Map<String, Object>> recordData = assembleSingleNonSelfOperatedRecord(
                        mainRecord, skuMappingMap, inventoryReportMap, warehouseMap,
                        supplierMap, systemGoodsMap, feeMappingMap);
                assembledData.addAll(recordData);
            } catch (Exception e) {
                log.warn("组装单条非自营仓数据失败: id={}, error={}", mainRecord.getId(), e.getMessage());
                // 继续处理其他数据
            }
        }

        log.info("非自营仓数据组装完成: assembledCount={}", assembledData.size());
        return assembledData;
    }

    /**
     * 组装单条自营仓记录
     */
    private List<Map<String, Object>> assembleSingleSelfOperatedRecord(
            StorageBillRentWide mainRecord,
            Map<String, BaseOverseasSku> skuMappingMap,
            Map<String, List<InventoryAgeDailyReport>> inventoryReportMap,
            Map<String, BaseWarehouse> warehouseMap,
            Map<String, BaseSupplier> supplierMap,
            Map<String, BaseSystemGoods> systemGoodsMap,
            Map<String, FeeAccrualFeeMapping> feeMappingMap) {

        List<Map<String, Object>> recordDataList = new ArrayList<>();

        // 获取SKU映射（使用warehouse_name作为warehouse_code）
        String skuMappingKey = buildSkuMappingKey(mainRecord.getWarehouseName(), mainRecord.getOverseasSku());
        BaseOverseasSku skuMapping = skuMappingMap.get(skuMappingKey);

        String format = DateUtil.format(mainRecord.getBillingDate(), "yyyy-MM-dd");
        // 获取库龄报表数据
        String inventoryKey = buildInventoryReportKey(format,
                mainRecord.getWarehouseName(), skuMapping != null ? skuMapping.getItem() : null);
        List<InventoryAgeDailyReport> inventoryReports = inventoryReportMap.get(inventoryKey);

        if (inventoryReports != null && !inventoryReports.isEmpty()) {
            // 有库龄数据，为每个渠道创建一条记录
            int channelCount = 0;
            Map<String, List<InventoryAgeDailyReport>> channelReports = inventoryReports.stream().collect(Collectors.groupingBy(InventoryAgeDailyReport::getChannel));
            for (Map.Entry<String, List<InventoryAgeDailyReport>> entry : channelReports.entrySet()) {
                List<InventoryAgeDailyReport> channelInventoryReports = entry.getValue();
                if (CollUtil.isEmpty(channelInventoryReports)) {
                    continue;
                }
                Integer qtySum = channelInventoryReports.stream().map(InventoryAgeDailyReport::getQty).filter(qty -> Objects.nonNull(qty) && qty > 0).reduce(Integer::sum).orElse(0);
                InventoryAgeDailyReport inventoryReport = channelInventoryReports.get(0);
                Map<String, Object> recordData = buildBaseRecordData(mainRecord);
                fillSkuMappingData(recordData, skuMapping);
                fillInventoryReportData(recordData, inventoryReport, qtySum);
                fillWarehouseData(recordData, warehouseMap.get(mainRecord.getWarehouseName()));
                fillSupplierData(recordData, supplierMap);
                fillSystemGoodsData(recordData, systemGoodsMap, skuMapping != null ? skuMapping.getItem() : null);
                fillFeeTypeLevels(recordData, feeMappingMap);
                if (channelCount == 0) {
                    recordData.put("quantity", mainRecord.getQuantity());
                }
                recordDataList.add(recordData);
                channelCount++;
            }
        } else {
            // 无库龄数据，创建单条记录（配件场景）
            Map<String, Object> recordData = buildBaseRecordData(mainRecord);
            recordData.put("quantity", mainRecord.getQuantity());
            fillSkuMappingData(recordData, skuMapping);
            fillWarehouseData(recordData, warehouseMap.get(mainRecord.getWarehouseName()));
            fillSupplierData(recordData, supplierMap);
            fillSystemGoodsData(recordData, systemGoodsMap, skuMapping != null ? skuMapping.getItem() : null);
            fillFeeTypeLevels(recordData, feeMappingMap);
            recordDataList.add(recordData);
        }

        return recordDataList;
    }

    /**
     * 组装单条非自营仓记录
     */
    private List<Map<String, Object>> assembleSingleNonSelfOperatedRecord(
            BaseWarehouseDailyInventory mainRecord,
            Map<String, BaseOverseasSku> skuMappingMap,
            Map<String, List<InventoryAgeDailyReport>> inventoryReportMap,
            Map<String, BaseWarehouse> warehouseMap,
            Map<String, BaseSupplier> supplierMap,
            Map<String, BaseSystemGoods> systemGoodsMap,
            Map<String, FeeAccrualFeeMapping> feeMappingMap) {

        List<Map<String, Object>> recordDataList = new ArrayList<>();
        Map<String, Object> recordData = buildBaseRecordData(mainRecord);

        // 获取SKU映射（通过warehouse_code + sku字段作为overseas_sku）
        String skuMappingKey = buildSkuMappingKey(mainRecord.getWarehouseCode(), mainRecord.getOverseasWarehouseSku());
        BaseOverseasSku skuMapping = skuMappingMap.get(skuMappingKey);
        fillSkuMappingData(recordData, skuMapping);

        fillWarehouseData(recordData, warehouseMap.get(mainRecord.getWarehouseCode()));
        fillSupplierData(recordData, supplierMap);
        fillSystemGoodsData(recordData, systemGoodsMap, mainRecord.getSku());
        fillFeeTypeLevels(recordData, feeMappingMap);

        String billingDate = mainRecord.getSyncDate() != null ? mainRecord.getSyncDate().toString() : "";

        String inventoryKey = buildInventoryReportKey(billingDate, "AUSLAX01", mainRecord.getSku());
        List<InventoryAgeDailyReport> reports = inventoryReportMap.get(inventoryKey);

        if (reports != null && !reports.isEmpty()) {
            Map<String, List<InventoryAgeDailyReport>> channelReports = reports.stream()
                    .collect(Collectors.groupingBy(InventoryAgeDailyReport::getChannel));
            int channelCount = 0;
            for (Map.Entry<String, List<InventoryAgeDailyReport>> entry : channelReports.entrySet()) {
                List<InventoryAgeDailyReport> channelInventoryReports = entry.getValue();
                if (CollUtil.isEmpty(channelInventoryReports)) {
                    continue;
                }
                Integer qtySum = channelInventoryReports.stream()
                        .map(InventoryAgeDailyReport::getQty)
                        .filter(qty -> Objects.nonNull(qty) && qty > 0)
                        .reduce(Integer::sum)
                        .orElse(0);

                InventoryAgeDailyReport inventoryReport = channelInventoryReports.get(0);
                Map<String, Object> channelRecordData = new HashMap<>(recordData);
                fillInventoryReportData(channelRecordData, inventoryReport, qtySum);
                if (channelCount == 0) {
                    channelRecordData.put("quantity", mainRecord.getInventoryQty());
                }
                recordDataList.add(channelRecordData);
                channelCount++;
            }
        } else {
            recordDataList.add(recordData);
        }

        return recordDataList;
    }

    /**
     * 构建SKU映射Map（使用warehouse_code + overseas_sku作为key）
     */
    private Map<String, BaseOverseasSku> buildSkuMappingMap(List<BaseOverseasSku> skuMappings) {
        return skuMappings.stream()
                .collect(Collectors.toMap(
                        mapping -> buildSkuMappingKey(mapping.getWarehouseCode(), mapping.getOverseasSku()),
                        mapping -> mapping,
                        (existing, replacement) -> existing));
    }

    /**
     * 构建SKU映射的组合键
     */
    private String buildSkuMappingKey(String warehouseCode, String overseasSku) {
        return StringUtils.defaultString(warehouseCode) + "|" + StringUtils.defaultString(overseasSku);
    }

    /**
     * 构建库龄报表Map
     */
    private Map<String, List<InventoryAgeDailyReport>> buildInventoryReportMap(List<InventoryAgeDailyReport> inventoryReports) {
        return inventoryReports.stream()
                .collect(Collectors.groupingBy(report ->
                        buildInventoryReportKey(
                                DateUtil.formatDate(report.getSnapshotDate()),
                                report.getWarehouseName(),
                                report.getSku())));
    }

    /**
     * 构建仓库Map
     */
    private Map<String, BaseWarehouse> buildWarehouseMap(List<BaseWarehouse> warehouses) {
        return warehouses.stream()
                .collect(Collectors.toMap(
                        BaseWarehouse::getWarehouseCode,
                        warehouse -> warehouse,
                        (existing, replacement) -> existing));
    }

    /**
     * 构建服务商Map
     */
    private Map<String, BaseSupplier> buildSupplierMap(List<BaseSupplier> suppliers) {
        return suppliers.stream()
                .collect(Collectors.toMap(
                        BaseSupplier::getSpCode,
                        supplier -> supplier,
                        (existing, replacement) -> existing));
    }

    /**
     * 构建倍思奇服务商Map
     */
    private Map<Long, BaseBestqiSupplier> buildBestqiSupplierMap(List<BaseBestqiSupplier> bestqiSuppliers) {
        return bestqiSuppliers.stream()
                .collect(Collectors.toMap(
                        BaseBestqiSupplier::getId,
                        supplier -> supplier,
                        (existing, replacement) -> existing));
    }

    /**
     * 构建商品Map
     */
    private Map<String, BaseSystemGoods> buildSystemGoodsMap(List<BaseSystemGoods> systemGoods) {
        return systemGoods.stream()
                .collect(Collectors.toMap(
                        BaseSystemGoods::getSku,
                        goods -> goods,
                        (existing, replacement) -> existing));
    }

    /**
     * 构建库龄报表关联键
     */
    private String buildInventoryReportKey(String billingDate, String warehouseName, String sku) {
        return String.format("%s_%s_%s",
                StringUtils.defaultString(billingDate, ""),
                StringUtils.defaultString(warehouseName, ""),
                StringUtils.defaultString(sku, ""));
    }

    /**
     * 构建基础记录数据
     */
    private Map<String, Object> buildBaseRecordData(Object mainRecord) {
        Map<String, Object> recordData = new HashMap<>();

        if (mainRecord instanceof StorageBillRentWide) {
            StorageBillRentWide record = (StorageBillRentWide) mainRecord;
            recordData.put("id", record.getId());
            recordData.put("billing_date", record.getBillingDate());
            recordData.put("warehouse_code", record.getWarehouseName());
            recordData.put("inbound_order_no", record.getInboundOrderNo());
            recordData.put("overseas_sku", record.getOverseasSku());
            recordData.put("storage_age_days", record.getStorageAgeDays());
            recordData.put("length_cm", record.getLengthCm());
            recordData.put("age", record.getStorageAgeDays());
            recordData.put("width_cm", record.getWidthCm());
            recordData.put("height_cm", record.getHeightCm());
            recordData.put("single_volume_m3", record.getSingleVolumeM3());
            recordData.put("total_volume_m3", record.getTotalVolumeM3());
            recordData.put("storage_rent_fee", record.getStorageRentFee());
            recordData.put("currency", record.getCurrency());
        } else if (mainRecord instanceof BaseWarehouseDailyInventory) {
            BaseWarehouseDailyInventory record = (BaseWarehouseDailyInventory) mainRecord;
            recordData.put("id", record.getId());
            recordData.put("billing_date", record.getSyncDate());
            recordData.put("warehouse_code", record.getWarehouseCode());
            recordData.put("warehouse_name", record.getWarehouseName());
            recordData.put("inventory_qty", record.getInventoryQty());
            recordData.put("gross_weight", record.getGrossWeight());
            recordData.put("volume", record.getVolume());
            recordData.put("length", record.getLength());
            recordData.put("width", record.getWidth());
            recordData.put("height", record.getHeight());
            recordData.put("overseas_warehouse_sku", record.getOverseasWarehouseSku());
            recordData.put("is_defective", record.getIsDefective());
            recordData.put("inventory_age", record.getInventoryAge());
            recordData.put("channel", record.getChannel());
        }

        return recordData;
    }

    /**
     * 填充SKU映射数据
     */
    private void fillSkuMappingData(Map<String, Object> recordData, BaseOverseasSku skuMapping) {
        if (skuMapping != null) {
            recordData.put("item", skuMapping.getItem());
        }
    }

    /**
     * 填充库龄报表数据
     */
    private void fillInventoryReportData(Map<String, Object> recordData, InventoryAgeDailyReport inventoryReport, Integer qtySum) {
        if (inventoryReport != null) {
            recordData.put("channel", inventoryReport.getChannel());
            recordData.put("channel_name", inventoryReport.getChannelName());
            recordData.put("channel_qty", qtySum);
            recordData.put("volume", inventoryReport.getVolume());
            recordData.put("snapshot_date", inventoryReport.getSnapshotDate());
        }
    }

    /**
     * 填充仓库数据
     */
    private void fillWarehouseData(Map<String, Object> recordData, BaseWarehouse warehouse) {
        if (warehouse != null) {
            recordData.put("warehouse_code", warehouse.getWarehouseCode());
            recordData.put("warehouse_desc", warehouse.getWarehouseDesc());
            recordData.put("bestqi_supplier_name", warehouse.getBestqiSupplierName());
            recordData.put("pay_company_name", warehouse.getPayCompanyName());
            recordData.put("country_code", warehouse.getCountryCode());
            recordData.put("warehouse_service", warehouse.getWarehouseService());
        }
    }

    /**
     * 填充服务商数据
     */
    private void fillSupplierData(Map<String, Object> recordData,
                                  Map<String, BaseSupplier> supplierMap) {
        BaseWarehouse warehouse = (BaseWarehouse) recordData.get("warehouse");
        if (warehouse != null && StringUtils.isNotBlank(warehouse.getWarehouseService())) {
            BaseSupplier supplier = supplierMap.get(warehouse.getWarehouseService());
            if (supplier != null) {
                recordData.put("service_provider_name", supplier.getSpName());
                recordData.put("service_provider_code", supplier.getSpCode());
            }
        }
    }

    /**
     * 填充商品数据
     */
    private void fillSystemGoodsData(Map<String, Object> recordData,
                                     Map<String, BaseSystemGoods> systemGoodsMap,
                                     String item) {
        if (StringUtils.isNotBlank(item)) {
            BaseSystemGoods systemGoods = systemGoodsMap.get(item);
            if (systemGoods != null) {
                recordData.put("product_line", systemGoods.getProductLine());
                recordData.put("category_lv1", systemGoods.getBigType());
                recordData.put("category_lv3", systemGoods.getSmallType());
                recordData.put("model_code", systemGoods.getOldSku());
            }
        }
    }

    private void fillFeeTypeLevels(Map<String, Object> recordData,
                                   Map<String, FeeAccrualFeeMapping> feeMappingMap) {
        if (feeMappingMap == null || feeMappingMap.isEmpty()) {
            return;
        }

        Object warehouseService = recordData.get("warehouse_service");
        if (warehouseService == null) {
            return;
        }

        FeeAccrualFeeMapping mapping = feeMappingMap.get(warehouseService.toString());
        if (mapping == null) {
            return;
        }

        recordData.put("fee_type_level1", mapping.getChargeItem());
        recordData.put("fee_type_level2", mapping.getFeeType());
        recordData.put("fee_type_level3", mapping.getFeeName());
    }
}
