package org.bsq.tms.fee.modules.accrual.service.handler;


import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.beust.jcommander.internal.Sets;
import com.google.common.collect.Maps;
import org.apache.commons.lang3.StringUtils;
import org.bsq.tms.fee.common.constants.RedisKeys;
import org.bsq.tms.fee.modules.accrual.domain.entity.FeeAccrualFeeMapping;
import org.bsq.tms.fee.modules.accrual.domain.entity.FeeAccrualFeeMappingCategory;
import org.bsq.tms.fee.modules.accrual.domain.vo.AccrualDetailListVO;
import org.bsq.tms.fee.modules.accrual.service.FeeMappingCategoryAppService;
import org.bsq.tms.fee.modules.accrual.service.IFeeAccrualFeeMappingCategoryService;
import org.bsq.tms.fee.modules.accrual.service.IFeeMappingService;
import org.bsq.tms.fee.modules.base.domain.dto.BaseChannelShopDTO;
import org.bsq.tms.fee.modules.base.domain.dto.BaseImsWarehouseDTO;
import org.bsq.tms.fee.modules.base.domain.entity.*;
import org.bsq.tms.fee.modules.base.service.*;
import org.jeecg.bestqi.dict.DictHandler;
import org.jeecg.common.util.RedisUtil;
import org.springframework.stereotype.Component;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Component
@Slf4j
@RequiredArgsConstructor
public class AccrualDetailEnrichmentHandler {

    private final static String ACCRUAL_ERROR_STATUS = "accrual_error_status";

    private final long CACHE_TTL_SECONDS = 1800L; // 30min

    private final IBaseSystemGoodsService baseSystemGoodsService;
    private final IBaseChannelShopService baseChannelShopService;
    private final IBaseSupplierService supplierService;
    private final IBasePlatformChannelService platformChannelService;
    private final IFeeMappingService feeMappingService;
    private final FeeMappingCategoryAppService feeMappingCategoryAppService;
    private final IBaseTransportModeService baseTransportModeService;
    private final IBaseShippingMethodService baseShippingMethodService;
    private final IFeeAccrualFeeMappingCategoryService feeAccrualFeeMappingCategoryService;
    private final IBaseCountryService baseCountryService;
    private final DictHandler dictHandler;
    private final IBaseImsWarehouseService baseImsWarehouseService;
    private final RedisUtil redisUtil;

    public void enrichAccrualDetails(List<AccrualDetailListVO> detailVOList) {
        if (CollUtil.isEmpty(detailVOList)) {
            return;
        }
        // 1. 批量查询各种映射关系
        AccrualDetailMappings mappings = buildMappings(detailVOList);

        // 2. 填充数据到每个明细VO
        fillDetailData(detailVOList, mappings);
    }

