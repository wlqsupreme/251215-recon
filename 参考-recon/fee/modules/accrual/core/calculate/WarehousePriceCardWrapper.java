package org.bsq.tms.fee.modules.accrual.core.calculate;

import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson2.JSON;
import dev.langchain4j.agent.tool.P;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.fee.modules.accrual.core.engine.MergeField;
import org.bsq.tms.fee.modules.accrual.domain.dto.StandardizedRecord;
import org.bsq.tms.fee.modules.accrual.enums.BusinessTypeEnum;
import org.bsq.tms.fee.modules.pricecard.domain.entity.PriceCard;
import org.bsq.tms.fee.modules.pricecard.domain.vo.PriceCalculateRequest;
import org.bsq.tms.fee.modules.pricecard.domain.vo.PriceCalculateResponse;
import org.bsq.tms.fee.modules.pricecard.domain.vo.PriceCalculateWithItemsRequest;
import org.bsq.tms.fee.modules.pricecard.domain.vo.PriceCalculateWithItemsRequest.ItemProductInfo;
import org.bsq.tms.fee.modules.pricecard.domain.vo.PriceCalculateWithItemsRequest.TotalSizeInfo;
import org.bsq.tms.fee.modules.pricecard.domain.vo.PriceCalculateWithItemsResponse;
import org.bsq.tms.fee.modules.pricecard.service.IPriceCardService;
import org.springframework.stereotype.Component;

