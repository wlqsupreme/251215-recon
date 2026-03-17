package org.bsq.tms.fee.modules.accrual.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.fee.modules.accrual.service.ManualEntryImportDataService;
import org.bsq.tms.fee.modules.base.domain.entity.*;
import org.bsq.tms.fee.modules.base.service.*;
import org.bsq.tms.fee.modules.base.mapper.SysDictMapper;
import org.jeecg.bestqi.dict.DictHandler;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * 费用补录导入数据服务实现
 *
 * @author tms
 * @since 2025-11-19
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ManualEntryImportDataServiceImpl implements ManualEntryImportDataService {

    private final IBaseCountryService baseCountryService;
    private final IBaseWarehouseService baseWarehouseService;
    private final IBasePlatformChannelService basePlatformChannelService;
    private final IBaseChannelShopService baseChannelShopService;
    private final IBaseSystemGoodsService baseSystemGoodsService;
    private final IBaseOverseaSkuMappingService baseOverseaSkuMappingService;
    private final ISysDictService dictService;
    private final DictHandler dictHandler;
    private final SysDictMapper sysDictMapper;
    public static final String DICT_CURRENT = "currency";
    public static final String DICT_UNIT = "price_card_billing_unit";

    @Override
    public Map<String, String> getCountryMapping() {
        Map<String, String> mapping = new HashMap<>();

        try {
            // 查询所有激活的国家数据
            LambdaQueryWrapper<BaseCountry> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(BaseCountry::getIsActive, 1);
            List<BaseCountry> countries = baseCountryService.list(queryWrapper);

            for (BaseCountry country : countries) {
                // 中文名映射到英文代码
                if (StrUtil.isNotBlank(country.getCountryCn()) && StrUtil.isNotBlank(country.getCountryIso2())) {
                    mapping.put(country.getCountryCn(), country.getCountryIso2());
                }
                // 英文名映射到英文代码
                if (StrUtil.isNotBlank(country.getCountryEn()) && StrUtil.isNotBlank(country.getCountryIso2())) {
                    mapping.put(country.getCountryEn(), country.getCountryIso2());
                }
                // 英文代码映射到自己
                if (StrUtil.isNotBlank(country.getCountryIso2())) {
                    mapping.put(country.getCountryIso2(), country.getCountryIso2());
                }
            }

            log.info("获取国家映射完成，共 {} 个", mapping.size());
        } catch (Exception e) {
            log.error("获取国家映射失败", e);
        }

        return mapping;
    }

    @Override
    public Map<String, String> getWarehouseMapping() {
        Map<String, String> mapping = new HashMap<>();

        try {
            // 查询所有可用的仓库数据
            LambdaQueryWrapper<BaseWarehouse> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(BaseWarehouse::getWarehouseStatus, 1); // 1=可用
            List<BaseWarehouse> warehouses = baseWarehouseService.list(queryWrapper);

            for (BaseWarehouse warehouse : warehouses) {
                if (StrUtil.isNotBlank(warehouse.getWarehouseDesc()) &&
                        StrUtil.isNotBlank(warehouse.getWarehouseCode())) {
                    mapping.put(warehouse.getWarehouseDesc(), warehouse.getWarehouseCode());
                }
                // 仓库代码映射到自己
                if (StrUtil.isNotBlank(warehouse.getWarehouseCode())) {
                    mapping.put(warehouse.getWarehouseCode(), warehouse.getWarehouseCode());
                }
            }

            log.info("获取仓库映射完成，共 {} 个", mapping.size());
        } catch (Exception e) {
            log.error("获取仓库映射失败", e);
        }

        return mapping;
    }

    @Override
    public Map<String, String> getChannelMapping() {
        Map<String, String> mapping = new HashMap<>();

        try {
            // 查询所有销售渠道数据
            List<BasePlatformChannel> channels = basePlatformChannelService.list();

            for (BasePlatformChannel channel : channels) {
                if (StrUtil.isNotBlank(channel.getChannelName()) &&
                        StrUtil.isNotBlank(channel.getChannelCode())) {
                    mapping.put(channel.getChannelName(), channel.getChannelCode());
                }
                // 渠道代码映射到自己
                if (StrUtil.isNotBlank(channel.getChannelCode())) {
                    mapping.put(channel.getChannelCode(), channel.getChannelCode());
                }
            }

            log.info("获取销售渠道映射完成，共 {} 个", mapping.size());
        } catch (Exception e) {
            log.error("获取销售渠道映射失败", e);
        }

        return mapping;
    }

    @Override
    public Map<String, String> getShopMapping() {
        Map<String, String> mapping = new HashMap<>();

        try {
            // 查询所有店铺数据
            List<BaseChannelShop> shops = baseChannelShopService.list();

            for (BaseChannelShop shop : shops) {
                if (StrUtil.isNotBlank(shop.getShopName()) &&
                        StrUtil.isNotBlank(shop.getShopCode())) {
                    mapping.put(shop.getShopName(), shop.getShopCode());
                }
                // 店铺代码映射到自己
                if (StrUtil.isNotBlank(shop.getShopCode())) {
                    mapping.put(shop.getShopCode(), shop.getShopCode());
                }
            }

            log.info("获取店铺映射完成，共 {} 个", mapping.size());
        } catch (Exception e) {
            log.error("获取店铺映射失败", e);
        }

        return mapping;
    }

    @Override
    public Set<String> getValidCurrencies() {
        Set<String> currencies = new HashSet<>();

        try {
            // 调用字典服务获取币种数据
            Map<String, Set<String>> dictValuesMap = dictService.getDictCodesMap(Collections.singletonList(DICT_CURRENT));
            //Map<String, Set<String>> dictValuesMap = dictHandler.queryDictCodeToItemValuesByCodeList(Collections.singletonList(DICT_CURRENT));
            Set<String> currencyValues = dictValuesMap.get(DICT_CURRENT);
            if (currencyValues != null) {
                currencies.addAll(currencyValues);
            }

            log.info("获取有效币种完成，共 {} 个", currencies.size());
        } catch (Exception e) {
            log.error("获取有效币种失败", e);
        }

        return currencies;
    }

    @Override
    public Set<String> getValidUnits() {
        Set<String> units = new HashSet<>();

        try {
            // 调用字典服务获取计费单位数据
            Map<String, Set<String>> dictValuesMap = dictService.getDictValuesMap(Collections.singletonList(DICT_UNIT));
            //Map<String, Set<String>> dictValuesMap = dictHandler.queryDictCodeToItemValuesByCodeList(Collections.singletonList(DICT_UNIT));
            Set<String> unitValues = dictValuesMap.get(DICT_UNIT);
            if (unitValues != null) {
                units.addAll(unitValues);
            }

            log.info("获取有效单位完成，共 {} 个", units.size());
        } catch (Exception e) {
            log.error("获取有效单位失败", e);
        }

        return units;
    }

    @Override
    public Map<String, Set<String>> getSkuItemMapping() {
        Map<String, Set<String>> mapping = new HashMap<>();

        try {
            // 从base_oversea_sku_mapping表查询海外仓SKU和item的映射关系
            LambdaQueryWrapper<BaseOverseaSkuMapping> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.isNotNull(BaseOverseaSkuMapping::getOverseasSku)
                    .isNotNull(BaseOverseaSkuMapping::getItem)
                    .ne(BaseOverseaSkuMapping::getOverseasSku, StrUtil.EMPTY)
                    .ne(BaseOverseaSkuMapping::getItem, StrUtil.EMPTY)
                    .select(BaseOverseaSkuMapping::getOverseasSku, BaseOverseaSkuMapping::getItem);

            List<BaseOverseaSkuMapping> orderDetails = baseOverseaSkuMappingService.list(queryWrapper);

            for (BaseOverseaSkuMapping detail : orderDetails) {
                String overseasSku = detail.getOverseasSku();
                String item = detail.getItem();
                if (StrUtil.isNotBlank(overseasSku) && StrUtil.isNotBlank(item)) {
                    mapping.computeIfAbsent(overseasSku, k -> new HashSet<>()).add(item);
                }
            }

            // 同时构建item到所有可能的SKU的反向映射，用于校验item是否存在
            Set<String> allItems = new HashSet<>();
            for (Set<String> items : mapping.values()) {
                allItems.addAll(items);
            }

            log.info("获取海外仓SKU映射完成，共 {} 个SKU，{} 个item", mapping.size(), allItems.size());
        } catch (Exception e) {
            log.error("获取海外仓SKU映射失败", e);
        }

        return mapping;
    }

    @Override
    public String getModelBySkuAndItem(String overseasSku, String item) {
        if (StrUtil.isBlank(overseasSku) || StrUtil.isBlank(item)) {
            return null;
        }

        try {
            // 根据海外仓SKU和item查询model
            LambdaQueryWrapper<BaseOverseaSkuMapping> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(BaseOverseaSkuMapping::getOverseasSku, overseasSku)
                    .eq(BaseOverseaSkuMapping::getItem, item)
                    .eq(BaseOverseaSkuMapping::getMappingStatus, 1) // 启用状态
                    .select(BaseOverseaSkuMapping::getModel)
                    .last("LIMIT 1");

            BaseOverseaSkuMapping mapping = baseOverseaSkuMappingService.getOne(queryWrapper);
            return mapping != null ? mapping.getModel() : null;
        } catch (Exception e) {
            log.error("根据海外仓SKU和item获取model失败，overseasSku: {}, item: {}", overseasSku, item, e);
            return null;
        }
    }
}