    /**
     * 构建各种映射关系（基于明细数据提取code）
     */
    public AccrualDetailMappings buildMappings(List<AccrualDetailListVO> detailVOList) {
        AccrualDetailMappings mappings = new AccrualDetailMappings();

        // 查询销售渠道
        Set<String> itemCodes =
                detailVOList.stream().map(AccrualDetailListVO::getItemCode).collect(Collectors.toSet());
        if (CollUtil.isNotEmpty(itemCodes)) {
            mappings.goodsMap = getBatchFromCache(RedisKeys.REDIS_KEY_GOODS, itemCodes,
                    missing -> baseSystemGoodsService.list(new LambdaQueryWrapper<BaseSystemGoods>().select(
                            BaseSystemGoods::getSku,
                            BaseSystemGoods::getProductLine,
                            BaseSystemGoods::getOldSku,
                            BaseSystemGoods::getBigType,
                            BaseSystemGoods::getSmallType,
                            BaseSystemGoods::getInnerBoxLong,
                            BaseSystemGoods::getInnerBoxWide,
                            BaseSystemGoods::getInnerBoxHeight,
                            BaseSystemGoods::getInnerBoxLongInch,
                            BaseSystemGoods::getInnerBoxWideInch,
                            BaseSystemGoods::getInnerBoxHeightInch,
                            BaseSystemGoods::getInnerBoxGrossWeightLbs
                    ).in(BaseSystemGoods::getSku, missing)),
                    list -> list.stream()
                            .collect(Collectors.toMap(BaseSystemGoods::getSku, Function.identity(), (a, b) -> a)),
                    null);
        }

        // 店铺信息查询
        Set<String> shopCodes = detailVOList.stream().map(AccrualDetailListVO::getShopCode).filter(StrUtil::isNotBlank)
                .collect(Collectors.toSet());
        if (CollUtil.isNotEmpty(shopCodes)) {
            mappings.shopMap = getBatchFromCache(RedisKeys.REDIS_KEY_SHOP, shopCodes,
                    baseChannelShopService::queryShopCompanyByShopCodes,
                    list -> list.stream().collect(Collectors.toMap(BaseChannelShopDTO::getShopCode, Function.identity(), (a, b) -> a)),
                    null);
        }
        // 服务商查询
        Set<String> serviceProviders =
                detailVOList.stream().map(AccrualDetailListVO::getServiceProvider).collect(Collectors.toSet());
        if (CollUtil.isNotEmpty(serviceProviders)) {
            mappings.supplierMap = getBatchFromCache(RedisKeys.REDIS_KEY_SUPPLIER, serviceProviders,
                    missing -> supplierService
                            .list(new LambdaQueryWrapper<BaseSupplier>().in(BaseSupplier::getSpCode, missing).select(
                                    BaseSupplier::getSpCode,
                                    BaseSupplier::getSpName
                            )),
                    list -> list.stream()
                            .collect(Collectors.toMap(BaseSupplier::getSpCode, Function.identity(), (a, b) -> a)),
                    null);
        }

        // 查询销售渠道
        Set<String> channelCodes =
                detailVOList.stream().map(AccrualDetailListVO::getChannel).collect(Collectors.toSet());
        if (CollUtil.isNotEmpty(channelCodes)) {
            mappings.channelMap = getBatchFromCache(RedisKeys.REDIS_KEY_CHANNEL, channelCodes,
                    platformChannelService::getByChannelCodes,
                    list -> list.stream()
                            .collect(Collectors.toMap(BasePlatformChannel::getChannelCode, Function.identity(), (a, b) -> a)),
                    null);
        }

        // 费用映射查询 需要用warehouse
        Set<String> warehouseCodes =
                detailVOList.stream().map(AccrualDetailListVO::getWarehouseCode).collect(Collectors.toSet());
        if (CollUtil.isNotEmpty(warehouseCodes)) {
            mappings.feeGroupMap = getBatchFromCache(RedisKeys.REDIS_KEY_FEE_MAPPING, warehouseCodes,
                    feeMappingService::getListBySpCode,
                    list -> list.stream().collect(Collectors.groupingBy(FeeAccrualFeeMapping::getSpCode)),
                    Collections.emptyList());
            mappings.imsWarehouseMap = getBatchFromCache(RedisKeys.REDIS_KEY_WAREHOUSE, warehouseCodes,
                    baseImsWarehouseService::queryMainByWarehouseCodes,
                    list -> list.stream().collect(Collectors.toMap(BaseImsWarehouseDTO::getWarehouseCode, Function.identity(), (a, b) -> a)),
                    null);
        }

        // 费用分类查询
        Set<String> categoryCodes = new HashSet<>();
        // 一级费用分类
        categoryCodes
                .addAll(detailVOList.stream().map(AccrualDetailListVO::getFeeTypeLevel1).collect(Collectors.toSet()));
        // 二级费用分类
        categoryCodes
                .addAll(detailVOList.stream().map(AccrualDetailListVO::getFeeTypeLevel2).collect(Collectors.toSet()));
        // 三级费用分类
        categoryCodes
                .addAll(detailVOList.stream().map(AccrualDetailListVO::getFeeTypeLevel3).collect(Collectors.toSet()));

        // 业务分类查询
        // 一级业务分类
        categoryCodes
                .addAll(detailVOList.stream().map(AccrualDetailListVO::getBizTypeLevel1).collect(Collectors.toSet()));
        // 二级业务分类
        categoryCodes
                .addAll(detailVOList.stream().map(AccrualDetailListVO::getBizTypeLevel2).collect(Collectors.toSet()));
        // 三级业务分类
        categoryCodes
                .addAll(detailVOList.stream().map(AccrualDetailListVO::getBizTypeLevel3).collect(Collectors.toSet()));

        if (CollUtil.isNotEmpty(categoryCodes)) {
            mappings.categoryMap = getBatchFromCache(RedisKeys.REDIS_KEY_CATEGORY, categoryCodes,
                    feeMappingCategoryAppService::getCategoryList,
                    list -> list.stream().collect(
                            Collectors.toMap(FeeAccrualFeeMappingCategory::getCategoryCode, Function.identity(), (a, b) -> a)),
                    null);
        }

        // 运输方式
        Set<String> transportMethods =
                detailVOList.stream().map(AccrualDetailListVO::getTransportMode).collect(Collectors.toSet());
        if (CollUtil.isNotEmpty(transportMethods)) {
            mappings.transportModeMap = getBatchFromCache(RedisKeys.REDIS_KEY_TRANSPORT_MODE, transportMethods,
                    baseTransportModeService::getByTransportModeCodes,
                    list -> list.stream()
                            .collect(Collectors.toMap(BaseTransportMode::getTransportCode, Function.identity(), (a, b) -> a)),
                    null);
        }

        // 物流渠道
        Set<String> shipCodes =
                detailVOList.stream().map(AccrualDetailListVO::getTransportChannel).collect(Collectors.toSet());
        if (CollUtil.isNotEmpty(shipCodes)) {
            mappings.shippingMethodMap = getBatchFromCache(RedisKeys.REDIS_KEY_SHIP_METHOD, shipCodes,
                    missing -> baseShippingMethodService
                            .list(new LambdaQueryWrapper<BaseShippingMethod>().in(BaseShippingMethod::getScCode, missing).select(
                                    BaseShippingMethod::getScCode,
                                    BaseShippingMethod::getScName
                            )),
                    list -> list.stream()
                            .collect(Collectors.toMap(BaseShippingMethod::getScCode, Function.identity(), (a, b) -> a)),
                    null);
        }

        List<BaseCountry> countries = baseCountryService.list(new LambdaQueryWrapper<BaseCountry>().select(
                BaseCountry::getCountryIso2,
                BaseCountry::getCurrencyCode
        ).eq(BaseCountry::getIsActive, 1));
        mappings.countryMap = countries.stream()
                .filter(method -> StrUtil.isNotBlank(method.getCountryIso2()))
                .collect(Collectors.toMap(BaseCountry::getCountryIso2, Function.identity(), (a, b) -> a));
        return mappings;
    }

