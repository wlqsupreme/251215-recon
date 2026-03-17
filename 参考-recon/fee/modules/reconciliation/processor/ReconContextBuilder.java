package org.bsq.tms.fee.modules.reconciliation.processor;

import cn.hutool.core.util.StrUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.fee.modules.accrual.domain.dto.CarrierInfoDTO;
import org.bsq.tms.fee.modules.accrual.domain.entity.FeeAccrualDetail;
import org.bsq.tms.fee.modules.base.domain.entity.BaseChannelShop;
import org.bsq.tms.fee.modules.base.domain.entity.BaseImsWarehouse;
import org.bsq.tms.fee.modules.base.domain.entity.BaseSystemGoods;
import org.bsq.tms.fee.modules.base.domain.entity.BaseWarehouse;
import org.bsq.tms.fee.modules.reconciliation.domain.dto.ReconDiffThresholdMetricDTO;
import org.bsq.tms.fee.modules.reconciliation.domain.vo.AccrualBatchContext;
import org.bsq.tms.fee.modules.reconciliation.domain.vo.BillBatchContext;
import org.bsq.tms.fee.modules.reconciliation.domain.vo.BillRecordContext;
import org.bsq.tms.fee.modules.storage.domain.entity.StorageBillWide;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.Date;
import java.util.Map;

/**
 * 对账上下文构建器
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ReconContextBuilder {

    private final ReconConfigLoader configLoader;

    /**
     * 构建账单批次上下文
     */
    public BillBatchContext buildBillBatchContext(Map<String, BaseImsWarehouse> imsWarehouseMap,
                                                  Map<String, BaseWarehouse> warehouseMap,
                                                  Map<String, CarrierInfoDTO> carrierInfoMap,
                                                  Map<String, String> orderPostalCodeCache,
                                                  Map<String, BaseSystemGoods> goodsCache,
                                                  Map<String, BaseChannelShop> shopCache,
                                                  Map<String, Map<String, ReconDiffThresholdMetricDTO>> thresholdConfigMap) {
        return new BillBatchContext(
                imsWarehouseMap != null ? imsWarehouseMap : Collections.emptyMap(),
                warehouseMap != null ? warehouseMap : Collections.emptyMap(),
                carrierInfoMap != null ? carrierInfoMap : Collections.emptyMap(),
                orderPostalCodeCache != null ? orderPostalCodeCache : Collections.emptyMap(),
                goodsCache != null ? goodsCache : Collections.emptyMap(),
                shopCache != null ? shopCache : Collections.emptyMap(),
                thresholdConfigMap != null ? thresholdConfigMap : Collections.emptyMap());
    }

    /**
     * 构建计提批次上下文
     */
    public AccrualBatchContext buildAccrualBatchContext(Map<String, BaseImsWarehouse> imsWarehouseMap,
                                                        Map<String, BaseWarehouse> warehouseMap,
                                                        Map<String, CarrierInfoDTO> carrierInfoMap,
                                                        Map<String, String> orderPostalCodeCache,
                                                        Map<String, BaseSystemGoods> goodsCache,
                                                        Map<String, BaseChannelShop> shopCache) {
        return new AccrualBatchContext(
                imsWarehouseMap != null ? imsWarehouseMap : Collections.emptyMap(),
                warehouseMap != null ? warehouseMap : Collections.emptyMap(),
                carrierInfoMap != null ? carrierInfoMap : Collections.emptyMap(),
                orderPostalCodeCache != null ? orderPostalCodeCache : Collections.emptyMap(),
                goodsCache != null ? goodsCache : Collections.emptyMap(),
                shopCache != null ? shopCache : Collections.emptyMap());
    }

