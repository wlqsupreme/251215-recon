package org.bsq.tms.fee.modules.accrual.core.calculate;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.fee.common.annotation.UseApiToken;
import org.bsq.tms.fee.modules.accrual.core.engine.MergeField;
import org.bsq.tms.fee.modules.accrual.domain.dto.StandardizedRecord;
import org.bsq.tms.fee.modules.base.domain.entity.BaseWarehouseFcCode;
import org.bsq.tms.fee.modules.ecang.domain.dto.LogisticsTrialRequestDTO;
import org.bsq.tms.fee.modules.ecang.domain.dto.LogisticsTrialResponseDTO;
import org.bsq.tms.fee.modules.ecang.service.LogisticsTrialService;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * 易仓尾程物流接口封装
 * 封装 LogisticsTrialService#calculate 方法，为计提业务提供统一的接口
 * 
 * <p>核心功能：
 * <ul>
 *   <li>将标准化记录转换为易仓物流试算请求</li>
 *   <li>调用易仓物流试算接口</li>
 *   <li>解析接口返回结果</li>
 *   <li>处理接口异常和错误</li>
 *   <li>支持多渠道调用，选择最优价格</li>
 * </ul>
 * 
 * <p>适用场景：
 * <ul>
 *   <li>VCPO、VC-DF 易仓履约尾程费</li>
 *   <li>一件代发、客服补发 易仓履约尾程费</li>
 *   <li>2B贸易出库 易仓履约尾程费</li>
 * </ul>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class EcangLogisticsWrapper {

    private final LogisticsTrialService logisticsTrialService;

    /**
     * 计算易仓尾程费
     * 将标准化记录转换为易仓物流试算请求，调用易仓接口计算费用
     *
     * @param record 标准化记录
     * @return 易仓物流试算响应
     */
    @UseApiToken
    public LogisticsTrialResponseDTO calculate(StandardizedRecord record, MergeField mergeField) {
        log.debug("开始易仓尾程费计算: sourceDetailId={}, warehouse={}, country={}", 
                record.getSourceDetailId(), record.getWarehouseCode(), record.getCountry());

        try {
            // 1. 校验必需参数
            validateParameters(record);

            // 2. 构建易仓物流试算请求
            LogisticsTrialRequestDTO request = buildLogisticsTrialRequest(record);

            // 3. 调用易仓物流试算接口
            LogisticsTrialResponseDTO response = logisticsTrialService.calculate(request);

            log.debug("易仓尾程费计算完成: sourceDetailId={}, success={}, channelCount={}", 
                    record.getSourceDetailId(), response.getSuccess(),
                    response.getResult() != null ? response.getResult().size() : 0);

            return response;

        } catch (Exception e) {
            log.error("易仓尾程费计算失败: sourceDetailId={}, error={}", 
                    record.getSourceDetailId(), e.getMessage(), e);
            
            // 返回失败响应，包含错误信息
            return buildErrorResponse(e.getMessage());
        }
    }

    /**
     * 多渠道计算易仓尾程费（选择最优价格）
     * 对每个渠道调用易仓接口，返回最低价格的结果
     *
     * @param record 标准化记录
     * @param mergeField 合并字段
     * @param ecChannels 易仓渠道列表（productCode列表）
     * @param shipperAddress 发件人地址信息
     * @param consigneeAddress 收件人地址信息
     * @return 最优价格的响应结果
     */
    @UseApiToken
    public LogisticsTrialResponseDTO calculateWithMultiChannel(
            StandardizedRecord record, 
            List<String> ecChannels,
            BaseWarehouseFcCode shipperAddress,
            BaseWarehouseFcCode consigneeAddress) {
        
        log.info("开始多渠道易仓尾程费计算: sourceDetailId={}, channelCount={}", 
                record.getSourceDetailId(), ecChannels.size());

        if (ecChannels == null || ecChannels.isEmpty()) {
            log.warn("易仓渠道列表为空，无法计算尾程费");
            return buildErrorResponse("易仓渠道列表为空");
        }

        LogisticsTrialResponseDTO bestResponse = null;
        Double bestPrice = null;
        String bestChannel = null;

        for (String ecChannel : ecChannels) {
            try {
                // 1. 构建请求（使用指定渠道和地址信息）
                LogisticsTrialRequestDTO request = buildLogisticsTrialRequestWithAddress(
                        record, ecChannel, shipperAddress, consigneeAddress);

                // 2. 调用易仓接口
                LogisticsTrialResponseDTO response = logisticsTrialService.calculate(request);

                if (response == null || !response.getSuccess()) {
                    log.warn("易仓渠道 {} 计算失败: {}", ecChannel, 
                            response != null ? response.getMessage() : "响应为空");
                    continue;
                }

                // 3. 获取最优结果
                LogisticsTrialResponseDTO.PriceResultDTO bestChannelResult = selectBestChannel(response);
                if (bestChannelResult != null && bestChannelResult.getTotalPrice() != null) {
                    Double totalPrice = bestChannelResult.getTotalPrice();
                    
                    log.debug("易仓渠道 {} 计算结果: totalPrice={}", ecChannel, totalPrice);

                    // 4. 比较价格，选择最低的
                    if (bestPrice == null || totalPrice < bestPrice) {
                        bestPrice = totalPrice;
                        bestResponse = response;
                        bestChannel = ecChannel;
                    }
                }
            } catch (Exception e) {
                log.error("易仓渠道 {} 计算异常: {}", ecChannel, e.getMessage(), e);
            }
        }

        if (bestResponse != null) {
            log.info("多渠道易仓尾程费计算完成: sourceDetailId={}, bestChannel={}, bestPrice={}", 
                    record.getSourceDetailId(), bestChannel, bestPrice);
            return bestResponse;
        } else {
            log.warn("所有易仓渠道计算均失败: sourceDetailId={}", record.getSourceDetailId());
            return buildErrorResponse("所有易仓渠道计算均失败");
        }
    }

    /**
     * 批量计算易仓尾程费
     *
     * @param records 标准化记录列表
     * @return 易仓物流试算响应列表
     */
    public List<LogisticsTrialResponseDTO> batchCalculate(List<StandardizedRecord> records) {
        log.info("开始批量易仓尾程费计算: recordCount={}", records.size());

        List<LogisticsTrialResponseDTO> responses = new ArrayList<>();
        int successCount = 0;
        int failureCount = 0;

        for (StandardizedRecord record : records) {
            LogisticsTrialResponseDTO response = calculate(record, null);
            responses.add(response);

            if (response.getSuccess() && response.getResult() != null && !response.getResult().isEmpty()) {
                successCount++;
            } else {
                failureCount++;
            }
        }

        log.info("批量易仓尾程费计算完成: totalRecords={}, success={}, failure={}", 
                records.size(), successCount, failureCount);

        return responses;
    }

    /**
     * 校验必需参数
     * 易仓物流试算接口必需的参数：仓库代码、目的地国家、重量、体积、尺寸、运输方式、币种
     *
     * @param record 标准化记录
     * @throws IllegalArgumentException 参数不完整
     */
    private void validateParameters(StandardizedRecord record) {
        List<String> missingParams = new ArrayList<>();

        if (!StringUtils.hasText(record.getWarehouseCode())) {
            missingParams.add("仓库代码");
        }
        if (!StringUtils.hasText(record.getCountry())) {
            missingParams.add("目的地国家");
        }
        if (record.getWeightKg() == null || record.getWeightKg().compareTo(BigDecimal.ZERO) <= 0) {
            missingParams.add("重量");
        }
        if (record.getVolumeCbm() == null || record.getVolumeCbm().compareTo(BigDecimal.ZERO) <= 0) {
            missingParams.add("体积");
        }
        if (record.getLengthCm() == null || record.getLengthCm().compareTo(BigDecimal.ZERO) <= 0 ||
            record.getWidthCm() == null || record.getWidthCm().compareTo(BigDecimal.ZERO) <= 0 ||
            record.getHeightCm() == null || record.getHeightCm().compareTo(BigDecimal.ZERO) <= 0) {
            missingParams.add("货物尺寸（长宽高）");
        }
        if (!StringUtils.hasText(record.getTransportMode())) {
            missingParams.add("运输方式");
        }
        if (!StringUtils.hasText(record.getCurrency())) {
            missingParams.add("币种");
        }

        if (!missingParams.isEmpty()) {
            String message = "易仓尾程费计算参数不完整: " + String.join(", ", missingParams);
            log.warn("{}, sourceDetailId={}", message, record.getSourceDetailId());
            throw new IllegalArgumentException(message);
        }
    }

    /**
     * 构建易仓物流试算请求
     * 将标准化记录转换为易仓物流试算请求对象
     *
     * @param record 标准化记录
     * @return 易仓物流试算请求
     */
    private LogisticsTrialRequestDTO buildLogisticsTrialRequest(StandardizedRecord record) {
        LogisticsTrialRequestDTO request = new LogisticsTrialRequestDTO();
        request.setProductCode("DHL-EXPRESS");
        request.setGoodsType(3);
        LogisticsTrialRequestDTO.ConsigneeShipperDTO consigneeShipper = new LogisticsTrialRequestDTO.ConsigneeShipperDTO();
        consigneeShipper.setConsigneeCountryCode(record.getCountry());
        return request;
    }

    /**
     * 构建带地址信息的易仓物流试算请求
     *
     * @param record 标准化记录
     * @param mergeField 合并字段
     * @param productCode 易仓渠道（productCode）
     * @param shipperAddress 发件人地址信息
     * @param consigneeAddress 收件人地址信息
     * @return 易仓物流试算请求
     */
    private LogisticsTrialRequestDTO buildLogisticsTrialRequestWithAddress(
            StandardizedRecord record, 
            String productCode,
            BaseWarehouseFcCode shipperAddress,
            BaseWarehouseFcCode consigneeAddress) {
        
        LogisticsTrialRequestDTO request = new LogisticsTrialRequestDTO();
        
        // 1. 设置产品代码（易仓渠道）
        request.setProductCode(productCode);
        request.setCustomerNo(record.getBusinessCode());
        // 2. 设置货物类型（默认普货）
        request.setGoodsType(3);
        
        // 3. 设置订单重量（使用合并后的重量或record的重量）
//        if (mergeField != null && mergeField.getTotalWeight() != null) {
//            request.setOrderWeight(record.getWeightKg().doubleValue());
//        } else if (record.getWeightKg() != null) {
//            request.setOrderWeight(record.getWeightKg().doubleValue());
//        }
        
        // 4. 设置币种
        request.setCurrencyCode(record.getCurrency());
        
        // 5. 设置收发件人信息
        LogisticsTrialRequestDTO.ConsigneeShipperDTO consigneeShipper = new LogisticsTrialRequestDTO.ConsigneeShipperDTO();
        
        // 发件人信息（来自warehouseCode关联的地址）
        if (shipperAddress != null) {
            consigneeShipper.setShipperName(shipperAddress.getUltimateConsignee());
            consigneeShipper.setShipperCountryCode(shipperAddress.getCountry());
            consigneeShipper.setShipperStateOrProvince(shipperAddress.getStateProvince());
            consigneeShipper.setShipperCity(shipperAddress.getCity());
            consigneeShipper.setShipperArea(shipperAddress.getDistrict());
            consigneeShipper.setShipperAddress1(shipperAddress.getAddr());
            consigneeShipper.setShipperPostCode(shipperAddress.getPostalCode());
            consigneeShipper.setShipperHouseNumber(shipperAddress.getStreetNo());
        }
        
        // 收件人信息（来自fcCode关联的地址）
        if (consigneeAddress != null) {
            consigneeShipper.setConsigneeName(consigneeAddress.getUltimateConsignee());
            consigneeShipper.setConsigneeCountryCode(consigneeAddress.getCountry());
            consigneeShipper.setConsigneeStateOrProvince(consigneeAddress.getStateProvince());
            consigneeShipper.setConsigneeCity(consigneeAddress.getCity());
            consigneeShipper.setConsigneeArea(consigneeAddress.getDistrict());
            consigneeShipper.setConsigneeAddress1(consigneeAddress.getAddr());
            consigneeShipper.setConsigneePostCode(consigneeAddress.getPostalCode());
            consigneeShipper.setConsigneeHouseNumber(consigneeAddress.getStreetNo());
        } else {
            // 如果没有收件人地址，使用record中的国家
            consigneeShipper.setConsigneeCountryCode(record.getCountry());
        }
        
        request.setConsigneeShipper(consigneeShipper);
        
        // 6. 设置箱子信息
        List<LogisticsTrialRequestDTO.BoxDTO> boxList = new ArrayList<>();
        Integer quantity = record.getQuantity();
        LogisticsTrialRequestDTO.BoxDTO box = new LogisticsTrialRequestDTO.BoxDTO();
        box.setBoxNo("BOX1");

        // 设置重量
        if (record.getWeightKg() != null) {
            box.setBoxWeight(record.getWeightKg().doubleValue());
        }

        // 设置尺寸
        if (record.getLengthCm() != null) {
            box.setBoxLength(record.getLengthCm().doubleValue());
        }
        if (record.getWidthCm() != null) {
            box.setBoxWidth(record.getWidthCm().doubleValue());
        }
        if (record.getHeightCm() != null) {
            box.setBoxHeight(record.getHeightCm().doubleValue());
        }

        // 设置体积
        if (record.getVolumeCbm() != null) {
            box.setBoxVolume(record.getVolumeCbm().doubleValue());
        }
        boxList.add(box);
        request.setBoxList(boxList);
        
        // 7. 设置货物信息
        List<LogisticsTrialRequestDTO.GoodsDTO> goodsList = new ArrayList<>();
        LogisticsTrialRequestDTO.GoodsDTO goods = new LogisticsTrialRequestDTO.GoodsDTO();
        goods.setSku(record.getOverseasSku());
        goods.setBoxNo("BOX1");
        // 设置数量
        goods.setQuantity(1);
        
        // 设置重量
        if (record.getWeightKg() != null) {
            goods.setWeight(record.getWeightKg().doubleValue());
        }
        
        goodsList.add(goods);
        request.setGoodsList(goodsList);
        
        log.debug("构建易仓请求: productCode={}, weight={}, shipper={}, consignee={}", 
                productCode, request.getOrderWeight(),
                shipperAddress != null ? shipperAddress.getWarehouseCode() : "null",
                consigneeAddress != null ? consigneeAddress.getFcCode() : "null");
        
        return request;
    }

    /**
     * 构建错误响应（发生异常时）
     */
    private LogisticsTrialResponseDTO buildErrorResponse(String errorMessage) {
        LogisticsTrialResponseDTO response = new LogisticsTrialResponseDTO();
        response.setSuccess(false);
        response.setCode(-1);
        response.setMessage(errorMessage);
        response.setResult(new ArrayList<>());
        return response;
    }

    /**
     * 选择最优运输渠道
     * 从多个渠道中选择费用最低的渠道
     *
     * @param response 易仓物流试算响应
     * @return 最优渠道，如果没有渠道则返回null
     */
    public LogisticsTrialResponseDTO.PriceResultDTO selectBestChannel(LogisticsTrialResponseDTO response) {
        if (response == null || !response.getSuccess() ||
            response.getResult() == null || response.getResult().isEmpty()) {
            log.debug("无可选择的运输渠道");
            return null;
        }

        // 按总费用排序，选择最低的
        LogisticsTrialResponseDTO.PriceResultDTO bestChannel = response.getResult().stream()
                .filter(channel -> channel.getTotalPrice() != null)
                .min(Comparator.comparing(LogisticsTrialResponseDTO.PriceResultDTO::getTotalPrice))
                .orElse(null);

        if (bestChannel != null) {
            log.debug("选择最优运输渠道: channelCode={}, totalFee={} {}",
                    bestChannel.getProductCode(),
                    bestChannel.getTotalPrice(), bestChannel.getCurrencyCode());
        }

        return bestChannel;
    }
}