    /**
     * 构建所有映射关系（查询全量数据，用于导出场景）
     */
    public AccrualDetailMappings buildMappingsForAll() {
        AccrualDetailMappings mappings = new AccrualDetailMappings();
        // 字典表
        mappings.dictTextMap = dictHandler.queryDictCodeToItemValueToTextByCodeList(Collections.singletonList(ACCRUAL_ERROR_STATUS));
        // 商品信息查询 - 查询全量
        List<BaseSystemGoods> allGoods = baseSystemGoodsService.list(new LambdaQueryWrapper<BaseSystemGoods>().select(
                BaseSystemGoods::getSku,
                BaseSystemGoods::getProductLine,
                BaseSystemGoods::getBigType,
                BaseSystemGoods::getSmallType,
                BaseSystemGoods::getOldSku,
                BaseSystemGoods::getInnerBoxLong,
                BaseSystemGoods::getInnerBoxWide,
                BaseSystemGoods::getInnerBoxHeight,
                BaseSystemGoods::getInnerBoxLongInch,
                BaseSystemGoods::getInnerBoxWideInch,
                BaseSystemGoods::getInnerBoxHeightInch,
                BaseSystemGoods::getInnerBoxGrossWeightLbs
        ));
        mappings.goodsMap = allGoods.stream()
                .filter(goods -> StrUtil.isNotBlank(goods.getSku()))
                .collect(Collectors.toMap(BaseSystemGoods::getSku, Function.identity(), (a, b) -> a));

        // 店铺信息查询 - 查询全量
        List<BaseChannelShopDTO> allShops = baseChannelShopService.queryShopCompanyByShopCodes(Sets.newHashSet());
        mappings.shopMap = allShops.stream().collect(Collectors.toMap(BaseChannelShopDTO::getShopCode, Function.identity(), (a, b) -> a));
        // 服务商查询 - 查询全量
        List<BaseSupplier> allSuppliers = supplierService.list(new LambdaQueryWrapper<BaseSupplier>().select(
                BaseSupplier::getSpCode,
                BaseSupplier::getSpName
        ));
        mappings.supplierMap = allSuppliers.stream()
                .filter(supplier -> StrUtil.isNotBlank(supplier.getSpCode()))
                .collect(Collectors.toMap(BaseSupplier::getSpCode, Function.identity(), (a, b) -> a));

        // 查询销售渠道 - 查询全量
        List<BasePlatformChannel> allChannels = platformChannelService.list(new LambdaQueryWrapper<BasePlatformChannel>().select(
                BasePlatformChannel::getChannelCode,
                BasePlatformChannel::getChannelName
        ));
        mappings.channelMap = allChannels.stream()
                .filter(channel -> StrUtil.isNotBlank(channel.getChannelCode()))
                .collect(Collectors.toMap(BasePlatformChannel::getChannelCode, Function.identity(), (a, b) -> a));
        // 费用映射查询 - 查询全量
        List<FeeAccrualFeeMapping> allFeeMappings = feeMappingService.list(new LambdaQueryWrapper<FeeAccrualFeeMapping>().select(
                FeeAccrualFeeMapping::getBsqFeeCode,
                FeeAccrualFeeMapping::getFeeName,
                FeeAccrualFeeMapping::getSpCode
        ));
        mappings.feeGroupMap = allFeeMappings.stream()
                .filter(mapping -> StrUtil.isNotBlank(mapping.getSpCode()))
                .collect(Collectors.groupingBy(FeeAccrualFeeMapping::getSpCode));
        // 费用分类查询 - 查询全量（getCategoryList 传入空集合会查询所有）
        List<FeeAccrualFeeMappingCategory> allCategories = feeAccrualFeeMappingCategoryService.list(new LambdaQueryWrapper<FeeAccrualFeeMappingCategory>()
                .select(FeeAccrualFeeMappingCategory::getCategoryCode, FeeAccrualFeeMappingCategory::getCategoryName)
                .eq(FeeAccrualFeeMappingCategory::getIsDeleted, 0));
        mappings.categoryMap = allCategories.stream()
                .filter(category -> StrUtil.isNotBlank(category.getCategoryCode()))
                .collect(Collectors.toMap(FeeAccrualFeeMappingCategory::getCategoryCode, Function.identity(), (a, b) -> a));
        // 运输方式 - 查询全量
        List<BaseTransportMode> allTransportModes = baseTransportModeService.list(new LambdaQueryWrapper<BaseTransportMode>()
                .select(BaseTransportMode::getTransportCode, BaseTransportMode::getTransportName));
        mappings.transportModeMap = allTransportModes.stream()
                .filter(mode -> StrUtil.isNotBlank(mode.getTransportCode()))
                .collect(Collectors.toMap(BaseTransportMode::getTransportCode, Function.identity(), (a, b) -> a));
        // 物流渠道 - 查询全量
        List<BaseShippingMethod> allShippingMethods = baseShippingMethodService.list(new LambdaQueryWrapper<BaseShippingMethod>().select(
                BaseShippingMethod::getScCode,
                BaseShippingMethod::getScName
        ));
        mappings.shippingMethodMap = allShippingMethods.stream()
                .filter(method -> StrUtil.isNotBlank(method.getScCode()))
                .collect(Collectors.toMap(BaseShippingMethod::getScCode, Function.identity(), (a, b) -> a));
        List<BaseImsWarehouseDTO> allWarehouses = baseImsWarehouseService.queryMainByWarehouseCodes(Sets.newHashSet());
        mappings.imsWarehouseMap = allWarehouses.stream()
                .filter(method -> StrUtil.isNotBlank(method.getWarehouseCode()))
                .collect(Collectors.toMap(BaseImsWarehouseDTO::getWarehouseCode, Function.identity(), (a, b) -> a));
        List<BaseCountry> countries = baseCountryService.list(new LambdaQueryWrapper<BaseCountry>().select(
                BaseCountry::getCountryIso2,
                BaseCountry::getCurrencyCode
        ).eq(BaseCountry::getIsActive, 1));
        mappings.countryMap = countries.stream()
                .filter(method -> StrUtil.isNotBlank(method.getCountryIso2()))
                .collect(Collectors.toMap(BaseCountry::getCountryIso2, Function.identity(), (a, b) -> a));
        return mappings;
    }

