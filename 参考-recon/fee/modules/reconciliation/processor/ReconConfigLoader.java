package org.bsq.tms.fee.modules.reconciliation.processor;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.bsq.tms.fee.common.enums.StorageBillImportEnums;
import org.bsq.tms.fee.common.enums.StatusEnum;
import org.bsq.tms.fee.common.enums.YesNoEnum;
import org.bsq.tms.fee.modules.accrual.domain.entity.FeeAccrualDetail;
import org.bsq.tms.fee.modules.accrual.domain.entity.FeeAccrualFeeMappingCategory;
import org.bsq.tms.fee.modules.accrual.service.IFeeAccrualFeeMappingCategoryService;
import org.bsq.tms.fee.modules.accrual.domain.dto.CarrierInfoDTO;
import org.bsq.tms.fee.modules.base.domain.entity.BaseChannelShop;
import org.bsq.tms.fee.modules.base.domain.entity.BaseImsWarehouse;
import org.bsq.tms.fee.modules.base.domain.entity.BaseOverseasSku;
import org.bsq.tms.fee.modules.base.domain.entity.BaseSystemGoods;
import org.bsq.tms.fee.modules.base.domain.entity.BaseWarehouse;
import org.bsq.tms.fee.modules.base.domain.entity.OrderPriceAnalysis;
import org.bsq.tms.fee.modules.base.domain.vo.WarehouseOverseasSkuPair;
import org.bsq.tms.fee.modules.base.mapper.BaseBestqiSupplierBindEcMapper;
import org.bsq.tms.fee.modules.base.mapper.BaseImsWarehouseMapper;
import org.bsq.tms.fee.modules.base.mapper.BaseOverseaSkuMapper;
import org.bsq.tms.fee.modules.base.mapper.BaseWarehouseMapper;
import org.bsq.tms.fee.modules.base.mapper.OrderPriceAnalysisMapper;
import org.bsq.tms.fee.modules.accrual.domain.dto.VendorMappingDTO;
import org.bsq.tms.fee.modules.accrual.mapper.FeeAccrualFeeMappingMapper;
import org.bsq.tms.fee.modules.accrual.domain.entity.FeeAccrualFeeMapping;
import org.bsq.tms.fee.modules.base.service.IBaseChannelShopService;
import org.bsq.tms.fee.modules.base.domain.dto.BaseChannelShopDTO;
import org.bsq.tms.fee.modules.base.service.IBaseSystemGoodsService;
import org.bsq.tms.fee.modules.base.service.IBaseBestqiSupplierService;
import org.bsq.tms.fee.modules.base.domain.entity.BaseBestqiSupplier;
import org.bsq.tms.fee.modules.warehouseOrder.mapper.WarehouseOrderMapper;
import org.bsq.tms.fee.modules.reconciliation.domain.dto.ReconBillNoRuleDTO;
import org.bsq.tms.fee.modules.reconciliation.domain.dto.ReconDiffThresholdMetricDTO;
import org.bsq.tms.fee.modules.reconciliation.domain.vo.ReconConfigDetailVO;
import org.bsq.tms.fee.modules.reconciliation.domain.vo.ReconDiffThresholdVO;
import org.bsq.tms.fee.modules.reconciliation.service.ReconConfigAppService;
import org.bsq.tms.fee.modules.storage.domain.entity.StorageBillImportUserConfig;
import org.bsq.tms.fee.modules.storage.domain.entity.StorageBillWide;
import org.bsq.tms.fee.modules.storage.mapper.StorageBillImportUserConfigMapper;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.Comparator;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 对账配置加载器
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ReconConfigLoader {

    private final StorageBillImportUserConfigMapper storageBillImportUserConfigMapper;
    private final BaseOverseaSkuMapper baseOverseaSkuMapper;
    private final OrderPriceAnalysisMapper orderPriceAnalysisMapper;
    private final IBaseSystemGoodsService baseSystemGoodsService;
    private final IBaseChannelShopService baseChannelShopService;
    private final ReconConfigAppService reconConfigAppService;
    private final IFeeAccrualFeeMappingCategoryService feeAccrualFeeMappingCategoryService;
    private final BaseImsWarehouseMapper baseImsWarehouseMapper;
    private final BaseWarehouseMapper baseWarehouseMapper;
    private final WarehouseOrderMapper warehouseOrderMapper;
    private final IBaseBestqiSupplierService baseBestqiSupplierService;
    private final BaseBestqiSupplierBindEcMapper baseBestqiSupplierBindEcMapper;
    private final FeeAccrualFeeMappingMapper feeAccrualFeeMappingMapper;

    /**
     * 构建配置键
     */
    public String buildConfigKey(String vendorCode, String sheetName) {
        return (vendorCode != null ? vendorCode : "") + "|" + (sheetName != null ? sheetName : "");
    }

    /**
     * 批量加载对账单号配置规则
     */
    public Map<String, List<ReconBillNoRuleDTO>> loadBillNoRulesInBatch(List<StorageBillWide> bills) {
        // 收集所有 vendorCode+SheetName 组合
        Set<String> vendorCodes = bills.stream().map(StorageBillWide::getVendorCode).filter(StrUtil::isNotBlank).collect(Collectors.toSet());

        if (CollUtil.isEmpty(vendorCodes)) {
            return Collections.emptyMap();
        }

        // 批量查询vendorCode的配置（按id倒序，优先取最新）
        LambdaQueryWrapper<StorageBillImportUserConfig> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(StorageBillImportUserConfig::getConfigType, StorageBillImportEnums.Type.RECON_BILL_NO.getCode())
                .in(StorageBillImportUserConfig::getVendorCode, vendorCodes)
                .eq(StorageBillImportUserConfig::getIsDeleted, 0)
                .orderByDesc(StorageBillImportUserConfig::getId);
        List<StorageBillImportUserConfig> configs = storageBillImportUserConfigMapper.selectList(wrapper);

        // 按 vendorCode+SheetName 分组，每个组合只取id最新的一个
        Map<String, StorageBillImportUserConfig> configMap = new HashMap<>();
        for (StorageBillImportUserConfig config : configs) {
            String key = buildConfigKey(config.getVendorCode(), config.getSheetName());
            configMap.putIfAbsent(key, config); // 已按id倒序，第一个就是最新的
        }

        // 解析配置并构建规则映射（按 vendorCode+SheetName）
        Map<String, List<ReconBillNoRuleDTO>> rulesMap = new HashMap<>();
        for (StorageBillWide bill : bills) {
            if (StrUtil.isBlank(bill.getVendorCode())) {
                continue;
            }
            String billKey = buildConfigKey(bill.getVendorCode(), bill.getSheetName());

            // 精确匹配 vendorCode+SheetName
            StorageBillImportUserConfig config = configMap.get(billKey);
            if (config != null) {
                List<ReconBillNoRuleDTO> rules = JSON.parseArray(String.valueOf(config.getConfigPayload()), ReconBillNoRuleDTO.class);
                if (CollUtil.isNotEmpty(rules)) {
                    rulesMap.put(billKey, rules);
                }
            }
        }

        return rulesMap;
    }

    /**
     * 批量加载差异阈值配置
     */
    public Map<String, Map<String, ReconDiffThresholdMetricDTO>> loadDiffThresholdConfigsInBatch(List<StorageBillWide> bills) {
        if (CollUtil.isEmpty(bills)) {
            return Collections.emptyMap();
        }

        // 收集所有唯一的 vendorCode（差异阈值配置只需要vendorCode）
        Set<String> vendorCodes = bills.stream()
                .map(StorageBillWide::getVendorCode)
                .filter(StrUtil::isNotBlank)
                .collect(Collectors.toSet());

        if (CollUtil.isEmpty(vendorCodes)) {
            return Collections.emptyMap();
        }

        // 批量查询用户配置，保存 id 信息以便后续取最新配置
        // Map<vendorCode, List<{id, configMap}>>
        Map<String, List<ConfigWithId>> vendorConfigs = new HashMap<>();
        for (String vendorCode : vendorCodes) {
            try {
                // 查询该vendorCode的所有配置（不限制sheetName）
                ReconConfigDetailVO configDetail = reconConfigAppService.listDiffThresholdConfig(vendorCode, Collections.emptyList());
                if (configDetail != null && CollUtil.isNotEmpty(configDetail.getUserDiffThresholdConfigs())) {
                    // 处理用户配置，保存 id
                    for (ReconDiffThresholdVO userConfig : configDetail.getUserDiffThresholdConfigs()) {
                        if (CollUtil.isNotEmpty(userConfig.getMetrics())) {
                            Map<String, ReconDiffThresholdMetricDTO> configMap = userConfig.getMetrics().stream()
                                    .collect(Collectors.toMap(
                                            ReconDiffThresholdMetricDTO::getMetricType,
                                            metric -> metric,
                                            (existing, replacement) -> existing
                                    ));
                            vendorConfigs.computeIfAbsent(vendorCode, k -> new ArrayList<>())
                                    .add(new ConfigWithId(userConfig.getId(), configMap));
                        }
                    }
                }
            } catch (Exception e) {
                log.warn("批量加载差异阈值配置失败，vendorCode={}", vendorCode, e);
            }
        }

        // 按 vendorCode 取最新配置（id 最大的）
        Map<String, Map<String, ReconDiffThresholdMetricDTO>> finalResult = new HashMap<>();
        for (Map.Entry<String, List<ConfigWithId>> entry : vendorConfigs.entrySet()) {
            String vendorCode = entry.getKey();
            List<ConfigWithId> configs = entry.getValue();
            
            // 找出 id 最大的配置
            ConfigWithId latestConfig = configs.stream()
                    .filter(config -> config.id != null)
                    .max(Comparator.comparing(config -> config.id))
                    .orElse(null);
            
            if (latestConfig != null) {
                finalResult.put(vendorCode, latestConfig.configMap);
            }
        }

        return finalResult;
    }

    /**
     * 从匹配的账单中批量加载差异阈值配置
     */
    public Map<String, Map<String, ReconDiffThresholdMetricDTO>> loadDiffThresholdConfigsFromBills(Map<Long, List<StorageBillWide>> accrualToBillsMap) {
        // 收集所有唯一的账单
        Set<StorageBillWide> uniqueBills = new HashSet<>();
        for (List<StorageBillWide> bills : accrualToBillsMap.values()) {
            if (CollUtil.isNotEmpty(bills)) {
                uniqueBills.addAll(bills);
            }
        }

        if (uniqueBills.isEmpty()) {
            return Collections.emptyMap();
        }

        return loadDiffThresholdConfigsInBatch(new ArrayList<>(uniqueBills));
    }

    /**
     * 根据vendorCode列表批量加载差异阈值配置
     * @param vendorCodes 倍思奇服务商编码列表
     * @return Map<vendorCode, Map<metricType, ReconDiffThresholdMetricDTO>>
     */
    public Map<String, Map<String, ReconDiffThresholdMetricDTO>> loadDiffThresholdConfigsByVendorCodes(List<String> vendorCodes) {
        if (CollUtil.isEmpty(vendorCodes)) {
            return Collections.emptyMap();
        }

        // 收集所有唯一的 vendorCode
        Set<String> uniqueVendorCodes = new HashSet<>(vendorCodes);
        
        // 批量查询用户配置，保存 id 信息以便后续取最新配置
        // Map<vendorCode, List<{id, configMap}>>
        Map<String, List<ConfigWithId>> vendorConfigs = new HashMap<>();
        for (String vendorCode : uniqueVendorCodes) {
            if (StrUtil.isBlank(vendorCode)) {
                continue;
            }

            try {
                // 查询该vendorCode的所有配置（不限制sheetName）
                ReconConfigDetailVO configDetail = reconConfigAppService.listDiffThresholdConfig(vendorCode, Collections.emptyList());
                if (configDetail != null && CollUtil.isNotEmpty(configDetail.getUserDiffThresholdConfigs())) {
                    // 处理用户配置，保存 id
                    for (ReconDiffThresholdVO userConfig : configDetail.getUserDiffThresholdConfigs()) {
                        if (CollUtil.isNotEmpty(userConfig.getMetrics())) {
                            Map<String, ReconDiffThresholdMetricDTO> configMap = userConfig.getMetrics().stream()
                                    .collect(Collectors.toMap(
                                            ReconDiffThresholdMetricDTO::getMetricType,
                                            metric -> metric,
                                            (existing, replacement) -> existing
                                    ));
                            vendorConfigs.computeIfAbsent(vendorCode, k -> new ArrayList<>())
                                    .add(new ConfigWithId(userConfig.getId(), configMap));
                        }
                    }
                }
            } catch (Exception e) {
                log.warn("批量加载差异阈值配置失败，vendorCode={}", vendorCode, e);
            }
        }

        // 按 vendorCode 取最新配置（id 最大的）
        Map<String, Map<String, ReconDiffThresholdMetricDTO>> finalResult = new HashMap<>();
        for (Map.Entry<String, List<ConfigWithId>> entry : vendorConfigs.entrySet()) {
            String vendorCode = entry.getKey();
            List<ConfigWithId> configs = entry.getValue();
            
            // 找出 id 最大的配置
            ConfigWithId latestConfig = configs.stream()
                    .filter(config -> config.id != null)
                    .max(Comparator.comparing(config -> config.id))
                    .orElse(null);
            
            if (latestConfig != null) {
                finalResult.put(vendorCode, latestConfig.configMap);
            }
        }

        return finalResult;
    }

    /**
     * 配置包装类，用于保存 id 和配置映射
     */
    private static class ConfigWithId {
        final Long id;
        final Map<String, ReconDiffThresholdMetricDTO> configMap;
        
        ConfigWithId(Long id, Map<String, ReconDiffThresholdMetricDTO> configMap) {
            this.id = id;
            this.configMap = configMap;
        }
    }

    /**
     * 批量加载SKU到Item的映射关系
     * 使用 BaseOverseaSkuMapper，通过 warehouseName (overseas_warehouse_code) 和 overseasSku 查询
     * 返回的 Map key 格式为 "warehouseName|overseasSku"，value 为 item
     */
    public Map<String, String> batchLoadSkuItemMapping(List<StorageBillWide> billPage) {
        if (CollUtil.isEmpty(billPage)) {
            return Collections.emptyMap();
        }

        // 收集 warehouseName 和 overseasSku 的组合
        List<WarehouseOverseasSkuPair> pairs = new ArrayList<>();
        Map<String, String> warehouseCodeToNameMap = new HashMap<>(); // warehouse_code -> warehouseName
        
        for (StorageBillWide bill : billPage) {
            if (StrUtil.isNotBlank(bill.getWarehouseName()) && StrUtil.isNotBlank(bill.getOverseasSku())) {
                pairs.add(new WarehouseOverseasSkuPair(bill.getWarehouseName(), bill.getOverseasSku()));
            }
        }

        if (pairs.isEmpty()) {
            return Collections.emptyMap();
        }

        // 先查询 overseas_warehouse_code -> warehouse_code 的映射
        Set<String> warehouseNames = pairs.stream()
                .map(WarehouseOverseasSkuPair::getWarehouseCode)
                .collect(Collectors.toSet());
        Map<String, BaseImsWarehouse> imsWarehouseMap = batchQueryImsWarehousesByOverseasCodes(warehouseNames);
        for (Map.Entry<String, BaseImsWarehouse> entry : imsWarehouseMap.entrySet()) {
            if (StrUtil.isNotBlank(entry.getValue().getWarehouseCode())) {
                warehouseCodeToNameMap.put(entry.getValue().getWarehouseCode(), entry.getKey());
            }
        }

        // 构建 warehouse_code 和 overseas_sku 的组合对
        List<WarehouseOverseasSkuPair> codePairs = new ArrayList<>();
        Map<String, String> codePairToNamePairMap = new HashMap<>(); // warehouseCode|overseasSku -> warehouseName|overseasSku
        
        for (WarehouseOverseasSkuPair pair : pairs) {
            BaseImsWarehouse imsWarehouse = imsWarehouseMap.get(pair.getWarehouseCode());
            if (imsWarehouse != null && StrUtil.isNotBlank(imsWarehouse.getWarehouseCode())) {
                codePairs.add(new WarehouseOverseasSkuPair(imsWarehouse.getWarehouseCode(), pair.getOverseasSku()));
                String codeKey = imsWarehouse.getWarehouseCode() + "|" + pair.getOverseasSku();
                String nameKey = pair.getWarehouseCode() + "|" + pair.getOverseasSku();
                codePairToNamePairMap.put(codeKey, nameKey);
            }
        }

        if (codePairs.isEmpty()) {
            return Collections.emptyMap();
        }

        // 一次性批量查询
        List<BaseOverseasSku> skuList = baseOverseaSkuMapper.selectByWarehouseOverseasSkuPairs(codePairs);
        
        // 构建结果 Map：warehouseName|overseasSku -> item
        Map<String, String> result = new HashMap<>();
        for (BaseOverseasSku sku : skuList) {
            if (StrUtil.isNotBlank(sku.getOverseasSku()) && StrUtil.isNotBlank(sku.getItem())) {
                String codeKey = sku.getWarehouseCode() + "|" + sku.getOverseasSku();
                String nameKey = codePairToNamePairMap.get(codeKey);
                if (StrUtil.isNotBlank(nameKey)) {
                    result.put(nameKey, sku.getItem());
                }
            }
        }

        return result;
    }

    public Map<String, String> batchQueryOrderPostalCodes(Set<String> orderCodes) {
        if (CollUtil.isEmpty(orderCodes)) {
            return Collections.emptyMap();
        }

        Map<String, String> orderPostalCodeCache = new HashMap<>();
        List<String> orderCodeList = new ArrayList<>(orderCodes);
        int batchSize = 100;
        for (int i = 0; i < orderCodeList.size(); i += batchSize) {
            List<String> batch = orderCodeList.subList(i, Math.min(i + batchSize, orderCodeList.size()));
            List<OrderPriceAnalysis> orderPriceAnalysisList = orderPriceAnalysisMapper.selectList(
                    new LambdaQueryWrapper<OrderPriceAnalysis>()
                            .in(OrderPriceAnalysis::getOrderCode, batch));
            if (CollectionUtils.isEmpty(orderPriceAnalysisList)) {
                continue;
            }
            for (OrderPriceAnalysis orderPriceAnalysis : orderPriceAnalysisList) {
                if (orderPriceAnalysis != null && StrUtil.isNotBlank(orderPriceAnalysis.getOrderCode())) {
                    orderPostalCodeCache.put(orderPriceAnalysis.getOrderCode(), orderPriceAnalysis.getPostalCode());
                }
            }
        }

        return orderPostalCodeCache;
    }

    public Map<String, BaseSystemGoods> batchQuerySystemGoods(Set<String> itemCodes) {
        if (CollUtil.isEmpty(itemCodes)) {
            return Collections.emptyMap();
        }

        Map<String, BaseSystemGoods> goodsCache = new HashMap<>();
        List<String> itemCodeList = new ArrayList<>(itemCodes);
        int batchSize = 100;
        for (int i = 0; i < itemCodeList.size(); i += batchSize) {
            List<String> batch = itemCodeList.subList(i, Math.min(i + batchSize, itemCodeList.size()));
            List<BaseSystemGoods> goodsList = baseSystemGoodsService.list(
                    new LambdaQueryWrapper<BaseSystemGoods>().in(BaseSystemGoods::getSku, batch));
            if (CollectionUtils.isEmpty(goodsList)) {
                continue;
            }
            for (BaseSystemGoods goods : goodsList) {
                if (goods != null && StrUtil.isNotBlank(goods.getSku())) {
                    goodsCache.put(goods.getSku(), goods);
                }
            }
        }

        return goodsCache;
    }

    public Map<String, BaseChannelShop> batchQueryChannelShops(Set<String> shopCodes) {
        if (CollUtil.isEmpty(shopCodes)) {
            return Collections.emptyMap();
        }

        // 使用 queryShopCompanyByShopCodes 方法，通过 JOIN base_company 表获取正确的店铺主体信息
        List<BaseChannelShopDTO> shopDTOList = baseChannelShopService.queryShopCompanyByShopCodes(shopCodes);
        if (CollectionUtils.isEmpty(shopDTOList)) {
            return Collections.emptyMap();
        }
        Map<String, BaseChannelShop> shopCache = new HashMap<>();
        for (BaseChannelShopDTO shopDTO : shopDTOList) {
            if (shopDTO != null && StrUtil.isNotBlank(shopDTO.getShopCode())) {
                // 将 DTO 转换为 Entity，填充 registeredCompany 字段
                BaseChannelShop shop = new BaseChannelShop();
                shop.setShopCode(shopDTO.getShopCode());
                shop.setShopName(shopDTO.getShopName());
                shop.setRegisteredCompany(shopDTO.getRegisteredCompany()); // 店铺主体信息
                shopCache.put(shop.getShopCode(), shop);
            }
        }

        return shopCache;
    }

    /**
     * 根据计提明细列表批量加载item到overseas_sku的映射
     * 使用 base_overseas_sku 表，通过 warehouse_code 和 item 查询
     * 返回的 Map key 格式为 "warehouseCode|item"，value 为 overseasSku
     */
    public Map<String, String> batchLoadItemSkuMappingByItems(List<FeeAccrualDetail> accrualDetails) {
        if (CollUtil.isEmpty(accrualDetails)) {
            return Collections.emptyMap();
        }

        // 收集 warehouseCode 和 item 的组合
        List<WarehouseOverseasSkuPair> pairs = new ArrayList<>();
        for (FeeAccrualDetail accrual : accrualDetails) {
            if (StrUtil.isNotBlank(accrual.getWarehouseCode()) && StrUtil.isNotBlank(accrual.getItemCode())) {
                // pair.warehouseCode 为 warehouse_code，pair.overseasSku 为 item
                pairs.add(new WarehouseOverseasSkuPair(accrual.getWarehouseCode(), accrual.getItemCode()));
            }
        }

        if (pairs.isEmpty()) {
            return Collections.emptyMap();
        }

        // 一次性批量查询
        List<BaseOverseasSku> skuList = baseOverseaSkuMapper.selectByWarehouseCodeAndItems(pairs);
        
        // 构建结果 Map：warehouseCode|item -> overseasSku
        Map<String, String> result = new HashMap<>();
        for (BaseOverseasSku sku : skuList) {
            if (StrUtil.isNotBlank(sku.getItem()) && StrUtil.isNotBlank(sku.getOverseasSku())) {
                String key = sku.getWarehouseCode() + "|" + sku.getItem();
                result.put(key, sku.getOverseasSku());
            }
        }

        return result;
    }

    /**
     * 批量将feeDimension转换为feeType
     */
    public Map<String, String> batchConvertFeeDimensionToFeeType(Set<String> feeDimensions) {
        if (CollUtil.isEmpty(feeDimensions)) {
            return Collections.emptyMap();
        }

        Map<String, String> codeToNameMap = new HashMap<>();
        List<String> codeList = new ArrayList<>(feeDimensions);
        int batchSize = 100;
        
        for (int i = 0; i < codeList.size(); i += batchSize) {
            List<String> batch = codeList.subList(i, Math.min(i + batchSize, codeList.size()));
            
            LambdaQueryWrapper<FeeAccrualFeeMappingCategory> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.in(FeeAccrualFeeMappingCategory::getCategoryCode, batch)
                    .eq(FeeAccrualFeeMappingCategory::getCategoryType, "FEE")
                    .eq(FeeAccrualFeeMappingCategory::getStatus, StatusEnum.ENABLED.getCode())
                    .eq(FeeAccrualFeeMappingCategory::getIsDeleted, YesNoEnum.NO.getCode())
                    .select(FeeAccrualFeeMappingCategory::getCategoryCode, FeeAccrualFeeMappingCategory::getCategoryName);
            
            List<FeeAccrualFeeMappingCategory> categories = feeAccrualFeeMappingCategoryService.list(queryWrapper);
            categories.forEach(category -> {
                if (StrUtil.isNotBlank(category.getCategoryCode()) && StrUtil.isNotBlank(category.getCategoryName())) {
                    codeToNameMap.put(category.getCategoryCode(), category.getCategoryName());
                }
            });
        }

        
        return codeToNameMap;
    }

    /**
     * 批量查询 IMS 仓库映射（按 overseas_warehouse_code）
     */
    public Map<String, BaseImsWarehouse> batchQueryImsWarehousesByOverseasCodes(Set<String> overseasWarehouseCodes) {
        if (CollUtil.isEmpty(overseasWarehouseCodes)) {
            return Collections.emptyMap();
        }

        List<BaseImsWarehouse> imsList = baseImsWarehouseMapper.selectList(
                new LambdaQueryWrapper<BaseImsWarehouse>()
                        .in(BaseImsWarehouse::getOverseasWarehouseCode, overseasWarehouseCodes)
                        .eq(BaseImsWarehouse::getIsMain, "1")
                        .eq(BaseImsWarehouse::getIsDeleted, 0));
        if (CollUtil.isEmpty(imsList)) {
            return Collections.emptyMap();
        }

        return imsList.stream()
                .filter(w -> StrUtil.isNotBlank(w.getOverseasWarehouseCode()))
                .collect(Collectors.toMap(BaseImsWarehouse::getOverseasWarehouseCode, w -> w, (a, b) -> a));
    }

    /**
     * 批量查询 IMS 仓库映射（按 warehouseCode 倍思奇仓库编码）
     */
    public Map<String, BaseImsWarehouse> batchQueryImsWarehousesByWarehouseCodes(Set<String> warehouseCodes) {
        if (CollUtil.isEmpty(warehouseCodes)) {
            return Collections.emptyMap();
        }

        List<BaseImsWarehouse> imsList = baseImsWarehouseMapper.selectList(
                new LambdaQueryWrapper<BaseImsWarehouse>()
                        .in(BaseImsWarehouse::getWarehouseCode, warehouseCodes)
                        .eq(BaseImsWarehouse::getIsMain, "1")
                        .eq(BaseImsWarehouse::getIsDeleted, 0));
        if (CollUtil.isEmpty(imsList)) {
            return Collections.emptyMap();
        }

        return imsList.stream()
                .filter(w -> StrUtil.isNotBlank(w.getWarehouseCode()))
                .collect(Collectors.toMap(BaseImsWarehouse::getWarehouseCode, w -> w, (a, b) -> a));
    }

    /**
     * 批量查询 TMS 仓库（按 storeCode）
     */
    public Map<String, BaseWarehouse> batchQueryTmsWarehouses(Set<String> storeCodes) {
        if (CollUtil.isEmpty(storeCodes)) {
            return Collections.emptyMap();
        }

        List<BaseWarehouse> warehouseList = baseWarehouseMapper.selectList(
                new LambdaQueryWrapper<BaseWarehouse>()
                        .in(BaseWarehouse::getStoreCode, storeCodes)
                        .eq(BaseWarehouse::getIsDeleted, 0));
        if (CollUtil.isEmpty(warehouseList)) {
            return Collections.emptyMap();
        }

        return warehouseList.stream()
                .filter(w -> StrUtil.isNotBlank(w.getStoreCode()))
                .collect(Collectors.toMap(BaseWarehouse::getStoreCode, w -> w, (a, b) -> a));
    }

    /**
     * 批量查询服务商 & 付款公司（按 storeCode）
     */
    public Map<String, CarrierInfoDTO> batchQueryCarrierInfo(Set<String> storeCodes) {
        if (CollUtil.isEmpty(storeCodes)) {
            return Collections.emptyMap();
        }

        Map<String, CarrierInfoDTO> carrierInfoMap = new HashMap<>();
        List<String> storeCodeList = new ArrayList<>(storeCodes);
        int batchSize = 100;
        for (int i = 0; i < storeCodeList.size(); i += batchSize) {
            List<String> batch = storeCodeList.subList(i, Math.min(i + batchSize, storeCodeList.size()));
            List<CarrierInfoDTO> batchResults = warehouseOrderMapper.batchGetSupplerInfoByWarehouseCodes(batch);
            for (CarrierInfoDTO info : batchResults) {
                if (info != null && StrUtil.isNotBlank(info.getWarehouseCode())) {
                    carrierInfoMap.put(info.getWarehouseCode(), info);
                }
            }
        }

        return carrierInfoMap;
    }

    /**
     * 批量将shortName转换为supplier_code（code字段）
     * @param shortNames 供应商简称列表
     * @return shortName -> supplier_code 的映射
     */
    public Map<String, String> batchConvertShortNameToSupplierCode(Set<String> shortNames) {
        if (CollUtil.isEmpty(shortNames)) {
            return Collections.emptyMap();
        }

        Map<String, String> shortNameToCodeMap = new HashMap<>();
        List<String> shortNameList = new ArrayList<>(shortNames);
        int batchSize = 100;
        
        for (int i = 0; i < shortNameList.size(); i += batchSize) {
            List<String> batch = shortNameList.subList(i, Math.min(i + batchSize, shortNameList.size()));
            
            LambdaQueryWrapper<BaseBestqiSupplier> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.in(BaseBestqiSupplier::getShortName, batch)
                    .eq(BaseBestqiSupplier::getIsInactive, "F")
                    .eq(BaseBestqiSupplier::getIsDeleted, YesNoEnum.NO.getCode())
                    .select(BaseBestqiSupplier::getShortName, BaseBestqiSupplier::getCode);
            
            List<BaseBestqiSupplier> suppliers = baseBestqiSupplierService.list(queryWrapper);
            suppliers.forEach(supplier -> {
                if (StrUtil.isNotBlank(supplier.getShortName()) && StrUtil.isNotBlank(supplier.getCode())) {
                    // 如果同一个shortName有多个code，保留第一个
                    shortNameToCodeMap.putIfAbsent(supplier.getShortName(), supplier.getCode());
                }
            });
        }
        
        return shortNameToCodeMap;
    }

    /**
     * 批量将倍思奇服务商vendorCode或shortName转换为易仓服务商spCode
     * @param vendorCodes 倍思奇服务商编码列表
     * @param shortNames 倍思奇服务商简称列表
     * @return vendorCode/shortName -> VendorMappingDTO 的映射
     */
    public Map<String, VendorMappingDTO> batchConvertVendorCodeToSpCode(Set<String> vendorCodes, Set<String> shortNames) {
        Map<String, VendorMappingDTO> resultMap = new HashMap<>();

        // 处理vendorCode
        if (CollUtil.isNotEmpty(vendorCodes)) {
            List<String> vendorCodeList = new ArrayList<>(vendorCodes);
            int batchSize = 100;

            for (int i = 0; i < vendorCodeList.size(); i += batchSize) {
                List<String> batch = vendorCodeList.subList(i, Math.min(i + batchSize, vendorCodeList.size()));

                List<VendorMappingDTO> codeMappings = baseBestqiSupplierBindEcMapper.selectVendorMappings(batch);
                if (CollUtil.isNotEmpty(codeMappings)) {
                    for (VendorMappingDTO mapping : codeMappings) {
                        // 倍思奇服务商编码 -> VendorMappingDTO
                        if (StrUtil.isNotBlank(mapping.getBestqiVendorCode()) && StrUtil.isNotBlank(mapping.getEcVendorCode())) {
                            resultMap.putIfAbsent(mapping.getBestqiVendorCode(), mapping);
                        }
                    }
                }
            }
        }

        // 处理shortName
        if (CollUtil.isNotEmpty(shortNames)) {
            List<String> shortNameList = new ArrayList<>(shortNames);
            int batchSize = 100;

            for (int i = 0; i < shortNameList.size(); i += batchSize) {
                List<String> batch = shortNameList.subList(i, Math.min(i + batchSize, shortNameList.size()));

                List<VendorMappingDTO> nameMappings = baseBestqiSupplierBindEcMapper.selectVendorMappingsByShortNames(batch);
                if (CollUtil.isNotEmpty(nameMappings)) {
                    for (VendorMappingDTO mapping : nameMappings) {
                        // 倍思奇服务商简称 -> VendorMappingDTO
                        if (StrUtil.isNotBlank(mapping.getBestqiVendorName()) && StrUtil.isNotBlank(mapping.getEcVendorCode())) {
                            resultMap.putIfAbsent(mapping.getBestqiVendorName(), mapping);
                        }
                    }
                }
            }
        }

        return resultMap;
    }

    /**
     * 批量将service_provider（short_name）转换为易仓服务商spCode
     * 使用SQL批量查询，减少Java代码
     * @param shortNames 倍思奇服务商简称列表
     * @return shortName -> spCode 的映射
     */
    public Map<String, String> batchConvertShortNameToSpCode(Set<String> shortNames) {
        if (CollUtil.isEmpty(shortNames)) {
            return Collections.emptyMap();
        }

        Map<String, String> shortNameToSpCodeMap = new HashMap<>();
        List<String> shortNameList = new ArrayList<>(shortNames);
        int batchSize = 100;

        // 批量查询，每批最多100条
        for (int i = 0; i < shortNameList.size(); i += batchSize) {
            List<String> batch = shortNameList.subList(i, Math.min(i + batchSize, shortNameList.size()));
            List<VendorMappingDTO> mappings = baseBestqiSupplierBindEcMapper.selectVendorMappingsByShortNames(batch);
            
            if (CollUtil.isNotEmpty(mappings)) {
                for (VendorMappingDTO mapping : mappings) {
                    if (StrUtil.isNotBlank(mapping.getBestqiVendorName()) 
                            && StrUtil.isNotBlank(mapping.getEcVendorCode())) {
                        shortNameToSpCodeMap.putIfAbsent(mapping.getBestqiVendorName(), mapping.getEcVendorCode());
                    }
                }
            }
        }

        return shortNameToSpCodeMap;
    }

    /**
     * 根据bsq_fee_code + sp_code + fee_type_level2查询费用映射
     * 单条查询，确保精确匹配（使用MyBatis-Plus，无需额外SQL）
     * @param bsqFeeCode BSQ费用编码（fee_dimension）
     * @param spCode 易仓服务商编码
     * @param feeTypeLevel2 费用中类（fee_type_level2）
     * @return 费用映射信息，如果未找到返回null
     */
    public FeeAccrualFeeMapping queryFeeMappingByBsqFeeCodeAndSpCodeAndFeeTypeLevel2(
            String bsqFeeCode, String spCode, String feeTypeLevel2) {
        if (StrUtil.isBlank(bsqFeeCode) || StrUtil.isBlank(spCode) || StrUtil.isBlank(feeTypeLevel2)) {
            return null;
        }

        LambdaQueryWrapper<FeeAccrualFeeMapping> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(FeeAccrualFeeMapping::getBsqFeeCode, bsqFeeCode)
                .eq(FeeAccrualFeeMapping::getSpCode, spCode)
                .eq(FeeAccrualFeeMapping::getFeeType, feeTypeLevel2)
                .eq(FeeAccrualFeeMapping::getStatus, StatusEnum.ENABLED.getCode())
                .eq(FeeAccrualFeeMapping::getIsDeleted, YesNoEnum.NO.getCode())
                .last("LIMIT 1");

        return feeAccrualFeeMappingMapper.selectOne(queryWrapper);
    }

    /**
     * 根据三级分类的层级关系查询分类编码
     * 查询逻辑：
     * 1. 找到3级分类（category_level = 3，category_code = feeDimension）
     * 2. 通过 parent_id 找到2级分类（category_code = feeTypeLevel2）
     * 3. 通过 parent_id 找到1级分类（category_code = feeTypeLevel1）
     * 4. 只有当3级分类的 category_code = feeDimension，2级分类的 category_code = feeTypeLevel2，1级分类的 category_code = feeTypeLevel1 时，才返回3级分类的 category_code
     * @param feeTypeLevel1 一级分类编码（category_code）
     * @param feeTypeLevel2 二级分类编码（category_code）
     * @param feeDimension 三级分类编码（category_code，最小维度）
     * @return 三级分类的编码（bsq_fee_code），如果未找到返回null
     */
    public String queryCategoryCodeByThreeLevel(String feeTypeLevel1, String feeTypeLevel2, String feeDimension) {
        if (StrUtil.isBlank(feeTypeLevel1) || StrUtil.isBlank(feeTypeLevel2) || StrUtil.isBlank(feeDimension)) {
            return null;
        }

        // 1. 找到3级分类（category_level = 3，category_code = feeDimension）
        LambdaQueryWrapper<FeeAccrualFeeMappingCategory> level3Wrapper = new LambdaQueryWrapper<>();
        level3Wrapper.eq(FeeAccrualFeeMappingCategory::getCategoryCode, feeDimension)
                .eq(FeeAccrualFeeMappingCategory::getCategoryLevel, 3)
                .eq(FeeAccrualFeeMappingCategory::getCategoryType, "FEE")
                .eq(FeeAccrualFeeMappingCategory::getStatus, StatusEnum.ENABLED.getCode())
                .eq(FeeAccrualFeeMappingCategory::getIsDeleted, YesNoEnum.NO.getCode())
                .select(FeeAccrualFeeMappingCategory::getId, FeeAccrualFeeMappingCategory::getParentId, 
                        FeeAccrualFeeMappingCategory::getCategoryCode, FeeAccrualFeeMappingCategory::getCategoryName);

        List<FeeAccrualFeeMappingCategory> level3Categories = feeAccrualFeeMappingCategoryService.list(level3Wrapper);
        if (CollUtil.isEmpty(level3Categories)) {
            log.debug("未找到3级分类 | feeDimension={}", feeDimension);
            return null;
        }

        // 2. 遍历3级分类，通过 parent_id 找到2级分类，再找到1级分类
        for (FeeAccrualFeeMappingCategory level3Category : level3Categories) {
            if (level3Category.getParentId() == null) {
                continue;
            }

            // 找到2级分类（category_code = feeTypeLevel2）
            LambdaQueryWrapper<FeeAccrualFeeMappingCategory> level2Wrapper = new LambdaQueryWrapper<>();
            level2Wrapper.eq(FeeAccrualFeeMappingCategory::getId, level3Category.getParentId())
                    .eq(FeeAccrualFeeMappingCategory::getCategoryCode, feeTypeLevel2)
                    .eq(FeeAccrualFeeMappingCategory::getCategoryLevel, 2)
                    .eq(FeeAccrualFeeMappingCategory::getCategoryType, "FEE")
                    .eq(FeeAccrualFeeMappingCategory::getStatus, StatusEnum.ENABLED.getCode())
                    .eq(FeeAccrualFeeMappingCategory::getIsDeleted, YesNoEnum.NO.getCode())
                    .select(FeeAccrualFeeMappingCategory::getId, FeeAccrualFeeMappingCategory::getParentId, 
                            FeeAccrualFeeMappingCategory::getCategoryCode, FeeAccrualFeeMappingCategory::getCategoryName);

            List<FeeAccrualFeeMappingCategory> level2Categories = feeAccrualFeeMappingCategoryService.list(level2Wrapper);
            if (CollUtil.isEmpty(level2Categories)) {
                continue;
            }

            // 遍历2级分类，找到匹配的1级分类
            for (FeeAccrualFeeMappingCategory level2Category : level2Categories) {
                if (level2Category.getParentId() == null) {
                    continue;
                }

                // 找到1级分类（category_code = feeTypeLevel1）
                LambdaQueryWrapper<FeeAccrualFeeMappingCategory> level1Wrapper = new LambdaQueryWrapper<>();
                level1Wrapper.eq(FeeAccrualFeeMappingCategory::getId, level2Category.getParentId())
                        .eq(FeeAccrualFeeMappingCategory::getCategoryCode, feeTypeLevel1)
                        .eq(FeeAccrualFeeMappingCategory::getCategoryLevel, 1)
                        .eq(FeeAccrualFeeMappingCategory::getCategoryType, "FEE")
                        .eq(FeeAccrualFeeMappingCategory::getStatus, StatusEnum.ENABLED.getCode())
                        .eq(FeeAccrualFeeMappingCategory::getIsDeleted, YesNoEnum.NO.getCode())
                        .select(FeeAccrualFeeMappingCategory::getCategoryCode, FeeAccrualFeeMappingCategory::getCategoryName);

                List<FeeAccrualFeeMappingCategory> level1Categories = feeAccrualFeeMappingCategoryService.list(level1Wrapper);
                if (CollUtil.isNotEmpty(level1Categories)) {
                    // 找到匹配的三级分类，返回3级分类的 category_code
                    log.debug("找到匹配的三级分类 | level1={}, level2={}, level3={}, categoryCode={}",
                            feeTypeLevel1, feeTypeLevel2, feeDimension, level3Category.getCategoryCode());
                    return level3Category.getCategoryCode();
                }
            }
        }

        log.debug("未找到匹配的三级分类 | feeTypeLevel1={}, feeTypeLevel2={}, feeDimension={}",
                feeTypeLevel1, feeTypeLevel2, feeDimension);
        return null;
    }

    /**
     * 根据分类编码和服务商编码查询费用映射
     * @param categoryCode 分类编码（从分类路径查询得到）
     * @param spCode 易仓服务商编码
     * @return 费用映射信息，如果未找到返回null（如果有多条，返回第一条）
     */
    public FeeAccrualFeeMapping queryFeeMappingByCategoryCodeAndSpCode(String categoryCode, String spCode) {
        if (StrUtil.isBlank(categoryCode) || StrUtil.isBlank(spCode)) {
            return null;
        }

        LambdaQueryWrapper<FeeAccrualFeeMapping> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(FeeAccrualFeeMapping::getBsqFeeCode, categoryCode)
                .eq(FeeAccrualFeeMapping::getSpCode, spCode)
                .eq(FeeAccrualFeeMapping::getStatus, StatusEnum.ENABLED.getCode())
                .eq(FeeAccrualFeeMapping::getIsDeleted, YesNoEnum.NO.getCode());

        List<FeeAccrualFeeMapping> mappings = feeAccrualFeeMappingMapper.selectList(queryWrapper);
        if (CollUtil.isEmpty(mappings)) {
            return null;
        }
        
        // 如果有多条，返回第一条
        if (mappings.size() > 1) {
            log.warn("费用映射查询到多条记录 | categoryCode={}, spCode={}, count={}", 
                    categoryCode, spCode, mappings.size());
        }
        
        return mappings.get(0);
    }

    /**
     * 批量查询费用映射获取bsqFeeCode
     * @param bills 账单列表
     * @param vendorCodeToMappingMap vendorCode到VendorMappingDTO的映射
     * @return billId -> bsqFeeCode 的映射
     */
    public Map<Long, String> batchQueryFeeMappingBsqFeeCode(List<StorageBillWide> bills, Map<String, VendorMappingDTO> vendorCodeToMappingMap) {
        if (CollUtil.isEmpty(bills) || CollUtil.isEmpty(vendorCodeToMappingMap)) {
            return Collections.emptyMap();
        }

        Map<Long, String> billIdToBsqFeeCodeMap = new HashMap<>();
        
        // 单条查询，确保精确匹配每个组合
        for (StorageBillWide bill : bills) {
            if (bill == null || bill.getId() == null) {
                continue;
            }

            String vendorCode = bill.getVendorCode();
            String chargeItem = bill.getFeeItem();
            String feeType = bill.getFeeType();
            String feeName = bill.getFeeName();
            String billingUnit = bill.getBillingUnit();

            if (StrUtil.isBlank(vendorCode) || StrUtil.isBlank(chargeItem) 
                    || StrUtil.isBlank(feeType) || StrUtil.isBlank(feeName)) {
                continue;
            }

            // 转换为spCode
            VendorMappingDTO vendorMapping = vendorCodeToMappingMap.get(vendorCode);
            if (vendorMapping == null || StrUtil.isBlank(vendorMapping.getEcVendorCode())) {
                continue;
            }
            String spCode = vendorMapping.getEcVendorCode();

            LambdaQueryWrapper<FeeAccrualFeeMapping> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(FeeAccrualFeeMapping::getSpCode, spCode)
                    .eq(FeeAccrualFeeMapping::getChargeItem, chargeItem)
                    .eq(FeeAccrualFeeMapping::getFeeType, feeType)
                    .eq(FeeAccrualFeeMapping::getFeeName, feeName)
                    .eq(FeeAccrualFeeMapping::getStatus, StatusEnum.ENABLED.getCode())
                    .eq(FeeAccrualFeeMapping::getIsDeleted, YesNoEnum.NO.getCode())
                    .select(FeeAccrualFeeMapping::getBsqFeeCode);
            
            FeeAccrualFeeMapping feeMapping;
            if (isUnitEmpty(billingUnit)) {
                // billingUnit 为空时，查询少量记录在应用层过滤
                queryWrapper.last("LIMIT 10");
                List<FeeAccrualFeeMapping> mappings = feeAccrualFeeMappingMapper.selectList(queryWrapper);
                feeMapping = mappings.stream()
                        .filter(m -> isUnitEmpty(m.getUnit()))
                        .findFirst()
                        .orElse(null);
            } else {
                // billingUnit 不为空时，在SQL中精确匹配
                queryWrapper.eq(FeeAccrualFeeMapping::getUnit, billingUnit)
                        .last("LIMIT 1");
                feeMapping = feeAccrualFeeMappingMapper.selectOne(queryWrapper);
            }
            
            if (feeMapping != null && StrUtil.isNotBlank(feeMapping.getBsqFeeCode())) {
                billIdToBsqFeeCodeMap.put(bill.getId(), feeMapping.getBsqFeeCode());
            }
        }

        return billIdToBsqFeeCodeMap;
    }
    
    /**
     * 判断 unit 是否为空
     * 空值包括：null、空字符串、"/"
     * 
     * @param unit 计费单位
     * @return true 如果 unit 为空，false 否则
     */
    private boolean isUnitEmpty(String unit) {
        return StrUtil.isBlank(unit) || "/".equals(unit);
    }
}

