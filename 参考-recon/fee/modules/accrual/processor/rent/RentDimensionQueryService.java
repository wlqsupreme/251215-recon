package org.bsq.tms.fee.modules.accrual.processor.rent;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.bsq.tms.fee.common.enums.ArchiveStatusEnum;
import org.bsq.tms.fee.modules.base.domain.entity.BaseOverseasSku;
import org.bsq.tms.fee.modules.base.domain.entity.BaseSupplier;
import org.bsq.tms.fee.modules.base.domain.entity.BaseWarehouse;
import org.bsq.tms.fee.modules.base.domain.entity.BaseWarehouseDailyInventory;
import org.bsq.tms.fee.modules.base.domain.entity.BaseSystemGoods;
import org.bsq.tms.fee.modules.base.domain.entity.BaseBestqiSupplier;
import org.bsq.tms.fee.modules.base.domain.vo.WarehouseOverseasSkuPair;
import org.bsq.tms.fee.modules.base.service.IBaseOverseaSkuService;
import org.bsq.tms.fee.modules.base.mapper.BaseOverseaSkuMapper;
import org.bsq.tms.fee.modules.base.service.IBaseWarehouseDailyInventoryService;
import org.bsq.tms.fee.modules.base.service.IBaseWarehouseService;
import org.bsq.tms.fee.modules.base.service.IBaseSupplierService;
import org.bsq.tms.fee.modules.base.service.IBaseSystemGoodsService;
import org.bsq.tms.fee.modules.base.service.IBaseBestqiSupplierService;
import org.bsq.tms.fee.modules.base.service.IBaseImsWarehouseService;
import org.bsq.tms.fee.modules.inventoryage.domain.entity.InventoryAgeDailyReport;
import org.bsq.tms.fee.modules.inventoryage.service.IInventoryAgeDailyReportService;
import org.bsq.tms.fee.modules.storage.domain.entity.StorageBillRentWide;
import org.bsq.tms.fee.modules.base.domain.entity.BaseImsWarehouse;
import org.bsq.tms.fee.modules.storage.service.StorageBillRentWideService;
import org.bsq.tms.fee.job.dto.JobConditionParam;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 仓租维表查询服务
 * 负责各维表的批量查询，支持分批处理
 *
 * <p>查询策略：
 * <ul>
 *   <li>按批次大小分批查询，避免SQL过长</li>
 *   <li>查询失败时记录日志但不中断整体流程</li>
 *   <li>返回空列表而不是null，便于后续处理</li>
 * </ul>
 *
 * @author system
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RentDimensionQueryService {

    /**
     * 批处理大小常量
     */
    private static final int BATCH_SIZE = 500;

    private final StorageBillRentWideService storageBillRentWideService;
    private final IBaseWarehouseDailyInventoryService warehouseDailyInventoryService;
    private final IBaseOverseaSkuService baseOverseaSkuService;
    private final BaseOverseaSkuMapper baseOverseaSkuMapper;
    private final IInventoryAgeDailyReportService inventoryAgeDailyReportService;
    private final IBaseImsWarehouseService baseImsWarehouseService;
    private final IBaseWarehouseService baseWarehouseService;
    private final IBaseSupplierService baseSupplierService;
    private final IBaseBestqiSupplierService baseBestqiSupplierService;
    private final IBaseSystemGoodsService baseSystemGoodsService;

    /**
     * 查询仓租主表数据
     *
     * @param startDate     开始日期
     * @param endDate       结束日期
     * @param warehouseCode 仓库代码（可选）
     * @return 主表数据列表
     */
    public List<StorageBillRentWide> queryStorageBillRentWideMainData(LocalDate startDate, LocalDate endDate, String warehouseCode) {
        return queryStorageBillRentWideMainData(startDate, endDate, warehouseCode, null);
    }

    /**
     * 查询仓租主表数据（支持条件参数）
     *
     * @param startDate     开始日期
     * @param endDate       结束日期
     * @param warehouseCode 仓库代码（可选）
     * @param conditionParam 条件参数（可选，包含ids、发票号等）
     * @return 主表数据列表
     */
    public List<StorageBillRentWide> queryStorageBillRentWideMainData(LocalDate startDate, LocalDate endDate, 
                                                                        String warehouseCode, 
                                                                        JobConditionParam conditionParam) {
        try {
            log.info("查询仓租主表数据: startDate={}, endDate={}, warehouseCode={}, conditionParam={}",
                    startDate, endDate, warehouseCode, conditionParam != null);

            LambdaQueryWrapper<StorageBillRentWide> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper
                    .eq(StorageBillRentWide::getArchiveStatus, ArchiveStatusEnum.NORMAL.getCode())
                    .gt(StorageBillRentWide::getStorageRentFee, BigDecimal.ZERO)
                    .apply("DATE_FORMAT(billing_date, '%Y-%m-%d') >= {0} and DATE_FORMAT(billing_date, '%Y-%m-%d') <= {1}"
                            , startDate, endDate);

            if (StringUtils.isNotBlank(warehouseCode)) {
                queryWrapper.eq(StorageBillRentWide::getWarehouseName, warehouseCode);
            }

            // 应用条件参数
            if (conditionParam != null) {
                if (CollectionUtils.isNotEmpty(conditionParam.getIds())) {
                    queryWrapper.in(StorageBillRentWide::getId, conditionParam.getIds());
                }
                if (CollectionUtils.isNotEmpty(conditionParam.getInvoiceNos())) {
                    queryWrapper.in(StorageBillRentWide::getInvoiceNo, conditionParam.getInvoiceNos());
                }
            }

            List<StorageBillRentWide> result = storageBillRentWideService.list(queryWrapper);

            // 将仓库名称从overseas_code映射为warehouse_code
            Map<String, BaseImsWarehouse> imsWarehouseMap = buildImsWarehouseMap(result);
            result.forEach(item -> {
                BaseImsWarehouse matched = imsWarehouseMap.get(item.getWarehouseName());
                if (matched != null && StringUtils.isNotBlank(matched.getWarehouseCode())) {
                    item.setWarehouseName(matched.getWarehouseCode());
                }
            });

            log.info("仓租主表数据查询完成: recordCount={}", result.size());
            return result;
        } catch (Exception e) {
            log.error("查询仓租主表数据失败", e);
            return Collections.emptyList();
        }
    }

    /**
     * 构建海外仓编码到IMS仓库映射表（取最新有效记录）
     */
    private Map<String, BaseImsWarehouse> buildImsWarehouseMap(List<StorageBillRentWide> records) {
        if (CollectionUtils.isEmpty(records)) {
            return Collections.emptyMap();
        }

        Set<String> overseasCodes = records.stream()
                .map(StorageBillRentWide::getWarehouseName)
                .filter(StringUtils::isNotBlank)
                .collect(Collectors.toSet());

        return baseImsWarehouseService.batchGetLatestActiveByOverseasCodes(overseasCodes);
    }

    /**
     * 查询WMS库存主表数据
     *
     * @param startDate     开始日期
     * @param endDate       结束日期
     * @param warehouseCode 仓库代码（可选）
     * @return 主表数据列表
     */
    public List<BaseWarehouseDailyInventory> queryWarehouseDailyInventoryMainData(LocalDate startDate,
                                                                                  LocalDate endDate,
                                                                                  String warehouseCode) {
        try {
            log.info("查询WMS库存主表数据: startDate={}, endDate={}, warehouseCode={}",
                    startDate, endDate, warehouseCode);

            LambdaQueryWrapper<BaseWarehouseDailyInventory> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.between(BaseWarehouseDailyInventory::getSyncDate, startDate, endDate)
                    .eq(BaseWarehouseDailyInventory::getIsDeleted, 0);

            if (StringUtils.isNotBlank(warehouseCode)) {
                queryWrapper.eq(BaseWarehouseDailyInventory::getWarehouseCode, warehouseCode);
            }

            List<BaseWarehouseDailyInventory> result = warehouseDailyInventoryService.list(queryWrapper);

            // 填充缺失的长宽高/毛重字段（全部为0或null，允许混合0/null）
            fillZeroField(result);

            log.info("WMS库存主表数据查询完成: recordCount={}", result.size());
            return result;
        } catch (Exception e) {
            log.error("查询WMS库存主表数据失败", e);
            return Collections.emptyList();
        }
    }

    /**
     * 填充缺失的长宽高/毛重字段（全部为0或null，允许混合0/null）
     *
     * @param result 数据列表
     */
    private void fillZeroField(List<BaseWarehouseDailyInventory> result) {
        // 补全缺失的长宽高/毛重（全部为0或null，允许混合0/null）
        if (CollectionUtils.isEmpty(result)) {
            return;
        }
        Set<String> skusToFill = result.stream()
                .filter(this::needFillDimensions)
                .map(BaseWarehouseDailyInventory::getSku)
                .filter(StringUtils::isNotBlank)
                .collect(Collectors.toSet());

        if (CollectionUtils.isNotEmpty(skusToFill)) {
            Map<String, BaseSystemGoods> goodsMap = batchQuerySystemGoods(new ArrayList<>(skusToFill))
                    .stream()
                    .filter(item -> StringUtils.isNotBlank(item.getSku()))
                    .collect(Collectors.toMap(BaseSystemGoods::getSku, item -> item, (a, b) -> a));

            result.forEach(record -> {
                if (!needFillDimensions(record)) {
                    return;
                }
                BaseSystemGoods goods = goodsMap.get(record.getSku());
                if (goods == null) {
                    return;
                }
                if (notNullOrZero(goods.getInnerBoxLong())) {
                    record.setLength(goods.getInnerBoxLong());
                }
                if (notNullOrZero(goods.getInnerBoxWide())) {
                    record.setWidth(goods.getInnerBoxWide());
                }
                if (notNullOrZero(goods.getInnerBoxHeight())) {
                    record.setHeight(goods.getInnerBoxHeight());
                }
                if (notNullOrZero(goods.getWeight())) {
                    record.setGrossWeight(goods.getWeight());
                }
            });
        }
    }

    /**
     * 批量查询海外仓SKU映射（通过仓库代码和海外仓SKU）
     *
     * @param overseasSkus 海外仓SKU列表
     * @return 海外仓SKU列表
     */
    public List<BaseOverseasSku> batchQuerySkuMappingsByWarehouseAndOverseasSkus(List<String> overseasSkus) {
        if (CollectionUtils.isEmpty(overseasSkus)) {
            return Collections.emptyList();
        }

        try {
            List<String> skuList = overseasSkus.stream()
                    .filter(StringUtils::isNotBlank).distinct().collect(Collectors.toList());
            List<BaseOverseasSku> allResults = baseOverseaSkuMapper.selectByWarehouseCodeAndOverseasSkus(skuList);

            log.info("海外仓SKU映射查询完成: totalResults={}", allResults.size());
            return allResults;
        } catch (Exception e) {
            log.error("批量查询海外仓SKU映射失败", e);
            return Collections.emptyList();
        }
    }

    /**
     * 批量查询海外仓SKU映射（通过仓库代码和海外仓SKU组合）
     *
     * @param warehouseOverseasSkuPairs 仓库代码和海外仓SKU的组合列表
     * @return 海外仓SKU列表
     */
    public List<BaseOverseasSku> batchQuerySkuMappingsByWarehouseOverseasSkuPairs(List<WarehouseOverseasSkuPair> warehouseOverseasSkuPairs) {
        if (CollectionUtils.isEmpty(warehouseOverseasSkuPairs)) {
            return Collections.emptyList();
        }

        try {
            log.info("批量查询SKU映射（通过仓库代码和海外仓SKU组合）: pairCount={}", warehouseOverseasSkuPairs.size());

            // 去重并过滤空值
            Set<WarehouseOverseasSkuPair> uniquePairs = warehouseOverseasSkuPairs.stream()
                    .filter(pair -> StringUtils.isNotBlank(pair.getWarehouseCode()) && StringUtils.isNotBlank(pair.getOverseasSku()))
                    .collect(Collectors.toSet());

            List<BaseOverseasSku> allResults = new ArrayList<>();

            // 分批查询
            List<WarehouseOverseasSkuPair> pairList = new ArrayList<>(uniquePairs);
            for (int i = 0; i < pairList.size(); i += BATCH_SIZE) {
                int endIndex = Math.min(i + BATCH_SIZE, pairList.size());
                List<WarehouseOverseasSkuPair> batchPairs = pairList.subList(i, endIndex);

                try {
                    List<BaseOverseasSku> batchResults = baseOverseaSkuMapper.selectByWarehouseOverseasSkuPairs(batchPairs);
                    allResults.addAll(batchResults);
                    log.debug("批次查询SKU映射完成: batchSize={}, resultCount={}", batchPairs.size(), batchResults.size());
                } catch (Exception e) {
                    log.warn("批次查询SKU映射失败: batchSize={}, error={}", batchPairs.size(), e.getMessage());
                    // 继续处理下一批
                }
            }

            log.info("SKU映射查询完成: totalResults={}", allResults.size());
            return allResults;
        } catch (Exception e) {
            log.error("批量查询SKU映射失败", e);
            return Collections.emptyList();
        }
    }

    /**
     * 批量查询库龄日报数据
     *
     * @param snapshotDate   快照日期
     * @param warehouseNames 仓库名称列表
     * @param items          Item列表
     * @return 库龄日报列表
     */
    public List<InventoryAgeDailyReport> batchQueryInventoryAgeReports(LocalDate snapshotDate,
                                                                       List<String> warehouseNames,
                                                                       List<String> items) {
        if (CollectionUtils.isEmpty(warehouseNames) || CollectionUtils.isEmpty(items)) {
            return Collections.emptyList();
        }

        try {
            log.info("批量查询库龄日报: date={}, warehouseCount={}, itemCount={}",
                    snapshotDate, warehouseNames.size(), items.size());

            LambdaQueryWrapper<InventoryAgeDailyReport> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(InventoryAgeDailyReport::getSnapshotDate, snapshotDate);
            queryWrapper.gt(InventoryAgeDailyReport::getQty, 0);

            if (CollectionUtils.isNotEmpty(warehouseNames)) {
                queryWrapper.in(InventoryAgeDailyReport::getWarehouseName, warehouseNames);
            }

            if (CollectionUtils.isNotEmpty(items)) {
                queryWrapper.in(InventoryAgeDailyReport::getSku, items);
            }

            queryWrapper.orderByAsc(InventoryAgeDailyReport::getWarehouseName,
                    InventoryAgeDailyReport::getSku,
                    InventoryAgeDailyReport::getChannel);

            List<InventoryAgeDailyReport> result = inventoryAgeDailyReportService.list(queryWrapper);

            log.info("库龄日报查询完成: resultCount={}", result.size());
            return result;
        } catch (Exception e) {
            log.error("批量查询库龄日报失败", e);
            return Collections.emptyList();
        }
    }

    /**
     * 批量查询仓库信息
     *
     * @param warehouseCodes 仓库代码列表
     * @return 仓库信息列表
     */
    public List<BaseWarehouse> batchQueryWarehouses(List<String> warehouseCodes) {
        if (CollectionUtils.isEmpty(warehouseCodes)) {
            return Collections.emptyList();
        }

        try {
            log.info("批量查询仓库信息: warehouseCount={}", warehouseCodes.size());

            // 去重并过滤空值
            Set<String> uniqueCodes = warehouseCodes.stream()
                    .filter(StringUtils::isNotBlank)
                    .collect(Collectors.toSet());

            List<BaseWarehouse> allResults = new ArrayList<>();

            // 分批查询
            List<String> codeList = new ArrayList<>(uniqueCodes);
            for (int i = 0; i < codeList.size(); i += BATCH_SIZE) {
                int endIndex = Math.min(i + BATCH_SIZE, codeList.size());
                List<String> batchCodes = codeList.subList(i, endIndex);

                try {
                    LambdaQueryWrapper<BaseWarehouse> queryWrapper = new LambdaQueryWrapper<>();
                    queryWrapper.eq(BaseWarehouse::getIsDeleted, 0)
                            .in(BaseWarehouse::getWarehouseCode, batchCodes);

                    List<BaseWarehouse> batchResults = baseWarehouseService.list(queryWrapper);
                    allResults.addAll(batchResults);
                    log.debug("批次查询仓库信息完成: batchSize={}, resultCount={}", batchCodes.size(), batchResults.size());
                } catch (Exception e) {
                    log.warn("批次查询仓库信息失败: batchSize={}, error={}", batchCodes.size(), e.getMessage());
                    // 继续处理下一批
                }
            }

            log.info("仓库信息查询完成: totalResults={}", allResults.size());
            return allResults;
        } catch (Exception e) {
            log.error("批量查询仓库信息失败", e);
            return Collections.emptyList();
        }
    }

    /**
     * 批量查询服务商信息
     *
     * @param spCodes 服务商代码列表
     * @return 服务商信息列表
     */
    public List<BaseSupplier> batchQuerySuppliers(List<String> spCodes) {
        if (CollectionUtils.isEmpty(spCodes)) {
            return Collections.emptyList();
        }

        try {
            log.info("批量查询服务商信息: supplierCount={}", spCodes.size());

            // 去重并过滤空值
            Set<String> uniqueCodes = spCodes.stream()
                    .filter(StringUtils::isNotBlank)
                    .collect(Collectors.toSet());

            List<BaseSupplier> allResults = new ArrayList<>();

            // 分批查询
            List<String> codeList = new ArrayList<>(uniqueCodes);
            for (int i = 0; i < codeList.size(); i += BATCH_SIZE) {
                int endIndex = Math.min(i + BATCH_SIZE, codeList.size());
                List<String> batchCodes = codeList.subList(i, endIndex);

                try {
                    LambdaQueryWrapper<BaseSupplier> queryWrapper = new LambdaQueryWrapper<>();
                    queryWrapper.eq(BaseSupplier::getIsDeleted, 0)
                            .in(BaseSupplier::getSpCode, batchCodes);

                    List<BaseSupplier> batchResults = baseSupplierService.list(queryWrapper);
                    allResults.addAll(batchResults);
                    log.debug("批次查询服务商信息完成: batchSize={}, resultCount={}", batchCodes.size(), batchResults.size());
                } catch (Exception e) {
                    log.warn("批次查询服务商信息失败: batchSize={}, error={}", batchCodes.size(), e.getMessage());
                    // 继续处理下一批
                }
            }

            log.info("服务商信息查询完成: totalResults={}", allResults.size());
            return allResults;
        } catch (Exception e) {
            log.error("批量查询服务商信息失败", e);
            return Collections.emptyList();
        }
    }

    /**
     * 批量查询倍思奇服务商信息
     *
     * @param supplierIds 服务商ID列表
     * @return 倍思奇服务商信息列表
     */
    public List<BaseBestqiSupplier> batchQueryBestqiSuppliers(List<Long> supplierIds) {
        if (CollectionUtils.isEmpty(supplierIds)) {
            return Collections.emptyList();
        }

        try {
            log.info("批量查询倍思奇服务商信息: supplierCount={}", supplierIds.size());

            // 过滤空值
            Set<Long> uniqueIds = supplierIds.stream()
                    .filter(Objects::nonNull)
                    .collect(Collectors.toSet());

            List<BaseBestqiSupplier> allResults = new ArrayList<>();

            // 分批查询
            List<Long> idList = new ArrayList<>(uniqueIds);
            for (int i = 0; i < idList.size(); i += BATCH_SIZE) {
                int endIndex = Math.min(i + BATCH_SIZE, idList.size());
                List<Long> batchIds = idList.subList(i, endIndex);

                try {
                    LambdaQueryWrapper<BaseBestqiSupplier> queryWrapper = new LambdaQueryWrapper<>();
                    queryWrapper.eq(BaseBestqiSupplier::getIsDeleted, 0)
                            .in(BaseBestqiSupplier::getId, batchIds);

                    List<BaseBestqiSupplier> batchResults = baseBestqiSupplierService.list(queryWrapper);
                    allResults.addAll(batchResults);
                    log.debug("批次查询倍思奇服务商信息完成: batchSize={}, resultCount={}", batchIds.size(), batchResults.size());
                } catch (Exception e) {
                    log.warn("批次查询倍思奇服务商信息失败: batchSize={}, error={}", batchIds.size(), e.getMessage());
                    // 继续处理下一批
                }
            }

            log.info("倍思奇服务商信息查询完成: totalResults={}", allResults.size());
            return allResults;
        } catch (Exception e) {
            log.error("批量查询倍思奇服务商信息失败", e);
            return Collections.emptyList();
        }
    }

    /**
     * 批量查询商品信息
     *
     * @param items Item列表
     * @return 商品信息列表
     */
    public List<BaseSystemGoods> batchQuerySystemGoods(List<String> items) {
        if (CollectionUtils.isEmpty(items)) {
            return Collections.emptyList();
        }

        try {
            log.info("批量查询商品信息: itemCount={}", items.size());

            // 去重并过滤空值
            Set<String> uniqueItems = items.stream()
                    .filter(StringUtils::isNotBlank)
                    .collect(Collectors.toSet());

            List<BaseSystemGoods> allResults = new ArrayList<>();

            // 分批查询
            List<String> itemList = new ArrayList<>(uniqueItems);
            for (int i = 0; i < itemList.size(); i += BATCH_SIZE) {
                int endIndex = Math.min(i + BATCH_SIZE, itemList.size());
                List<String> batchItems = itemList.subList(i, endIndex);

                try {
                    LambdaQueryWrapper<BaseSystemGoods> queryWrapper = new LambdaQueryWrapper<>();
                    queryWrapper.in(BaseSystemGoods::getSku, batchItems);

                    List<BaseSystemGoods> batchResults = baseSystemGoodsService.list(queryWrapper);
                    allResults.addAll(batchResults);
                    log.debug("批次查询商品信息完成: batchSize={}, resultCount={}", batchItems.size(), batchResults.size());
                } catch (Exception e) {
                    log.warn("批次查询商品信息失败: batchSize={}, error={}", batchItems.size(), e.getMessage());
                    // 继续处理下一批
                }
            }

            log.info("商品信息查询完成: totalResults={}", allResults.size());
            return allResults;
        } catch (Exception e) {
            log.error("批量查询商品信息失败", e);
            return Collections.emptyList();
        }
    }

    private boolean needFillDimensions(BaseWarehouseDailyInventory record) {
        return allNullOrZero(record.getLength(), record.getWidth(), record.getHeight(), record.getGrossWeight());
    }

    private boolean allNullOrZero(BigDecimal... values) {
        for (BigDecimal val : values) {
            if (val != null && val.compareTo(BigDecimal.ZERO) != 0) {
                return false;
            }
        }
        return true;
    }

    private boolean notNullOrZero(BigDecimal value) {
        return value != null && value.compareTo(BigDecimal.ZERO) != 0;
    }
}