    /**
     * 填充明细数据
     */
    public void fillDetailData(List<AccrualDetailListVO> detailVOList, AccrualDetailMappings mappings) {
        for (AccrualDetailListVO detailVO : detailVOList) {
            // 填充商品信息
            fillGoodsInfo(detailVO, mappings.goodsMap);

            // 填充店铺信息
            fillShopInfo(detailVO, mappings.shopMap);

            // 填充服务商信息
            fillSupplierInfo(detailVO, mappings.supplierMap);

            // 填充销售渠道信息
            fillChannelInfo(detailVO, mappings.channelMap);

            // 填充业务分类信息
            fillBizCategoryInfo(detailVO, mappings.categoryMap);

            // 填充费用分类信息
            fillFeeCategoryInfo(detailVO, mappings.categoryMap);

            // 填充运输方式信息
            fillTransportModeInfo(detailVO, mappings.transportModeMap);

            // 填充费用映射信息
            fillFeeMappingInfo(detailVO, mappings.feeGroupMap);

            // 填充物流渠道信息
            fillShippingMethodInfo(detailVO, mappings.shippingMethodMap);

            fillCurrency(detailVO, mappings.imsWarehouseMap, mappings.countryMap);

            // 填充计提状态
            detailVO.setIsAccrual("SUCCESS".equals(detailVO.getStatus()) ? "已计提" : "待计提");

            // 填充异常枚举
//            if (mappings.dictTextMap.get(ACCRUAL_ERROR_STATUS) != null) {
//                detailVO.setIssueType(mappings.dictTextMap.get(ACCRUAL_ERROR_STATUS).get(detailVO.getIssueType()));
//            }
        }
    }