import org.bsq.tms.fee.modules.pricecard.domain.vo.FeeCategoryResult;
import org.bsq.tms.fee.modules.pricecard.domain.vo.FeeItemResult;
import org.bsq.tms.fee.modules.pricecard.domain.vo.PriceCalculateWithItemsResponse.ItemFeeResult;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * 仓库价卡计算服务封装
 * 封装 PriceCardServiceImpl#calculate 方法，为计提业务提供统一的接口
 * 
 * <p>核心功能：
 * <ul>
 *   <li>将标准化记录转换为价卡计算请求</li>
 *   <li>调用仓库价卡计算服务</li>
 *   <li>解析计算结果并返回</li>
 *   <li>处理计算异常和错误</li>
 * </ul>
 * 
 * <p>支持的费用类型：
 * <ul>
 *   <li>入库费 - INBOUND</li>
 *   <li>出库费 - OUTBOUND</li>
 *   <li>仓租费 - STORAGE</li>
 * </ul>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class WarehousePriceCardWrapper {

    private final IPriceCardService priceCardService;

    /**
     * 计算仓库价卡费用
     * 将标准化记录转换为价卡计算请求，调用价卡服务计算费用
     *
     * @param record      标准化记录
     * @param feeCategory 费用类别（入库费/出库费/仓租费）
     * @return 价卡计算响应
     */
    public PriceCalculateResponse calculate(StandardizedRecord record,
                                            String feeCategory,
                                            MergeField mergeField) {
        log.debug("开始仓库价卡计算: sourceDetailId={}, feeCategory={}",
                record.getSourceDetailId(),  feeCategory);

        try {
            // 1. 构建价卡计算请求
            PriceCalculateRequest request = buildPriceCalculateRequest(record,  feeCategory, mergeField);
            log.info("仓库价卡请求参数：{}", JSON.toJSONString(request));
            // 2. 调用价卡计算服务
            PriceCalculateResponse response = priceCardService.calculate(request);

            log.debug("仓库价卡计算完成: sourceDetailId={}, totalAmount={}", 
                    record.getSourceDetailId(), response.getTotalFee().getLocalTotalAmount());

            return response;

        } catch (Exception e) {
            log.error("仓库价卡计算失败: sourceDetailId={},feeCategory={}",
                    record.getSourceDetailId(),  feeCategory, e);
            
            // 返回空响应，由调用方处理
            return buildEmptyResponse(e.getMessage());
        }
    }

    /**
     * 计算仓库价卡费用（支持多商品项）
     * 从records列表提取各个item明细，调用价卡服务的calculateWithItems进行计算
     * 
     * <p>处理逻辑：
     * <ul>
     *   <li>提取records中的各个item明细，封装为ItemProductInfo列表</li>
     *   <li>每个item的重量为单个item的重量（weightKg），不是总重量</li>
     *   <li>构建总尺寸信息TotalSizeInfo</li>
     *   <li>调用价卡服务calculateWithItems进行计算</li>
     * </ul>
     *
     * @param records     标准化记录列表
     * @param priceCardId 价卡ID
     * @param feeCategory 费用类别（入库费/出库费/仓租费）
     * @param mergeField  合并字段
     * @return 价卡计算响应（包含每个item的费用明细）
     */
    public PriceCalculateWithItemsResponse calculateWithItems(List<StandardizedRecord> records,
                                                              Long priceCardId,
                                                              String feeCategory,
                                                              MergeField mergeField) {
        if (records == null || records.isEmpty()) {
            log.warn("calculateWithItems: records为空");
            return buildEmptyWithItemsResponse("records为空");
        }

        StandardizedRecord firstRecord = records.get(0);
        log.debug("开始仓库价卡多商品项计算: sourceDetailId={}, priceCardId={}, feeCategory={}, recordCount={}",
                firstRecord.getSourceDetailId(), priceCardId, feeCategory, records.size());

        try {
            // 1. 构建价卡计算请求
            PriceCalculateWithItemsRequest request = buildPriceCalculateWithItemsRequest(
                    records, priceCardId, feeCategory, mergeField);
            log.info("仓库价卡多商品项请求参数：{}", JSON.toJSONString(request));

            // 2. 调用价卡计算服务
            PriceCalculateWithItemsResponse response = priceCardService.calculateWithItems(request);

            log.debug("仓库价卡多商品项计算完成: sourceDetailId={}, itemCount={}, totalAmount={}",
                    firstRecord.getSourceDetailId(), 
                    response.getItemFeeResults() != null ? response.getItemFeeResults().size() : 0,
                    response.getTotalFee() != null ? response.getTotalFee().getLocalTotalAmount() : BigDecimal.ZERO);

            return response;

        } catch (Exception e) {
            log.error("仓库价卡多商品项计算失败: sourceDetailId={}, priceCardId={}, feeCategory={}",
                    firstRecord.getSourceDetailId(), priceCardId, feeCategory, e);

            // 返回空响应，由调用方处理
            return buildEmptyWithItemsResponse(e.getMessage());
        }
    }

    /**
     * 构建多商品项价卡计算请求
     *
     * @param records     标准化记录列表
     * @param priceCardId 价卡ID
     * @param feeCategory 费用类别
     * @param mergeField  合并字段
     * @return 多商品项价卡计算请求
     */
    private PriceCalculateWithItemsRequest buildPriceCalculateWithItemsRequest(
            List<StandardizedRecord> records,
            Long priceCardId,
            String feeCategory,
            MergeField mergeField) {

        PriceCalculateWithItemsRequest request = new PriceCalculateWithItemsRequest();
        request.setPriceCardId(priceCardId);

        // 1. 提取各个item明细，构建ItemProductInfo列表
        List<ItemProductInfo> itemProductInfoList = buildItemProductInfoList(records);
        request.setItemProductInfoList(itemProductInfoList);

        // 2. 构建总尺寸信息
        TotalSizeInfo totalSizeInfo = buildTotalSizeInfo(records, mergeField);
        request.setTotalSizeInfo(totalSizeInfo);

        // 3. 根据费用类别设置不同的业务参数
        StandardizedRecord firstRecord = records.get(0);
        if ("入库费".equals(feeCategory) || "INBOUND".equals(feeCategory)) {
            PriceCalculateRequest.InboundInfo inboundInfo = buildInboundInfoForItems(firstRecord, mergeField);
            request.setInboundInfo(inboundInfo);
        } else if ("出库费".equals(feeCategory) || "OUTBOUND".equals(feeCategory)) {
            PriceCalculateRequest.OutboundInfo outboundInfo = buildOutboundInfoForItems(firstRecord, mergeField);
            request.setOutboundInfo(outboundInfo);
        } else if ("仓租费".equals(feeCategory) || "STORAGE".equals(feeCategory)) {
            PriceCalculateRequest.ComplianceInfo complianceInfo = buildComplianceInfoForItems(firstRecord);
            request.setComplianceInfo(complianceInfo);
        }

        return request;
    }

    /**
     * 提取records中的各个item明细，构建ItemProductInfo列表
     * 每个item的重量为单个item的重量（weightKg），不是总重量
     *
     * @param records 标准化记录列表
     * @return ItemProductInfo列表
     */
    private List<ItemProductInfo> buildItemProductInfoList(List<StandardizedRecord> records) {
        List<ItemProductInfo> itemProductInfoList = new ArrayList<>();

        for (StandardizedRecord record : records) {
            ItemProductInfo itemInfo = new ItemProductInfo();

            // 商品项标识（使用itemCode或overseasSku）
            String item = record.getItemCode();
            String overseasSku = record.getOverseasSku();
            itemInfo.setItem(item+(StrUtil.isNotBlank(overseasSku) ? ("_"+overseasSku) : "_"));

            // 型号
            itemInfo.setModel(record.getModel());

            // 单个item的尺寸信息
            itemInfo.setLength(record.getLengthCm());
            itemInfo.setWidth(record.getWidthCm());
            itemInfo.setHeight(record.getHeightCm());
            itemInfo.setSizeUnit("CM");

            // 体积
            itemInfo.setVolume(record.getVolumeCbm());

            // 单个item的重量（不是总重量）
            itemInfo.setWeightSku(record.getWeightKg());
            itemInfo.setWeightUnit("KG");
            if(Objects.nonNull(record.getBoxCount())&&Objects.nonNull(record.getWeightKg())) {
                BigDecimal boxCount = new BigDecimal(record.getBoxCount());
                BigDecimal quantity = new BigDecimal(record.getQuantity());
                BigDecimal weightBox = record.getWeightKg().multiply(quantity.divide(boxCount, 10, RoundingMode.HALF_UP)).setScale(6, RoundingMode.HALF_UP);
                itemInfo.setBoxWeight(weightBox);
            }
            itemInfo.setBoxCountSku(record.getBoxCount());
            // 数量
            itemInfo.setQuantity(record.getQuantity());

            itemProductInfoList.add(itemInfo);
        }

        return itemProductInfoList;
    }

    /**
     * 构建总尺寸信息
     *
     * @param records    标准化记录列表
     * @param mergeField 合并字段
     * @return 总尺寸信息
     */
    private TotalSizeInfo buildTotalSizeInfo(List<StandardizedRecord> records, MergeField mergeField) {
        TotalSizeInfo totalSizeInfo = new TotalSizeInfo();

        // 总重量
        totalSizeInfo.setTotalWeight(mergeField.getTotalWeight().abs());
        totalSizeInfo.setWeightUnit("KG");

        // 总体积（累加所有item的体积）
        BigDecimal totalVolume = records.stream()
                .filter(r -> r.getVolumeCbm() != null)
                .map(r -> {
                    // 如果有数量，则体积 = 单个体积 * 数量
                    int qty = r.getQuantity() != null ? r.getQuantity() : 1;
                    return r.getVolumeCbm().multiply(BigDecimal.valueOf(qty));
                })
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        totalSizeInfo.setTotalVolume(totalVolume);
        totalSizeInfo.setVolumeUnit("CBM");

        // 总数量
        totalSizeInfo.setTotalQuantity(mergeField.getTotalQuantity());

        return totalSizeInfo;
    }

    /**
     * 构建入库费业务参数（用于多商品项请求）
     */
    private PriceCalculateRequest.InboundInfo buildInboundInfoForItems(StandardizedRecord record, MergeField mergeField) {
        PriceCalculateRequest.InboundInfo inboundInfo = new PriceCalculateRequest.InboundInfo();

        // 国际运输方式（整柜/散货）
        String internationalTransport;
        if (record.getExtFields().containsKey("isMultiWarehouse") && (Boolean) record.getExtFields().get("isMultiWarehouse")) {
            internationalTransport = "LCL";
        } else {
            internationalTransport = record.getExtFields().containsKey("isFullContainer")
                    && (Boolean) record.getExtFields().get("isFullContainer") ? "FCL" : "LCL";
        }
        inboundInfo.setInternationalTransportMethods(internationalTransport);

        // 入库方式（按箱/按托）
        String inboundMode = "";
        if (Objects.nonNull(record.getIsPallet())&&Objects.equals(0, record.getIsPallet())) {
            inboundMode = "by_box";
        } else {
            inboundMode = internationalTransport.equals("LCL") ? "pallet" : "by_box";
        }
        if (Objects.equals("express", record.getTransportMode())) {
            inboundMode = "by_box";
        }
        inboundInfo.setInboundMethods(inboundMode);

        // 入库属性
        if (Objects.equals(BusinessTypeEnum.IN_RETURN.getCode(), record.getBusinessType())) {
            inboundInfo.setInboundChannels("return");
            inboundInfo.setInboundMethods("by_box");
            inboundInfo.setInternationalTransportMethods("LCL");
        } else {
            String inboundAttr = record.getInboundAttribute() != null ? record.getInboundAttribute() : "standard";
            inboundInfo.setInboundChannels(inboundAttr);
        }

        // 柜型
        inboundInfo.setContainerType(record.getContainerType());

        // 柜数、托数、箱数
        inboundInfo.setContainerCount(record.getContainerCount());
        if (Objects.nonNull(mergeField.getTotalPalletCount())) {
            inboundInfo.setPalletCount(mergeField.getTotalPalletCount());
        }
        inboundInfo.setBoxCount(mergeField.getTotalBoxCount());

        // SKU种数、件数
        inboundInfo.setSkuKinds(mergeField.getTotalSkuCount());
        inboundInfo.setPcsCount(mergeField.getTotalQuantity());

        return inboundInfo;
    }

    /**
     * 构建出库费业务参数（用于多商品项请求）
     */
    private PriceCalculateRequest.OutboundInfo buildOutboundInfoForItems(StandardizedRecord record, MergeField mergeField) {
        PriceCalculateRequest.OutboundInfo outboundInfo = new PriceCalculateRequest.OutboundInfo();

        if (Objects.equals(BusinessTypeEnum.OUT_SCRAP.getCode(), record.getBusinessType())) {
            outboundInfo.setOrderTypes("disposal");
            outboundInfo.setShippingMethods("truck");
            outboundInfo.setSelfPickupFlag(Objects.nonNull(record.getSelfDelivery()) && record.getSelfDelivery() == 1);
            outboundInfo.setPcsCount(Math.abs(mergeField.getTotalQuantity()));
        } else {
            // 订单属性
            String orderAttr = record.getOrderAttribute() != null ? record.getOrderAttribute() : "标准";
            outboundInfo.setOrderTypes(orderAttr);

            // 运输方式
            outboundInfo.setShippingMethods(record.getTransportMode());
            outboundInfo.setSelfPickupFlag(Objects.nonNull(record.getSelfDelivery()) && record.getSelfDelivery() == 1);

            // 件数
            outboundInfo.setPcsCount(mergeField.getTotalQuantity());
            outboundInfo.setPalletType(mergeField.getPalletType());
            outboundInfo.setPalletCount(mergeField.getTotalPalletCount());

            // 箱数、SKU种数
            outboundInfo.setBoxCount(mergeField.getTotalBoxCount());
            outboundInfo.setSkuKinds(mergeField.getTotalSkuCount());

            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");
            Optional.ofNullable(mergeField.getProductLabelCount()).ifPresent(outboundInfo::setSkuTagCount);
            Optional.ofNullable(mergeField.getOuterLabelCount()).ifPresent(x -> outboundInfo.setBoxMarkCount(new BigDecimal(x)));
            Optional.ofNullable(mergeField.getPalletLabelCount()).ifPresent(outboundInfo::setPalletMarkCount);
            Optional.ofNullable(record.getEstimatedArrivelTime()).ifPresent(x -> {
                LocalDate localDate = LocalDate.parse(x, formatter);
                long daysBetween = ChronoUnit.DAYS.between(record.getBillingDate(), localDate);
                outboundInfo.setSelfPickupDays(new BigDecimal(daysBetween));
            });
        }

        return outboundInfo;
    }

    /**
     * 构建仓租费业务参数（用于多商品项请求）
     */
    private PriceCalculateRequest.ComplianceInfo buildComplianceInfoForItems(StandardizedRecord record) {
        PriceCalculateRequest.ComplianceInfo complianceInfo = new PriceCalculateRequest.ComplianceInfo();

        // 库存类型
        String inventoryType = StrUtil.equalsIgnoreCase(record.getIsDefective(), "Y") ? "good" : "defective";
        complianceInfo.setInventoryTypes(inventoryType);

        // 计算类型（默认"单日库存费"）
        complianceInfo.setCalculationTypes("2");

        // 库龄
        if (record.getRentAge() != null) {
            complianceInfo.setInventoryAge(record.getRentAge());
        }

        complianceInfo.setInboundPassTypes("standard");

        // 库龄类型（1:天、2:月、3:周）
        complianceInfo.setInventoryAgeType(1);

        // 计量单位（1:件、2:托）
        complianceInfo.setCountType(1);

        // 件数/托数
        complianceInfo.setCount(record.getQuantity());

        return complianceInfo;
    }

    /**
     * 构建空的多商品项响应（发生异常时）
     */
    private PriceCalculateWithItemsResponse buildEmptyWithItemsResponse(String errorMessage) {
        return PriceCalculateWithItemsResponse.builder()
                .calculationResult(PriceCalculateResponse.CalculationResult.builder()
                        .factory("")
                        .exchangeRate(BigDecimal.ZERO)
                        .build())
                .itemFeeResults(new ArrayList<>())
                .totalFeeCategoryResults(new ArrayList<>())
                .totalFee(PriceCalculateResponse.TotalFee.builder()
                        .localTotalAmount(BigDecimal.ZERO)
                        .foreignTotalAmount(BigDecimal.ZERO)
                        .currency("USD")
                        .build())
                .build();
    }

    /**
     * 构建价卡计算请求
     * 根据费用类别，将标准化记录转换为对应的价卡计算请求
     *
     * @param record      标准化记录
     * @param feeCategory 费用类别
     * @return 价卡计算请求
     */
    private PriceCalculateRequest buildPriceCalculateRequest(StandardizedRecord record, 
                                                             String feeCategory,
                                                             MergeField mergeField) {
        PriceCalculateRequest request = new PriceCalculateRequest();
        request.setWarehouseCode(record.getWarehouseCode());

        // 商品信息
        PriceCalculateRequest.ProductInfo productInfo = new PriceCalculateRequest.ProductInfo();
        productInfo.setModel(record.getModel());
        productInfo.setWeight(mergeField.getTotalWeight());
        productInfo.setWeightUnit("KG");
        productInfo.setLength(record.getLengthCm());
        productInfo.setWidth(record.getWidthCm());
        productInfo.setHeight(record.getHeightCm());
        productInfo.setSizeUnit("CM");
        
        request.setProductInfo(productInfo);

        // 根据费用类别设置不同的参数
        if ("入库费".equals(feeCategory) || "INBOUND".equals(feeCategory)) {
            buildInboundRequest(request, record, mergeField);
        } else if ("出库费".equals(feeCategory) || "OUTBOUND".equals(feeCategory)) {
            buildOutboundRequest(request, record, mergeField);
        } else if ("仓租费".equals(feeCategory) || "STORAGE".equals(feeCategory)) {
            buildStorageRequest(request, record);
        }

        return request;
    }

    /**
     * 构建入库费请求参数
     */
    private void buildInboundRequest(PriceCalculateRequest request, StandardizedRecord record, MergeField mergeField) {
        PriceCalculateRequest.InboundInfo inboundInfo = new PriceCalculateRequest.InboundInfo();
        

        // 国际运输方式（整柜/散货）
        String internationalTransport = "";
        if (record.getExtFields().containsKey("isMultiWarehouse") && (Boolean) record.getExtFields().get("isMultiWarehouse")) {
            internationalTransport = "LCL";
        } else {
            internationalTransport = record.getExtFields().containsKey("isFullContainer")
                    && (Boolean) record.getExtFields().get("isFullContainer") ? "FCL" : "LCL";
        }
        inboundInfo.setInternationalTransportMethods(internationalTransport);

        // 入库方式（按箱/按托）
        String inboundMode = internationalTransport.equals("LCL") ?
                "pallet" : "by_box";
        inboundInfo.setInboundMethods(inboundMode);
        // 入库属性（默认"标准"）
        if (Objects.equals(BusinessTypeEnum.IN_RETURN.getCode(), record.getBusinessType())) {
            inboundInfo.setInboundChannels("return");
            inboundInfo.setInboundMethods("by_box");
            inboundInfo.setInternationalTransportMethods("LCL");
        } else {
            String inboundAttr = record.getInboundAttribute() != null ?
                    record.getInboundAttribute() : "standard";
            inboundInfo.setInboundChannels(inboundAttr);
        }
        // 柜型
        inboundInfo.setContainerType(record.getContainerType());

        // 柜数、托数、箱数
        inboundInfo.setContainerCount(record.getContainerCount());
        if (Objects.nonNull(mergeField.getTotalPalletCount())) {
            inboundInfo.setPalletCount(mergeField.getTotalPalletCount());
        }

        inboundInfo.setBoxCount(mergeField.getTotalBoxCount());
        // SKU种数、件数
        inboundInfo.setSkuKinds(mergeField.getTotalSkuCount());
        inboundInfo.setPcsCount(mergeField.getTotalQuantity());
        request.setInboundInfo(inboundInfo);
    }

    /**
     * 构建出库费请求参数
     */
    private void buildOutboundRequest(PriceCalculateRequest request, StandardizedRecord record, MergeField mergeField) {
        PriceCalculateRequest.OutboundInfo outboundInfo = new PriceCalculateRequest.OutboundInfo();

        if (Objects.equals(BusinessTypeEnum.OUT_SCRAP.getCode(), record.getBusinessType())) {
            outboundInfo.setOrderTypes("disposal");
            outboundInfo.setShippingMethods("truck");
            outboundInfo.setSelfPickupFlag(Objects.nonNull(record.getSelfDelivery())&&record.getSelfDelivery()==1);
            outboundInfo.setPcsCount(Math.abs(mergeField.getTotalQuantity()));
        } else {
            // 订单属性（to C、to B等）
            String orderAttr = record.getOrderAttribute() != null ? record.getOrderAttribute() : "标准";
            outboundInfo.setOrderTypes(orderAttr);

            // 运输方式（快递、卡派）
            outboundInfo.setShippingMethods(record.getTransportMode());
            outboundInfo.setSelfPickupFlag(Objects.nonNull(record.getSelfDelivery())&&record.getSelfDelivery()==1);

            // 是否自提
//        Boolean isPickup = (Boolean) record.getExtFields().getOrDefault("isPickup", false);
//        outboundInfo.setSelfPickupFlag(isPickup);

            // 件数
            outboundInfo.setPcsCount(mergeField.getTotalQuantity());
            outboundInfo.setPalletType(mergeField.getPalletType());
            outboundInfo.setPalletCount(mergeField.getTotalPalletCount());

            // 箱数、SKU种数
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");

            outboundInfo.setBoxCount(mergeField.getTotalBoxCount());
            outboundInfo.setSkuKinds(mergeField.getTotalSkuCount());
            Optional.ofNullable(record.getProductLabel()).ifPresent(x -> outboundInfo.setSkuTagCount(Integer.parseInt(x)));
            Optional.ofNullable(record.getOuterLabel()).ifPresent(x -> outboundInfo.setBoxMarkCount(new BigDecimal(x)));
            Optional.ofNullable(record.getPalletLabel()).ifPresent(x -> outboundInfo.setPalletMarkCount(x));
            Optional.ofNullable(record.getEstimatedArrivelTime()).ifPresent(x -> {
                LocalDate localDate = LocalDate.parse(x, formatter);
                long daysBetween = ChronoUnit.DAYS.between(record.getBillingDate(), localDate);
                outboundInfo.setSelfPickupDays(new BigDecimal(daysBetween));
            });
        }

        request.setOutboundInfo(outboundInfo);
    }

    /**
     * 构建仓租费请求参数
     */
    private void buildStorageRequest(PriceCalculateRequest request, StandardizedRecord record) {
        PriceCalculateRequest.ComplianceInfo complianceInfo = new PriceCalculateRequest.ComplianceInfo();

        // 库存类型
        String inventoryType = StrUtil.equalsIgnoreCase(record.getIsDefective(), "Y") ? "good" : "defective";
        complianceInfo.setInventoryTypes(inventoryType);

        // 计算类型（默认"单日库存费"）
        complianceInfo.setCalculationTypes("2");

        // 库龄
        if (record.getRentAge() != null) {
            complianceInfo.setInventoryAge(record.getRentAge());
        }

        complianceInfo.setInboundPassTypes("standard");

        // 库龄类型（1:天、2:月、3:周）
        complianceInfo.setInventoryAgeType(1);

        // 计量单位（1:件、2:托）
        complianceInfo.setCountType(1);

        // 件数/托数
        complianceInfo.setCount(record.getQuantity());

        request.setComplianceInfo(complianceInfo);

        PriceCalculateRequest.ProductInfo productInfo = request.getProductInfo();
        productInfo.setModel(null);
        request.setProductInfo(productInfo);
    }

    /**
     * 构建空响应（发生异常时）
     */
    private PriceCalculateResponse buildEmptyResponse(String errorMessage) {
        return PriceCalculateResponse.builder()
                .calculationResult(PriceCalculateResponse.CalculationResult.builder()
                        .factory("")
                        .exchangeRate(BigDecimal.ZERO)
                        .build())
                .priceCard(new PriceCard())
                .totalFee(PriceCalculateResponse.TotalFee.builder()
                        .localTotalAmount(BigDecimal.ZERO)
                        .foreignTotalAmount(BigDecimal.ZERO)
                        .currency("USD")
                        .build())
                .build();
    }

    /**
     * 从响应中获取总费用
     *
     * @param response 价卡计算响应
     * @return 总费用（本币）
     */
    public BigDecimal getTotalAmount(PriceCalculateResponse response) {
        if (response == null || response.getTotalFee() == null) {
            return BigDecimal.ZERO;
        }
        return response.getTotalFee().getLocalTotalAmount() != null ? 
                response.getTotalFee().getLocalTotalAmount() : BigDecimal.ZERO;
    }

    /**
     * 从响应中获取错误信息
     *
     * @param response 价卡计算响应
     * @return 错误信息
     */
    public String getErrorMessage(PriceCalculateResponse response) {
        if (response == null) {
            return "响应为空";
        }
        return null;
    }

    /**
     * 从多商品项响应中获取总费用
     *
     * @param response 多商品项价卡计算响应
     * @return 总费用（本币）
     */
    public BigDecimal getTotalAmountWithItems(PriceCalculateWithItemsResponse response) {
        if (response == null || response.getTotalFee() == null) {
            return BigDecimal.ZERO;
        }
        return response.getTotalFee().getLocalTotalAmount() != null ?
                response.getTotalFee().getLocalTotalAmount() : BigDecimal.ZERO;
    }

    /**
     * 获取item标识（用于匹配item费用明细）
     *
     * @param record 标准化记录
     * @return item标识
     */
    public String getItemIdentifier(StandardizedRecord record) {
        String item = record.getItemCode();
        String overseasSku = record.getOverseasSku();
        return item+(StrUtil.isNotBlank(overseasSku) ? ("_"+overseasSku) : "_");
    }

    /**
     * 将calculateWithItems返回的费用结果分摊到各个records上
     * 
     * <p>分摊规则：
     * <ul>
     *   <li>item费用明细：按照item匹配到对应的明细上
     *     <ul>
     *       <li>同一个item只有一条明细：不用分摊，直接赋值</li>
     *       <li>同一个item有多条明细：按数量分摊</li>
     *     </ul>
     *   </li>
     *   <li>总体费用项：按照原有的分摊逻辑（按数量比例分摊）</li>
     * </ul>
     *
     * @param records  原始标准化记录列表
     * @param response calculateWithItems返回的响应
     * @return 带有分摊费用的记录费用明细Map（key: sourceDetailId, value: 该记录的所有费用明细）
     */
    public Map<String, List<AllocatedFeeDetail>> allocateFeeResultsToRecords(
            List<StandardizedRecord> records,
            PriceCalculateWithItemsResponse response) {

        Map<String, List<AllocatedFeeDetail>> resultMap = new HashMap<>();

        if (records == null || records.isEmpty() || response == null) {
            return resultMap;
        }

        // 初始化每条记录的费用明细列表
        for (StandardizedRecord record : records) {
            resultMap.put(record.getSourceDetailId(), new ArrayList<>());
        }

        // 1. 处理每个item的费用明细
        if (response.getItemFeeResults() != null) {
            allocateItemFees(records, response.getItemFeeResults(), resultMap);
        }

        // 2. 处理总体费用项（使用原分摊逻辑）
        if (response.getTotalFeeCategoryResults() != null) {
            allocateTotalFees(records, response.getTotalFeeCategoryResults(), resultMap);
        }

        return resultMap;
    }

    /**
     * 分摊item费用明细到对应的records
     */
    private void allocateItemFees(List<StandardizedRecord> records,
                                  List<ItemFeeResult> itemFeeResults,
                                  Map<String, List<AllocatedFeeDetail>> resultMap) {

        // 按item标识分组records
        Map<String, List<StandardizedRecord>> recordsByItem = new HashMap<>();
        for (StandardizedRecord record : records) {
            String itemId = getItemIdentifier(record);
            recordsByItem.computeIfAbsent(itemId, k -> new ArrayList<>()).add(record);
        }

        // 遍历每个item的费用结果
        for (ItemFeeResult itemFeeResult : itemFeeResults) {
            String itemId = itemFeeResult.getItem();
            List<StandardizedRecord> matchedRecords = recordsByItem.get(itemId);

            if (matchedRecords == null || matchedRecords.isEmpty()) {
                log.warn("未找到匹配的record: itemId={}", itemId);
                continue;
            }

            // 如果该item只有一条明细，不用分摊
            if (matchedRecords.size() == 1) {
                StandardizedRecord record = matchedRecords.get(0);
                List<AllocatedFeeDetail> feeDetails = resultMap.get(record.getSourceDetailId());
                addItemFeesToRecord(itemFeeResult, feeDetails, BigDecimal.ONE, false);
            } else {
                // 多条明细，按数量分摊
                allocateItemFeesToMultipleRecords(itemFeeResult, matchedRecords, resultMap);
            }
        }
    }

    /**
     * 将item费用分摊到多条匹配的records上（按数量比例分摊）
     */
    private void allocateItemFeesToMultipleRecords(ItemFeeResult itemFeeResult,
                                                    List<StandardizedRecord> matchedRecords,
                                                    Map<String, List<AllocatedFeeDetail>> resultMap) {

        // 计算总数量
        int totalQuantity = matchedRecords.stream()
                .mapToInt(r -> r.getQuantity() != null ? r.getQuantity() : 0)
                .sum();

        if (totalQuantity == 0) {
            log.warn("item总数量为0，无法分摊: itemId={}", itemFeeResult.getItem());
            return;
        }

        BigDecimal totalQtyDecimal = BigDecimal.valueOf(totalQuantity);
        BigDecimal allocatedLocalTotal = BigDecimal.ZERO;
        BigDecimal allocatedForeignTotal = BigDecimal.ZERO;

        for (int i = 0; i < matchedRecords.size(); i++) {
            StandardizedRecord record = matchedRecords.get(i);
            int qty = record.getQuantity() != null ? record.getQuantity() : 0;
            BigDecimal ratio = BigDecimal.valueOf(qty).divide(totalQtyDecimal, 6, RoundingMode.HALF_UP);

            List<AllocatedFeeDetail> feeDetails = resultMap.get(record.getSourceDetailId());

            // 最后一条记录使用差额，确保分摊总额正确
            boolean isLast = (i == matchedRecords.size() - 1);
            if (isLast) {
                addItemFeesToRecordWithRemainder(itemFeeResult, feeDetails,
                        allocatedLocalTotal, allocatedForeignTotal);
            } else {
                addItemFeesToRecord(itemFeeResult, feeDetails, ratio, true);
                // 累计已分摊金额
                if (itemFeeResult.getFeeCategoryResults() != null) {
                    for (FeeCategoryResult catResult : itemFeeResult.getFeeCategoryResults()) {
                        if (catResult.getFeeItems() != null) {
                            for (FeeItemResult feeItem : catResult.getFeeItems()) {
                                if (feeItem.getAmountLocal() != null) {
                                    allocatedLocalTotal = allocatedLocalTotal.add(
                                            feeItem.getAmountLocal().multiply(ratio).setScale(10, RoundingMode.HALF_UP));
                                }
                                if (feeItem.getAmountForeign() != null) {
                                    allocatedForeignTotal = allocatedForeignTotal.add(
                                            feeItem.getAmountForeign().multiply(ratio).setScale(10, RoundingMode.HALF_UP));
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    /**
     * 将item费用明细添加到记录的费用列表中
     */
    private void addItemFeesToRecord(ItemFeeResult itemFeeResult,
                                     List<AllocatedFeeDetail> feeDetails,
                                     BigDecimal ratio,
                                     boolean applyRatio) {

        if (itemFeeResult.getFeeCategoryResults() == null) {
            return;
        }

        for (FeeCategoryResult catResult : itemFeeResult.getFeeCategoryResults()) {
            if (catResult.getFeeItems() == null) {
                continue;
            }

            for (FeeItemResult feeItem : catResult.getFeeItems()) {
                AllocatedFeeDetail detail = new AllocatedFeeDetail();
                detail.setFeeCategory(catResult.getFeeCategory());
                detail.setFeeItem(feeItem.getFeeItem());
                detail.setItem(itemFeeResult.getItem());
                detail.setFromItemFee(true);

                if (applyRatio) {
                    detail.setAmountLocal(feeItem.getAmountLocal() != null ?
                            feeItem.getAmountLocal().multiply(ratio).setScale(10, RoundingMode.HALF_UP) : BigDecimal.ZERO);
                    detail.setAmountForeign(feeItem.getAmountForeign() != null ?
                            feeItem.getAmountForeign().multiply(ratio).setScale(10, RoundingMode.HALF_UP) : BigDecimal.ZERO);
                } else {
                    detail.setAmountLocal(feeItem.getAmountLocal() != null ? feeItem.getAmountLocal() : BigDecimal.ZERO);
                    detail.setAmountForeign(feeItem.getAmountForeign() != null ? feeItem.getAmountForeign() : BigDecimal.ZERO);
                }

                detail.setCurrencyLocal(feeItem.getCurrencyLocal());
                detail.setCurrencyForeign(feeItem.getCurrencyForeign());

                feeDetails.add(detail);
            }
        }
    }

    /**
     * 将item费用明细添加到最后一条记录（使用差额确保分摊总额正确）
     */
    private void addItemFeesToRecordWithRemainder(ItemFeeResult itemFeeResult,
                                                   List<AllocatedFeeDetail> feeDetails,
                                                   BigDecimal allocatedLocalTotal,
                                                   BigDecimal allocatedForeignTotal) {

        if (itemFeeResult.getFeeCategoryResults() == null) {
            return;
        }

        BigDecimal usedLocalForCategory = BigDecimal.ZERO;
        BigDecimal usedForeignForCategory = BigDecimal.ZERO;

        for (FeeCategoryResult catResult : itemFeeResult.getFeeCategoryResults()) {
            if (catResult.getFeeItems() == null) {
                continue;
            }

            for (FeeItemResult feeItem : catResult.getFeeItems()) {
                AllocatedFeeDetail detail = new AllocatedFeeDetail();
                detail.setFeeCategory(catResult.getFeeCategory());
                detail.setFeeItem(feeItem.getFeeItem());
                detail.setItem(itemFeeResult.getItem());
                detail.setFromItemFee(true);

                // 使用差额
                BigDecimal originalLocal = feeItem.getAmountLocal() != null ? feeItem.getAmountLocal() : BigDecimal.ZERO;
                BigDecimal originalForeign = feeItem.getAmountForeign() != null ? feeItem.getAmountForeign() : BigDecimal.ZERO;

                detail.setAmountLocal(originalLocal.subtract(allocatedLocalTotal).subtract(usedLocalForCategory));
                detail.setAmountForeign(originalForeign.subtract(allocatedForeignTotal).subtract(usedForeignForCategory));

                usedLocalForCategory = usedLocalForCategory.add(detail.getAmountLocal());
                usedForeignForCategory = usedForeignForCategory.add(detail.getAmountForeign());

                detail.setCurrencyLocal(feeItem.getCurrencyLocal());
                detail.setCurrencyForeign(feeItem.getCurrencyForeign());

                feeDetails.add(detail);
            }
        }
    }

    /**
     * 分摊总体费用项到所有records（按原分摊逻辑：按数量比例）
     */
    private void allocateTotalFees(List<StandardizedRecord> records,
                                   List<FeeCategoryResult> totalFeeCategoryResults,
                                   Map<String, List<AllocatedFeeDetail>> resultMap) {

        // 计算总数量
        int totalQuantity = records.stream()
                .mapToInt(r -> r.getQuantity() != null ? r.getQuantity() : 0)
                .sum();

        if (totalQuantity == 0) {
            log.warn("总数量为0，无法分摊总体费用项");
            return;
        }

        BigDecimal totalQtyDecimal = BigDecimal.valueOf(totalQuantity);

        // 遍历每个费项分类
        for (FeeCategoryResult catResult : totalFeeCategoryResults) {
            if (catResult.getFeeItems() == null) {
                continue;
            }

            // 遍历每个费用项
            for (FeeItemResult feeItem : catResult.getFeeItems()) {
                BigDecimal feeItemLocalAmount = feeItem.getAmountLocal() != null ? feeItem.getAmountLocal() : BigDecimal.ZERO;
                BigDecimal feeItemForeignAmount = feeItem.getAmountForeign() != null ? feeItem.getAmountForeign() : BigDecimal.ZERO;

                if (feeItemLocalAmount.compareTo(BigDecimal.ZERO) <= 0 && feeItemForeignAmount.compareTo(BigDecimal.ZERO) <= 0) {
                    continue;
                }

                BigDecimal allocatedLocalTotal = BigDecimal.ZERO;
                BigDecimal allocatedForeignTotal = BigDecimal.ZERO;

                for (int i = 0; i < records.size(); i++) {
                    StandardizedRecord record = records.get(i);
                    int qty = record.getQuantity() != null ? record.getQuantity() : 0;

                    AllocatedFeeDetail detail = new AllocatedFeeDetail();
                    detail.setFeeCategory(catResult.getFeeCategory());
                    detail.setFeeItem(feeItem.getFeeItem());
                    detail.setItem(null); // 总体费用项没有特定item
                    detail.setFromItemFee(false);
                    detail.setCurrencyLocal(feeItem.getCurrencyLocal());
                    detail.setCurrencyForeign(feeItem.getCurrencyForeign());

                    if (i == records.size() - 1) {
                        // 最后一条记录使用差额
                        detail.setAmountLocal(feeItemLocalAmount.subtract(allocatedLocalTotal));
                        detail.setAmountForeign(feeItemForeignAmount.subtract(allocatedForeignTotal));
                    } else {
                        // 按数量比例分摊
                        BigDecimal ratio = BigDecimal.valueOf(qty).divide(totalQtyDecimal, 6, RoundingMode.HALF_UP);
                        detail.setAmountLocal(feeItemLocalAmount.multiply(ratio).setScale(10, RoundingMode.HALF_UP));
                        detail.setAmountForeign(feeItemForeignAmount.multiply(ratio).setScale(10, RoundingMode.HALF_UP));
                        allocatedLocalTotal = allocatedLocalTotal.add(detail.getAmountLocal());
                        allocatedForeignTotal = allocatedForeignTotal.add(detail.getAmountForeign());
                    }

                    resultMap.get(record.getSourceDetailId()).add(detail);
                }
            }
        }
    }

    /**
     * 分摊后的费用明细
     */
    @lombok.Data
    public static class AllocatedFeeDetail {
        /**
         * 费项分类
         */
        private String feeCategory;

        /**
         * 费用项名称
         */
        private String feeItem;

        /**
         * 商品项标识（仅item费用有值）
         */
        private String item;

        /**
         * 金额（本币）
         */
        private BigDecimal amountLocal;

        /**
         * 金额（外币）
         */
        private BigDecimal amountForeign;

        /**
         * 币种（本币）
         */
        private String currencyLocal;

        /**
         * 币种（外币）
         */
        private String currencyForeign;

        /**
         * 是否来自item费用（true: item费用, false: 总体费用项）
         */
        private boolean fromItemFee;
    }
}