//    public BillRecordContext buildBillRecordContext(StorageBillWide bill,
//                                                    FeeAccrualDetail aggregatedAccrual,
//                                                    BillBatchContext batchContext,
//                                                    String accrualDetailIds,
//                                                    String feeTypeLevel1,
//                                                    String feeTypeLevel2,
//                                                    String feeDimension) {
//        String ecmWarehouseCode = null;
//        String bsqWarehouseCode = null;
//        String warehouseCountryCode = null;
//        String ecmVendorCode = null;
//        String payCompany = null;
//
//        if (bill != null && StrUtil.isNotBlank(bill.getWarehouseName())) {
//            BaseImsWarehouse imsWarehouse = batchContext.imsWarehouseMap.get(bill.getWarehouseName());
//            if (imsWarehouse != null) {
//                ecmWarehouseCode = imsWarehouse.getOverseasWarehouseCode();
//                bsqWarehouseCode = imsWarehouse.getWarehouseCode();
//
//                if (StrUtil.isNotBlank(imsWarehouse.getStoreCode())) {
//                    BaseWarehouse baseWarehouse = batchContext.warehouseMap.get(imsWarehouse.getStoreCode());
//                    warehouseCountryCode = baseWarehouse != null ? baseWarehouse.getCountryCode() : null;
//                    CarrierInfoDTO carrierInfo = batchContext.carrierInfoMap.get(imsWarehouse.getStoreCode());
//                    ecmVendorCode = carrierInfo != null ? carrierInfo.getSupplierCode() : null;
//                    payCompany = carrierInfo != null ? carrierInfo.getPayCompanyName() : null;
//                }
//            }
//        }
//
//        // 订单价格分析表邮编（按 system_outbound_no 缓存）
//        String postalCodeFromOrderPrice = null;
//        if (aggregatedAccrual != null && StrUtil.isNotBlank(aggregatedAccrual.getSystemOutboundNo())) {
//            String orderCode = aggregatedAccrual.getSystemOutboundNo();
//            postalCodeFromOrderPrice = batchContext.orderPostalCodeCache.get(orderCode);
//        }
//
//        // 商品主数据 & itemCode（按 item 缓存）
//        BaseSystemGoods baseSystemGoods = null;
//        String itemCode = null;
//        if (aggregatedAccrual != null && StrUtil.isNotBlank(aggregatedAccrual.getItemCode())) {
//            itemCode = aggregatedAccrual.getItemCode();
//            baseSystemGoods = batchContext.goodsCache.get(itemCode);
//        }
//
//        // 店铺主数据（按 shopCode 缓存）
//        BaseChannelShop baseChannelShop = null;
//        if (aggregatedAccrual != null && StrUtil.isNotBlank(aggregatedAccrual.getShopCode())) {
//            String shopCode = aggregatedAccrual.getShopCode();
//            baseChannelShop = batchContext.shopCache.get(shopCode);
//        }
//
//        return new BillRecordContext(ecmWarehouseCode, bsqWarehouseCode, warehouseCountryCode, ecmVendorCode, payCompany,
//                postalCodeFromOrderPrice, baseSystemGoods, baseChannelShop, itemCode, accrualDetailIds,
//                feeTypeLevel1, feeTypeLevel2, feeDimension);
//    }

    /**
     * 构建账单记录上下文（按需查询版本，batchContext为null时按需查询）
     */
    public BillRecordContext buildBillRecordContext(StorageBillWide bill,
                                                    FeeAccrualDetail aggregatedAccrual,
                                                    String accrualDetailIds) {
        return buildBillRecordContext(bill, aggregatedAccrual, accrualDetailIds, null, null, null, null);
    }

    /**
     * 构建账单记录上下文（按需查询版本，支持传入SKU-Item映射和费用映射信息）
     * @param skuItemMapping SKU到Item的映射，key为"warehouseName|overseasSku"，value为item
     * @param feeTypeLevel1 费用类型一级（从费用映射表获取）
     * @param feeTypeLevel2 费用类型二级（从费用映射表获取）
     * @param feeDimension 费用维度/最小级费项（从费用映射表获取）
     */
    public BillRecordContext buildBillRecordContext(StorageBillWide bill,
                                                    FeeAccrualDetail aggregatedAccrual,
                                                    String accrualDetailIds,
                                                    Map<String, String> skuItemMapping,
                                                    String feeTypeLevel1,
                                                    String feeTypeLevel2,
                                                    String feeDimension) {
        // 如果 batchContext 为 null，按需查询
        String ecmWarehouseCode = null;
        String bsqWarehouseCode = null;
        String warehouseCountryCode = null;
        String ecmVendorCode = null;
        String payCompany = null;

        if (bill != null && StrUtil.isNotBlank(bill.getWarehouseName())) {
            // 按需查询 IMS 仓库
            Map<String, BaseImsWarehouse> imsWarehouseMap = configLoader.batchQueryImsWarehousesByOverseasCodes(
                    Collections.singleton(bill.getWarehouseName()));
            BaseImsWarehouse imsWarehouse = imsWarehouseMap.get(bill.getWarehouseName());
            if (imsWarehouse != null) {
                ecmWarehouseCode = imsWarehouse.getOverseasWarehouseCode();
                bsqWarehouseCode = imsWarehouse.getWarehouseCode();

                if (StrUtil.isNotBlank(imsWarehouse.getStoreCode())) {
                    // 按需查询 TMS 仓库和服务商信息
                    Map<String, BaseWarehouse> warehouseMap = configLoader.batchQueryTmsWarehouses(
                            Collections.singleton(imsWarehouse.getStoreCode()));
                    BaseWarehouse baseWarehouse = warehouseMap.get(imsWarehouse.getStoreCode());
                    warehouseCountryCode = baseWarehouse != null ? baseWarehouse.getCountryCode() : null;

                    Map<String, CarrierInfoDTO> carrierInfoMap = configLoader.batchQueryCarrierInfo(
                            Collections.singleton(imsWarehouse.getStoreCode()));
                    CarrierInfoDTO carrierInfo = carrierInfoMap.get(imsWarehouse.getStoreCode());
                    ecmVendorCode = carrierInfo != null ? carrierInfo.getSupplierCode() : null;
                    payCompany = carrierInfo != null ? carrierInfo.getPayCompanyName() : null;
                }
            }
        }

        // 订单价格分析表邮编（按需查询）
        String postalCodeFromOrderPrice = null;
        if (aggregatedAccrual != null && StrUtil.isNotBlank(aggregatedAccrual.getSystemOutboundNo())) {
            Map<String, String> orderPostalCodeCache = configLoader.batchQueryOrderPostalCodes(
                    Collections.singleton(aggregatedAccrual.getSystemOutboundNo()));
            postalCodeFromOrderPrice = orderPostalCodeCache.get(aggregatedAccrual.getSystemOutboundNo());
        }

        // 商品主数据（按需查询）
        BaseSystemGoods baseSystemGoods = null;
        String itemCode = null;
        if (aggregatedAccrual != null && StrUtil.isNotBlank(aggregatedAccrual.getItemCode())) {
            // 优先从计提中获取itemCode
            itemCode = aggregatedAccrual.getItemCode();
            Map<String, BaseSystemGoods> goodsCache = configLoader.batchQuerySystemGoods(
                    Collections.singleton(itemCode));
            baseSystemGoods = goodsCache.get(itemCode);
        } else if (bill != null && StrUtil.isNotBlank(bill.getWarehouseName()) 
                && StrUtil.isNotBlank(bill.getOverseasSku()) && skuItemMapping != null) {
            // 如果计提中没有itemCode，尝试从SKU-Item映射中获取
            String mappingKey = bill.getWarehouseName() + "|" + bill.getOverseasSku();
            itemCode = skuItemMapping.get(mappingKey);
            if (StrUtil.isNotBlank(itemCode)) {
                Map<String, BaseSystemGoods> goodsCache = configLoader.batchQuerySystemGoods(
                        Collections.singleton(itemCode));
                baseSystemGoods = goodsCache.get(itemCode);
            }
        }

        // 店铺主数据（按需查询）
        BaseChannelShop baseChannelShop = null;
        if (aggregatedAccrual != null && StrUtil.isNotBlank(aggregatedAccrual.getShopCode())) {
            Map<String, BaseChannelShop> shopCache = configLoader.batchQueryChannelShops(
                    Collections.singleton(aggregatedAccrual.getShopCode()));
            baseChannelShop = shopCache.get(aggregatedAccrual.getShopCode());
        }

        BillRecordContext context = new BillRecordContext(ecmWarehouseCode, bsqWarehouseCode, warehouseCountryCode, ecmVendorCode, payCompany,
                postalCodeFromOrderPrice, baseSystemGoods, baseChannelShop, itemCode, accrualDetailIds,
                feeTypeLevel1, feeTypeLevel2, feeDimension);
        return context;
    }