    private void fillCurrency(AccrualDetailListVO detailVO, Map<String, BaseImsWarehouseDTO> imsWarehouseMap, Map<String, BaseCountry> countryMap) {
        if (StringUtils.isNotBlank(detailVO.getWarehouseCode())) {
            BaseImsWarehouseDTO warehouse = imsWarehouseMap.get(detailVO.getWarehouseCode());
            if (Objects.nonNull(warehouse) && StringUtils.isNotBlank(warehouse.getCountryIso2())) {
                BaseCountry country = countryMap.get(warehouse.getCountryIso2());
                if (Objects.nonNull(country) && StringUtils.isNotBlank(country.getCurrencyCode())) {
                    detailVO.setCurrency(country.getCurrencyCode());
                }
            }
        }
    }

    private void fillGoodsInfo(AccrualDetailListVO detailVO, Map<String, BaseSystemGoods> goodsMap) {
        if (StrUtil.isNotBlank(detailVO.getItemCode())) {
            BaseSystemGoods goods = goodsMap.get(detailVO.getItemCode());
            if (goods != null) {
                detailVO.setProductLine(goods.getProductLine());
                detailVO.setCategoryLevel1(goods.getBigType());
                detailVO.setCategoryLevel3(goods.getSmallType());
                detailVO.setProductLength(goods.getInnerBoxLong());
                detailVO.setProductWidth(goods.getInnerBoxWide());
                detailVO.setProductHeight(goods.getInnerBoxHeight());
                detailVO.setProductSpecification(calculateProductSpecification(goods));
                detailVO.setLengthUnit("cm");
                detailVO.setWeightUnit("kg");
            }
        }
    }

