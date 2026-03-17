package org.bsq.tms.fee.modules.accrual.core.calculate;

import cn.hutool.core.collection.CollUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.fee.modules.accrual.domain.dto.StandardizedRecord;
import org.bsq.tms.fee.modules.pricecard.domain.vo.TobPriceCalculateRequest;
import org.bsq.tms.fee.modules.pricecard.domain.vo.TobPriceCalculateResponse;
import org.bsq.tms.fee.modules.pricecard.service.IPriceCardService;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.util.*;

/**
 * TOB价卡计算服务封装
 * 封装 PriceCardServiceImpl#tobCalculate 方法，为计提业务提供统一的接口
 * 
 * <p>核心功能：
 * <ul>
 *   <li>将标准化记录转换为TOB价卡计算请求</li>
 *   <li>调用TOB价卡计算服务</li>
 *   <li>解析计算结果并返回</li>
 *   <li>处理计算异常和错误</li>
 * </ul>
 * 
 * <p>适用场景：
 * <ul>
 *   <li>海外仓转平台仓（O2P）尾程费</li>
 *   <li>海外仓转海外仓（O2O）尾程费</li>
 *   <li>2B贸易出库尾程费</li>
 * </ul>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class TobPriceCardWrapper {

    private final IPriceCardService priceCardService;

    /**
     * 计算TOB尾程费
     * 将标准化记录转换为TOB价卡计算请求，调用TOB价卡服务计算费用
     *
     * @param record 标准化记录
     * @return TOB价卡计算响应
     */
    public Map<String, Object> calculate(StandardizedRecord record, Long priceCardId) {
        log.debug("开始TOB价卡计算: sourceDetailId={}, originFc={}, destFc={}", 
                record.getSourceDetailId(), record.getWarehouseCode(), record.getFcCode());
        Map<String, Object> result = new HashMap<>();
        BigDecimal feeTotal = BigDecimal.ZERO;
        try {

            // 2. 构建TOB价卡计算请求

            if (Objects.equals("是", record.getIsFullTruck())) {
                Double trunkQuantity = Math.floor(record.getTobPalletQuantity() / 26) + 1;
                TobPriceCalculateRequest request = buildTobPriceCalculateRequest(record, 1, trunkQuantity, null);
                TobPriceCalculateResponse response = priceCardService.tobCalculateByPriceCard(request, priceCardId);
                if (Objects.nonNull(response)){
                    if (CollUtil.isNotEmpty(response.getResultList())) {
                        List<TobPriceCalculateResponse.CalculationResultItem> resultList = response.getResultList();
                        Double sum = resultList.stream().mapToDouble(z -> z.getLocalDeliveryFee().doubleValue()).sum();
                        feeTotal = BigDecimal.valueOf(sum);
                        TobPriceCalculateResponse.CalculationResultItem calculationResultItem = resultList.get(0);
                        result.put("localCurrency", calculationResultItem.getLocalCurrency());
                        result.put("tobProviderName", calculationResultItem.getProviderName());
                        result.put("tobPriceCardId", calculationResultItem.getPriceCardId());
                        result.put("tobCurrency", calculationResultItem.getForeignCurrency());
                        result.put("unitPrice", calculationResultItem.getPrice());
                    }
                }
            } else {
                Double trunkQuantity = Math.floor(record.getTobPalletQuantity() / 26);
                if (trunkQuantity == 0) {
                    TobPriceCalculateRequest request = buildTobPriceCalculateRequest(record, 0, 0D, null);
                    TobPriceCalculateResponse response = priceCardService.tobCalculateByPriceCard(request, priceCardId);
                    if (Objects.nonNull(response)){
                        if (CollUtil.isNotEmpty(response.getResultList())) {
                            List<TobPriceCalculateResponse.CalculationResultItem> resultList = response.getResultList();
                            Double sum = resultList.stream().mapToDouble(z -> z.getLocalDeliveryFee().doubleValue()).sum();
                            feeTotal = feeTotal.add(BigDecimal.valueOf(sum));
                            TobPriceCalculateResponse.CalculationResultItem calculationResultItem = resultList.get(0);
                            result.put("localCurrency", calculationResultItem.getLocalCurrency());
                            result.put("tobProviderName", calculationResultItem.getProviderName());
                            result.put("tobPriceCardId", calculationResultItem.getPriceCardId());
                            result.put("tobCurrency", calculationResultItem.getForeignCurrency());
                            result.put("unitPrice", calculationResultItem.getPrice());
                        }
                    }
                } else {
                    Double finallyPalletQuantity = record.getTobPalletQuantity() % 26;
                    TobPriceCalculateRequest request = buildTobPriceCalculateRequest(record, 1, trunkQuantity, null);
                    TobPriceCalculateResponse response = priceCardService.tobCalculateByPriceCard(request, priceCardId);
                    if (Objects.nonNull(response)){
                        if (CollUtil.isNotEmpty(response.getResultList())) {
                            List<TobPriceCalculateResponse.CalculationResultItem> resultList = response.getResultList();
                            Double sum = resultList.stream().mapToDouble(z -> z.getLocalDeliveryFee().doubleValue()).sum();
                            feeTotal = feeTotal.add(BigDecimal.valueOf(sum));
                            TobPriceCalculateResponse.CalculationResultItem calculationResultItem = resultList.get(0);
                            result.put("localCurrency", calculationResultItem.getLocalCurrency());
                            result.put("tobProviderName", calculationResultItem.getProviderName());
                            result.put("tobPriceCardId", calculationResultItem.getPriceCardId());
                            result.put("tobCurrency", calculationResultItem.getForeignCurrency());
                            result.put("unitPrice", calculationResultItem.getPrice());
                        }
                    }
                    if (finallyPalletQuantity > 0) {
                        BigDecimal fee1 = null;
                        BigDecimal fee2 = null;
                        TobPriceCalculateRequest request1 = buildTobPriceCalculateRequest(record, 0, trunkQuantity, finallyPalletQuantity.doubleValue());
                        TobPriceCalculateResponse response1 = priceCardService.tobCalculateByPriceCard(request1, priceCardId);
                        if (Objects.nonNull(response1)){
                            if (CollUtil.isNotEmpty(response1.getResultList())) {
                                List<TobPriceCalculateResponse.CalculationResultItem> resultList = response1.getResultList();
                                Double sum = resultList.stream().mapToDouble(z -> z.getLocalDeliveryFee().doubleValue()).sum();
                                fee1 = BigDecimal.valueOf(sum);
                            }
                        }
                        TobPriceCalculateRequest request2 = buildTobPriceCalculateRequest(record, 1, 1D, null);
                        TobPriceCalculateResponse response2 = priceCardService.tobCalculateByPriceCard(request2, priceCardId);
                        if (Objects.nonNull(response2)){
                            if (CollUtil.isNotEmpty(response2.getResultList())) {
                                List<TobPriceCalculateResponse.CalculationResultItem> resultList = response2.getResultList();
                                Double sum = resultList.stream().mapToDouble(z -> z.getLocalDeliveryFee().doubleValue()).sum();
                                fee2 = BigDecimal.valueOf(sum);
                            }
                        }
                        if (Objects.nonNull(fee1) && Objects.nonNull(fee2)) {
                            feeTotal = feeTotal.add(fee1.compareTo(fee2) < 0 ? fee1 : fee2);
                        } else if (Objects.nonNull(fee1)) {
                            feeTotal = feeTotal.add(fee1);
                        } else if (Objects.nonNull(fee2)) {
                            feeTotal = feeTotal.add(fee2);
                        } else {
                            feeTotal = feeTotal.add(BigDecimal.ZERO);
                        }
                    }
                }
            }

            // 3. 调用TOB价卡计算服务
            result.put("tobLogisticsFee", feeTotal);
            log.debug("TOB价卡计算完成: sourceDetailId={}, totalFee:{}",
                    record.getSourceDetailId(),
                    feeTotal != null ? feeTotal.toString() : 0);

            return result;

        } catch (Exception e) {
            log.error("TOB价卡计算失败: sourceDetailId={}, error={}", 
                    record.getSourceDetailId(), e.getMessage(), e);
            
            // 返回空响应，由调用方处理
            return null;
        }
    }


    /**
     * 构建TOB价卡计算请求
     * 将标准化记录转换为TOB价卡计算请求对象
     *
     * @param record 标准化记录
     * @return TOB价卡计算请求
     */
    private TobPriceCalculateRequest buildTobPriceCalculateRequest(StandardizedRecord record,
                                                                   Integer isTrunk,
                                                                   Double trunkQuantity,
                                                                   Double finallyPalletQuantity ) {
        TobPriceCalculateRequest request = new TobPriceCalculateRequest();

        // 1. 基础信息
        request.setOriginFcCode(record.getOriginFcCode());      // 调出仓
        request.setDestinationFcCode(record.getFcCode());        // 调入仓/FC code
        
        // 2. 运输方式（卡派、路合）
        String transportMethod = record.getTransportMode();
        if (!StringUtils.hasText(transportMethod)) {
            transportMethod = "truck"; // 默认卡派
        }
        request.setTransportMethod(transportMethod);
        
        // 3. 发货模式（按车、按托）
        String shippingMode = "by_pallet";
        if (Objects.equals("是", record.getIsFullTruck())) {
            shippingMode = "by_truck"; // 默认按车
            request.setTrunkQuantity(trunkQuantity);
        } else {
            shippingMode = "by_pallet"; // 默认按托
        }
        if (isTrunk == 1) {
            shippingMode = "by_truck"; // 默认按车
            request.setTrunkQuantity(trunkQuantity);
        }
        request.setShippingMode(shippingMode);
        // 4. 托盘类型（仅当发货模式为"按托"时需要）
        String palletType = (String) record.getExtFields().getOrDefault("palletType", "标准托盘");
        request.setPalletType(palletType);
        Double quantity = record.getTobPalletQuantity() != null ? record.getTobPalletQuantity() : 0;
        if (Objects.nonNull(finallyPalletQuantity)) {
            request.setQuantity(finallyPalletQuantity);
        } else {
            request.setQuantity(quantity);
        }

        // 6. 提货日期（使用计费日期）
        if (record.getBillingDate() != null) {
            request.setPickupDate(record.getBillingDate());
        } else {
            request.setPickupDate(java.time.LocalDate.now());
        }

        log.debug("构建TOB价卡计算请求: originFc={}, destFc={}, method={}, mode={}, palletType={}, qty={}, pickupDate={}", 
                request.getOriginFcCode(), request.getDestinationFcCode(), 
                request.getTransportMethod(), request.getShippingMode(), 
                request.getPalletType(), request.getQuantity(), request.getPickupDate());

        return request;
    }

    /**
     * 构建空响应（发生异常时）
     */
    private TobPriceCalculateResponse buildEmptyResponse(String errorMessage) {
        log.debug("构建TOB价卡空响应: errorMessage={}", errorMessage);
        return TobPriceCalculateResponse.builder()
                .resultList(new ArrayList<>())
                .build();
    }

    /**
     * 从响应中获取错误信息
     *
     * @param response TOB价卡计算响应
     * @return 错误信息
     */
    public String getErrorMessage(TobPriceCalculateResponse response) {
        if (response == null) {
            return "响应为空";
        }
        if (response.getResultList() == null || response.getResultList().isEmpty()) {
            return "未找到匹配的TOB价卡";
        }
        return null;
    }

    /**
     * 选择最优价卡
     * 从多个匹配的价卡中选择费用最低的价卡
     *
     * @param response TOB价卡计算响应
     * @return 最优价卡结果项，如果没有结果则返回null
     */
    public TobPriceCalculateResponse.CalculationResultItem selectBestPriceCard(TobPriceCalculateResponse response) {
        if (response == null || response.getResultList() == null || response.getResultList().isEmpty()) {
            log.debug("无可选择的TOB价卡结果");
            return null;
        }

        // 按外币费用（USD）排序，选择最低的
        TobPriceCalculateResponse.CalculationResultItem bestItem = response.getResultList().stream()
                .filter(item -> item.getForeignDeliveryFee() != null)
                .min((a, b) -> a.getForeignDeliveryFee().compareTo(b.getForeignDeliveryFee()))
                .orElse(null);

        if (bestItem != null) {
            log.debug("选择最优TOB价卡: priceCardId={}, providerName={}, deliveryFee={} {}", 
                    bestItem.getPriceCardId(), bestItem.getProviderName(), 
                    bestItem.getForeignDeliveryFee(), bestItem.getForeignCurrency());
        }

        return bestItem;
    }

    /**
     * 获取所有价卡的平均费用（外币）
     *
     * @param response TOB价卡计算响应
     * @return 平均费用（外币）
     */
    public BigDecimal getAverageForeignPrice(TobPriceCalculateResponse response) {
        if (response == null || response.getResultList() == null || response.getResultList().isEmpty()) {
            return BigDecimal.ZERO;
        }

        BigDecimal totalPrice = response.getResultList().stream()
                .filter(item -> item.getForeignDeliveryFee() != null)
                .map(TobPriceCalculateResponse.CalculationResultItem::getForeignDeliveryFee)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        int count = (int) response.getResultList().stream()
                .filter(item -> item.getForeignDeliveryFee() != null)
                .count();

        if (count == 0) {
            return BigDecimal.ZERO;
        }

        return totalPrice.divide(BigDecimal.valueOf(count), 2, java.math.RoundingMode.HALF_UP);
    }

    /**
     * 从响应中获取总费用（外币）
     *
     * @param item 计算结果项
     * @return 总费用（外币）
     */
    public BigDecimal getTotalFee(TobPriceCalculateResponse.CalculationResultItem item) {
        if (item == null) {
            return BigDecimal.ZERO;
        }
        return item.getForeignDeliveryFee() != null ? item.getForeignDeliveryFee() : BigDecimal.ZERO;
    }

    /**
     * 从响应中获取本币费用
     *
     * @param item 计算结果项
     * @return 本币费用
     */
    public BigDecimal getLocalFee(TobPriceCalculateResponse.CalculationResultItem item) {
        if (item == null) {
            return BigDecimal.ZERO;
        }
        return item.getLocalDeliveryFee() != null ? item.getLocalDeliveryFee() : BigDecimal.ZERO;
    }
}