//    public BillRecordContext buildAccrualRecordContext(FeeAccrualDetail accrual,
//                                                       StorageBillWide bill,
//                                                       AccrualBatchContext batchContext) {
//        String ecmWarehouseCode = null;
//        String bsqWarehouseCode = null;
//        String warehouseCountryCode = null;
//        String ecmVendorCode = null;
//        String payCompany = null;
//
//        // 从计提的warehouseCode（倍思奇仓库编码）查询
//        if (accrual != null && StrUtil.isNotBlank(accrual.getWarehouseCode())) {
//            BaseImsWarehouse imsWarehouse = batchContext.imsWarehouseMap.get(accrual.getWarehouseCode());
//            if (imsWarehouse != null) {
//                ecmWarehouseCode = imsWarehouse.getOverseasWarehouseCode();
//                bsqWarehouseCode = imsWarehouse.getWarehouseCode();
//
//                if (StrUtil.isNotBlank(imsWarehouse.getStoreCode())) {
//                    BaseWarehouse baseWarehouse = batchContext.warehouseMap.get(imsWarehouse.getStoreCode());
//                    warehouseCountryCode = baseWarehouse != null ? baseWarehouse.getCountryCode() : null;
//                    CarrierInfoDTO carrierInfo = batchContext.carrierInfoMap.get(imsWarehouse.getStoreCode());
//                    ecmVendorCode = carrierInfo != null ? carrierInfo.getSupplierCode() : null;
//                    payCompany = carrierInfo != null ? carrierInfo.getPayCompanyName() : null;
//                }
//            }
//        }
//
//        // 订单价格分析表邮编（按 system_outbound_no 缓存）
//        String postalCodeFromOrderPrice = null;
//        if (accrual != null && StrUtil.isNotBlank(accrual.getSystemOutboundNo())) {
//            String orderCode = accrual.getSystemOutboundNo();
//            postalCodeFromOrderPrice = batchContext.orderPostalCodeCache.get(orderCode);
//        }
//
//        // 商品主数据 & itemCode（按 item 缓存）
//        BaseSystemGoods baseSystemGoods = null;
//        String itemCode = null;
//        if (accrual != null && StrUtil.isNotBlank(accrual.getItemCode())) {
//            itemCode = accrual.getItemCode();
//            baseSystemGoods = batchContext.goodsCache.get(itemCode);
//        }
//
//        // 店铺主数据（按 shopCode 缓存）
//        BaseChannelShop baseChannelShop = null;
//        if (accrual != null && StrUtil.isNotBlank(accrual.getShopCode())) {
//            String shopCode = accrual.getShopCode();
//            baseChannelShop = batchContext.shopCache.get(shopCode);
//        }
//
//        // 费用类型信息（从计提记录中获取）
//        String feeTypeLevel1 = accrual != null ? accrual.getFeeTypeLevel1() : null;
//        String feeTypeLevel2 = accrual != null ? accrual.getFeeTypeLevel2() : null;
//        String feeDimension = accrual != null ? accrual.getFeeDimension() : null;
//
//        return new BillRecordContext(ecmWarehouseCode, bsqWarehouseCode, warehouseCountryCode, ecmVendorCode, payCompany,
//                postalCodeFromOrderPrice, baseSystemGoods, baseChannelShop, itemCode, null,
//                feeTypeLevel1, feeTypeLevel2, feeDimension);
//    }
}