    /**
     * 计算产品规格
     * 根据内盒包装尺寸和重量判断产品规格类型
     *
     * @param goods 商品信息
     * @return 产品规格字符串，如果数据不完整则返回空字符串
     */
    private String calculateProductSpecification(BaseSystemGoods goods) {
        BigDecimal length = goods.getInnerBoxLongInch();
        BigDecimal width = goods.getInnerBoxWideInch();
        BigDecimal height = goods.getInnerBoxHeightInch();
        BigDecimal weight = goods.getInnerBoxGrossWeightLbs();

        // 如果关键数据为空，返回空字符串
        if (length == null || width == null || height == null || weight == null) {
            return "";
        }

        // 向上取整
        length = length.setScale(0, RoundingMode.CEILING);
        width = width.setScale(0, RoundingMode.CEILING);
        height = height.setScale(0, RoundingMode.CEILING);
        weight = weight.setScale(0, RoundingMode.CEILING);

        // 计算最长边（长宽高中最大的）
        BigDecimal maxSide = length.max(width).max(height);

        // 计算体积 = 长 * 宽 * 高
        BigDecimal volume = length.multiply(width).multiply(height);

        // 计算围长 = 长 + 2 * (宽 + 高)
        BigDecimal girth = length.add(width.add(height).multiply(new BigDecimal("2")));

        // 定义常量
        BigDecimal FORTY_EIGHT = new BigDecimal("48");
        BigDecimal THIRTY = new BigDecimal("30");
        BigDecimal NINETY_SIX = new BigDecimal("96");
        BigDecimal ONE_HUNDRED_FIVE = new BigDecimal("105");
        BigDecimal ONE_HUNDRED_THIRTY = new BigDecimal("130");
        BigDecimal TEN = new BigDecimal("10");
        BigDecimal THIRTY_LB = new BigDecimal("30");
        BigDecimal FIFTY = new BigDecimal("50");
        BigDecimal ONE_HUNDRED_TEN = new BigDecimal("110");
        BigDecimal VOLUME_10368 = new BigDecimal("10368");
        BigDecimal VOLUME_17280 = new BigDecimal("17280");

        // 判断逻辑：按优先级从高到低判断

        // 1. 判断 "OS"：最长边>96inch 或围长>130inch 或体积 > 17280 inch³ 或重量 > 110lb
        if (maxSide.compareTo(NINETY_SIX) > 0
                || girth.compareTo(ONE_HUNDRED_THIRTY) > 0
                || volume.compareTo(VOLUME_17280) > 0
                || weight.compareTo(ONE_HUNDRED_TEN) > 0) {
            return "OS";
        }

        // 2. 判断 "AHS-重"：重量>50lb 且最长边<=96inch 且围长<=130inch 且体积 < 17280 inch³ 且重量 < 110lb
        if (weight.compareTo(FIFTY) > 0
                && maxSide.compareTo(NINETY_SIX) <= 0
                && girth.compareTo(ONE_HUNDRED_THIRTY) <= 0
                && volume.compareTo(VOLUME_17280) < 0
                && weight.compareTo(ONE_HUNDRED_TEN) < 0) {
            return "AHS-重";
        }

        // 3. 判断 "AHS-尺寸"：(最长边>48inch或宽>30inch或围长>105inch或体积 > 10368 inch³) 且重量<=50lb
        if ((maxSide.compareTo(FORTY_EIGHT) > 0
                || width.compareTo(THIRTY) > 0
                || girth.compareTo(ONE_HUNDRED_FIVE) > 0
                || volume.compareTo(VOLUME_10368) > 0)
                && weight.compareTo(FIFTY) <= 0) {
            return "AHS-尺寸";
        }

        // 4. 判断标件类型：最长边<=48inch 且宽<=30inch 且围长<=105inch 且体积 < 10368 inch³
        if (maxSide.compareTo(FORTY_EIGHT) <= 0
                && width.compareTo(THIRTY) <= 0
                && girth.compareTo(ONE_HUNDRED_FIVE) <= 0
                && volume.compareTo(VOLUME_10368) < 0) {

            // 根据重量判断标件类型
            if (weight.compareTo(TEN) <= 0) {
                return "标件0-10";
            } else if (weight.compareTo(THIRTY_LB) <= 0) {
                return "标件10-30";
            } else if (weight.compareTo(FIFTY) <= 0) {
                return "标件30-50";
            }
        }

        // 如果都不匹配，返回空字符串
        return "";
    }

    private void fillShopInfo(AccrualDetailListVO detailVO, Map<String, BaseChannelShopDTO> shopMap) {
        if (StrUtil.isNotBlank(detailVO.getShopCode())) {
            BaseChannelShopDTO shop = shopMap.get(detailVO.getShopCode());
            if (shop != null) {
                detailVO.setShopName(shop.getShopName());
                detailVO.setShopMainBody(shop.getRegisteredCompany());
            }
        }
    }

    private void fillSupplierInfo(AccrualDetailListVO detailVO, Map<String, BaseSupplier> supplierMap) {
        if (StrUtil.isNotBlank(detailVO.getServiceProvider())) {
            BaseSupplier supplier = supplierMap.get(detailVO.getServiceProvider());
            if (supplier != null) {
                detailVO.setServiceProvider(supplier.getSpName());
            }
        }
    }

    private void fillChannelInfo(AccrualDetailListVO detailVO, Map<String, BasePlatformChannel> channelMap) {
        if (StrUtil.isNotBlank(detailVO.getChannel())) {
            BasePlatformChannel channel = channelMap.get(detailVO.getChannel());
            if (channel != null) {
                detailVO.setChannel(channel.getChannelName());
            }
        }
    }

    private void fillBizCategoryInfo(AccrualDetailListVO detailVO,
                                     Map<String, FeeAccrualFeeMappingCategory> categoryMap) {
        // 一级业务分类
        if (StrUtil.isNotBlank(detailVO.getBizTypeLevel1())) {
            FeeAccrualFeeMappingCategory bizTypeLevel1 = categoryMap.get(detailVO.getBizTypeLevel1());
            if (bizTypeLevel1 != null) {
                detailVO.setBizTypeLevel1(bizTypeLevel1.getCategoryName());
            }
        }

        // 二级业务分类
        if (StrUtil.isNotBlank(detailVO.getBizTypeLevel2())) {
            FeeAccrualFeeMappingCategory bizTypeLevel2 = categoryMap.get(detailVO.getBizTypeLevel2());
            if (bizTypeLevel2 != null) {
                detailVO.setBizTypeLevel2(bizTypeLevel2.getCategoryName());
            }
        }

        // 三级业务分类
        if (StrUtil.isNotBlank(detailVO.getBizTypeLevel3())) {
            FeeAccrualFeeMappingCategory bizTypeLevel3 = categoryMap.get(detailVO.getBizTypeLevel3());
            if (bizTypeLevel3 != null) {
                detailVO.setBizTypeLevel3(bizTypeLevel3.getCategoryName());
            }
        }
    }

    private void fillFeeCategoryInfo(AccrualDetailListVO detailVO,
                                     Map<String, FeeAccrualFeeMappingCategory> categoryMap) {
        // 费用大类
        if (StrUtil.isNotBlank(detailVO.getFeeTypeLevel1())) {
            FeeAccrualFeeMappingCategory feeTypeLevel1 = categoryMap.get(detailVO.getFeeTypeLevel1());
            detailVO.setFeeTypeLevel1(feeTypeLevel1 == null ? detailVO.getFeeTypeLevel1() : feeTypeLevel1.getCategoryName());
        }

        // 费用中类
        if (StrUtil.isNotBlank(detailVO.getFeeTypeLevel2())) {
            FeeAccrualFeeMappingCategory feeTypeLevel2 = categoryMap.get(detailVO.getFeeTypeLevel2());
            detailVO.setFeeTypeLevel2(feeTypeLevel2 == null ? detailVO.getFeeTypeLevel2() : feeTypeLevel2.getCategoryName());
        }

        // 费用小类
        if (StrUtil.isNotBlank(detailVO.getFeeTypeLevel3())) {
            FeeAccrualFeeMappingCategory feeTypeLevel3 = categoryMap.get(detailVO.getFeeTypeLevel3());
            detailVO.setFeeTypeLevel3(feeTypeLevel3 == null ? detailVO.getFeeTypeLevel3() : feeTypeLevel3.getCategoryName());
        }
    }

    private void fillTransportModeInfo(AccrualDetailListVO detailVO, Map<String, BaseTransportMode> transportModeMap) {
        if (StrUtil.isNotBlank(detailVO.getTransportMode())) {
            BaseTransportMode transportMode = transportModeMap.get(detailVO.getTransportMode());
            detailVO.setTransportMode(transportMode == null ? detailVO.getTransportMode() : transportMode.getTransportName());
        }
    }

    private void fillFeeMappingInfo(AccrualDetailListVO detailVO, Map<String, List<FeeAccrualFeeMapping>> feeGroupMap) {
        if (StrUtil.isNotBlank(detailVO.getFeeDimension())) {
            List<FeeAccrualFeeMapping> feeMappings = feeGroupMap.get(detailVO.getWarehouseCode());
            if (CollUtil.isNotEmpty(feeMappings)) {
                FeeAccrualFeeMapping feeAccrualFeeMapping = feeMappings.stream()
                        .filter(item -> item.getBsqFeeCode().equals(detailVO.getFeeDimension())).findFirst().orElse(null);
                detailVO.setFeeDimension(feeAccrualFeeMapping == null ? null : feeAccrualFeeMapping.getFeeName());
            }
        }
    }

    private void fillShippingMethodInfo(AccrualDetailListVO detailVO,
                                        Map<String, BaseShippingMethod> shippingMethodMap) {
        if (StrUtil.isNotBlank(detailVO.getTransportChannel())) {
            BaseShippingMethod baseShippingMethod = shippingMethodMap.get(detailVO.getTransportChannel());
            detailVO.setTransportChannel(baseShippingMethod == null ? null : baseShippingMethod.getScName());
        }
    }

    /**
     * 映射关系数据容器
     */
    public static class AccrualDetailMappings {
        Map<String, Map<String, String>> dictTextMap = Maps.newHashMap();
        Map<String, BaseSystemGoods> goodsMap = Maps.newHashMap();
        Map<String, BaseChannelShopDTO> shopMap = Maps.newHashMap();
        Map<String, BaseSupplier> supplierMap = Maps.newHashMap();
        Map<String, BasePlatformChannel> channelMap = Maps.newHashMap();
        Map<String, FeeAccrualFeeMappingCategory> categoryMap = Maps.newHashMap();
        Map<String, BaseTransportMode> transportModeMap = Maps.newHashMap();
        Map<String, List<FeeAccrualFeeMapping>> feeGroupMap = Maps.newHashMap();
        Map<String, BaseShippingMethod> shippingMethodMap = Maps.newHashMap();
        Map<String, BaseImsWarehouseDTO> imsWarehouseMap = Maps.newHashMap();
        Map<String, BaseCountry> countryMap = Maps.newHashMap();
    }

    private <T, R> Map<String, R> getBatchFromCache(String redisKey, Set<String> codes,
                                                    Function<Set<String>, List<T>> dbFetcher,
                                                    Function<List<T>, Map<String, R>> aggregator, R emptyPlaceholder) {
        Map<String, R> result = new HashMap<>();
        Set<String> missing = new HashSet<>();
        // 过滤空 key，避免 Redis hash key 为空导致异常
        Set<String> filteredCodes = codes.stream().filter(StrUtil::isNotBlank).collect(Collectors.toSet());
        if (CollUtil.isEmpty(filteredCodes)) {
            return result;
        }
        for (String code : filteredCodes) {
            @SuppressWarnings("unchecked")
            R val = (R) redisUtil.hget(redisKey, code);
            if (val != null) {
                result.put(code, val);
            } else {
                missing.add(code);
            }
        }
        if (CollUtil.isNotEmpty(missing)) {
            List<T> loaded = dbFetcher.apply(missing);
            if (CollUtil.isNotEmpty(loaded)) {
                Map<String, R> aggregated = aggregator.apply(loaded);
                aggregated.forEach((k, v) -> {
                    result.put(k, v);
                    redisUtil.hset(redisKey, k, v, CACHE_TTL_SECONDS);
                });
            }
            missing.stream().filter(k -> StrUtil.isNotBlank(k) && !result.containsKey(k)).forEach(k -> {
                if (emptyPlaceholder != null) {
                    result.put(k, emptyPlaceholder);
                }
                redisUtil.hset(redisKey, k, emptyPlaceholder, CACHE_TTL_SECONDS);
            });
        }
        Map<String, R> subset = new HashMap<>();
        for (String code : filteredCodes) {
            if (result.containsKey(code)) {
                subset.put(code, result.get(code));
            }
        }
        return subset;
    }
}
