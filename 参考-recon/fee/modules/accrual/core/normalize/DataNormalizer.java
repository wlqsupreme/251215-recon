package org.bsq.tms.fee.modules.accrual.core.normalize;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.fee.common.util.SmartStringUtil;
import org.bsq.tms.fee.modules.accrual.config.FieldMappingConfig;
import org.bsq.tms.fee.modules.accrual.domain.dto.AccrualTaskContext;
import org.bsq.tms.fee.modules.accrual.domain.dto.StandardizedRecord;
import org.bsq.tms.fee.modules.accrual.enums.SourceTypeEnum;
import org.bsq.tms.fee.modules.base.domain.entity.BaseCountry;
import org.bsq.tms.fee.modules.base.domain.entity.BaseSystemGoodsModelRelation;
import org.bsq.tms.fee.modules.base.domain.entity.BaseTransportMode;
import org.bsq.tms.fee.modules.base.domain.entity.BaseWarehouse;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 字段标准化器
 * 将不同来源的原始数据转换为统一的标准化记录
 * 
 * <p>核心功能：
 * <ul>
 *   <li>基于 FieldMappingConfig 进行字段映射</li>
 *   <li>三场景（OUTBOUND/RENT/MANUAL）统一标准化</li>
 *   <li>数据类型转换与校验</li>
 *   <li>缺失字段标记与质量问题收集</li>
 * </ul>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DataNormalizer {

    private final FieldMappingConfig fieldMappingConfig;

    /**
     * 标准化数据
     *
     * @param rawDataList 原始数据列表
     * @param context     任务上下文
     * @return 标准化记录列表
     */
    public List<StandardizedRecord> normalize(List<Map<String, Object>> rawDataList,
                                              AccrualTaskContext context,
                                              List<BaseTransportMode> baseTransportModes,
                                              List<BaseWarehouse> baseWarehouses,
                                              Map<String, BaseSystemGoodsModelRelation> modelRelationMap,
                                              List<BaseCountry> baseCountries) {
        log.info("开始标准化数据: taskId={}, sourceType={}, rawCount={}",
                context.getTaskId(),
                context.getSourceType().getCode(),
                rawDataList.size());

        List<StandardizedRecord> standardizedRecords = new ArrayList<>();

        // 获取当前场景的字段映射配置
        String scene = context.getSourceType().getCode();
        Map<String, String> mappings = fieldMappingConfig.getMappingForScene(scene);

        if (mappings == null || mappings.isEmpty()) {
            log.warn("未找到字段映射配置: scene={}", scene);
            return standardizedRecords;
        }

        // 逐条标准化
        for (Map<String, Object> rawData : rawDataList) {
            try {
                StandardizedRecord record = normalizeRecord(rawData, mappings, context, baseTransportModes, baseWarehouses, modelRelationMap, baseCountries);
                standardizedRecords.add(record);
            } catch (Exception e) {
                log.error("标准化记录失败: rawData={}", rawData, e);
                // 继续处理下一条，不中断整个流程
            }
        }

        log.info("数据标准化完成: taskId={}, standardizedCount={}", 
                context.getTaskId(), standardizedRecords.size());
        return standardizedRecords;
    }

    /**
     * 标准化单条记录
     *
     * @param rawData  原始数据
     * @param mappings 字段映射配置
     * @param context  任务上下文
     * @return 标准化记录
     */
    private StandardizedRecord normalizeRecord(Map<String, Object> rawData,
                                                Map<String, String> mappings,
                                                AccrualTaskContext context,
                                                List<BaseTransportMode> baseTransportModes,
                                                List<BaseWarehouse> baseWarehouses,
                                                Map<String, BaseSystemGoodsModelRelation> modelMappings,
                                                List<BaseCountry> baseCountries) {
        StandardizedRecord record = new StandardizedRecord();

        // 基础维度字段
        record.setBillingDate(getLocalDate(rawData, mappings.get("billing_date"), "billing_date"));
        record.setBusinessType(getString(rawData, mappings.get("business_type"), "business_type"));
        String warehouseCode = getString(rawData, mappings.get("warehouse_code"), "warehouse_code");
        record.setDestinationWarehouseCode(getString(rawData, mappings.get("destination_warehouse_code"), "destination_warehouse_code"));
        record.setBusinessCode(getString(rawData, mappings.get("business_code"), "business_code"));
        if (org.apache.commons.lang3.StringUtils.isBlank(getString(rawData, mappings.get("country_code"), "country_code"))) {
            if (org.apache.commons.lang3.StringUtils.isNotBlank(warehouseCode)) {
                baseWarehouses.stream().filter(warehouse -> Objects.equals(warehouseCode, warehouse.getStoreCode())).findAny().ifPresent(e -> {
                    record.setCountry(e.getCountryCode());
                    record.setStoreCode(e.getWarehouseCode());
                    record.setWarehouseName(e.getWarehouseDesc());
                });
            }
        } else {
            if (org.apache.commons.lang3.StringUtils.isNotBlank(warehouseCode)) {
                baseWarehouses.stream().filter(warehouse -> Objects.equals(warehouseCode, warehouse.getStoreCode())).findAny().ifPresent(e -> {
                    record.setStoreCode(e.getWarehouseCode());
                    record.setWarehouseName(e.getWarehouseDesc());
                });
            }
            record.setCountry(getString(rawData, mappings.get("country_code"), "country_code"));
        }
        baseCountries.stream().filter(c -> Objects.equals(record.getCountry(), c.getCountryIso2())).findAny().ifPresent(x -> {
            record.setCurrency(x.getCurrencyCode());
        });
        if (org.apache.commons.lang3.StringUtils.isNotBlank(record.getDestinationWarehouseCode())) {
            baseWarehouses.stream().filter(warehouse -> Objects.equals(record.getDestinationWarehouseCode(), warehouse.getStoreCode())).findAny().ifPresent(e -> {
                record.setDestinationStoreCode(e.getWarehouseCode());
            });
        }
        record.setPayCompany(getString(rawData, mappings.get("pay_company"), "pay_company"));
        record.setServiceProvider(getString(rawData, mappings.get("service_provider"), "service_provider"));
        record.setWarehouseCode(warehouseCode);
        record.setShopCode(getString(rawData, mappings.get("shop_code"), "shop_code"));
        record.setChannel(getString(rawData, mappings.get("channel"), "channel"));
        record.setChannelCode(getString(rawData, mappings.get("channel_code"), "channel_code"));
        record.setVcType(getString(rawData, mappings.get("vc_type"), "vc_type"));
        record.setIsDeliveryByEc(getString(rawData, mappings.get("is_delivery_by_ec"), "is_delivery_by_ec"));
        record.setIsFullTruck(getString(rawData, mappings.get("is_full_truck"), "is_full_truck"));
        // 业务类型维度
        record.setFeeTypeLevel1(getString(rawData, mappings.get("fee_type_level1"), "fee_type_level1"));
        record.setFeeTypeLevel2(getString(rawData, mappings.get("fee_type_level2"), "fee_type_level2"));
        record.setFeeTypeLevel3(getString(rawData, mappings.get("fee_type_level3"), "fee_type_level3"));
        record.setOverseasOrderCode(getString(rawData, mappings.get("overseas_order_code"), "overseas_order_code"));
        record.setPlatformOrderCode(getString(rawData, mappings.get("platform_order_code"), "platform_order_code"));
        // 物流信息
        record.setCarrier(getString(rawData, mappings.get("carrier"), "carrier"));
        record.setFcCode(getString(rawData, mappings.get("fc_code"), "fc_code"));
        String shippingMethod = getString(rawData, mappings.get("shipping_method"), "shipping_method");
        String shippingChannel = getString(rawData, mappings.get("shipping_channel"), "shipping_channel");
        if (Objects.nonNull(shippingMethod)) {
            baseTransportModes.stream().filter(transportMode -> transportMode.getTransportCode().equals(shippingMethod)).findAny().ifPresent(mode -> {
                record.setTransportMode(mode.getTransportCategory());
                record.setSelfDelivery(mode.getSelfDelivery());
                record.setTransportName(mode.getTransportName());
                record.setIsPallet(mode.getIsPallet());
            });
        }
        if (org.apache.commons.lang3.StringUtils.isBlank(record.getTransportMode())) {
            if (Objects.nonNull(shippingChannel)) {
                baseTransportModes.stream().filter(transportMode -> transportMode.getTransportCode().equals(shippingChannel)).findAny().ifPresent(mode -> {
                    record.setTransportMode(mode.getTransportCategory());
                    record.setSelfDelivery(mode.getSelfDelivery());
                    record.setTransportName(mode.getTransportName());
                });
            }
        }
        record.setShippingChannel(shippingChannel);
        record.setTransportChannel(shippingChannel);
        record.setLogisticsSupplier(getString(rawData, mappings.get("logistics_supplier"), "logistics_supplier"));
        record.setTrackingNo(getString(rawData, mappings.get("tracking_number"), "tracking_number"));

        // 单据信息
        record.setSourceDocNo(getString(rawData, mappings.get("source_doc_no"), "source_doc_no"));
        record.setSourceDetailId(getString(rawData, mappings.get("source_detail_id"), "source_detail_id"));
        record.setSystemOutboundNo(getString(rawData, mappings.get("system_outbound_no"), "system_outbound_no"));
        record.setOverseasWarehouseNo(getString(rawData, mappings.get("overseas_warehouse_no"), "overseas_warehouse_no"));
        record.setPlatformOrderNo(getString(rawData, mappings.get("platform_order_code"), "platform_order_code"));

        // SKU/ITEM信息
        record.setOverseasSku(getString(rawData, mappings.get("overseas_sku"), "overseas_sku"));
        record.setItemCode(getString(rawData, mappings.get("item"), "item"));
        record.setModel(getString(rawData, mappings.get("model"), "model"));
        // 根据itemCode和country从映射表获取model
        String itemCode = record.getItemCode();
        String country = record.getCountry();
        BaseSystemGoodsModelRelation relation = null;
        if (itemCode != null && country != null) {
            String key = SmartStringUtil.getRowUnionKey(itemCode, country);
            relation = modelMappings.get(key);
        }
        // 如果映射表中没有找到，则使用原始数据中的model
        if (relation != null) {
            record.setModel(relation.getOldModel());
        }

        // 数量/重量/体积
        record.setQuantity(getInteger(rawData, mappings.get("quantity"), "quantity"));
        record.setOrderQuantity(getInteger(rawData, mappings.get("order_quantity"), "order_quantity"));
        record.setWeightKg(getBigDecimal(rawData, mappings.get("weight_kg"), "weight_kg"));
        record.setVolumeCbm(getBigDecimal(rawData, mappings.get("volume_cm3"), "volume_cm3"));
        record.setLengthCm(getBigDecimal(rawData, mappings.get("length_cm"), "length_cm"));
        record.setWidthCm(getBigDecimal(rawData, mappings.get("width_cm"), "width_cm"));
        record.setHeightCm(getBigDecimal(rawData, mappings.get("height_cm"), "height_cm"));

        // 仓租特有字段
        if (context.getSourceType() == SourceTypeEnum.RENT) {
            record.setRentAge(getInteger(rawData, mappings.get("rent_age"), "rent_age"));
            record.setRentAgeBucket(getString(rawData, mappings.get("rent_age_bucket"), "rent_age_bucket"));
            record.setZoneCode(getString(rawData, mappings.get("zone_code"), "zone_code"));
        }

        // 产品信息
        record.setProductLine(getString(rawData, mappings.get("product_line"), "product_line"));
        record.setCategoryLv1(getString(rawData, mappings.get("category_lv1"), "category_lv1"));
        record.setCategoryLv3(getString(rawData, mappings.get("category_lv3"), "category_lv3"));

        // 标签信息
        record.setProductLabel(getString(rawData, mappings.get("product_label"), "product_label"));
        record.setOuterLabel(getString(rawData, mappings.get("box_label"), "box_label"));
        record.setPalletLabel(getInteger(rawData, mappings.get("pallet_label"), "pallet_label"));
        record.setOverlengthPalletLabel(getInteger(rawData, mappings.get("overlength_pallet_label"), "overlength_pallet_label"));
        record.setBoxCount(getInteger(rawData, mappings.get("box_quantity"), "box_quantity"));
        record.setBoxQuantity(getInteger(rawData, mappings.get("box_quantity"), "box_quantity"));
        record.setPalletQuantity(getInteger(rawData, mappings.get("pallet_quantity"), "pallet_quantity"));
        record.setExtraPalletQuantity(getInteger(rawData, mappings.get("extra_pallet_quantity"), "extra_pallet_quantity"));
        // 柜信息
        record.setContainerCount(getInteger(rawData, mappings.get("cabinet_quantity"), "cabinet_quantity"));
        record.setContainerType(getString(rawData, mappings.get("cabinet_type"), "cabinet_type"));

        // 时间字段
        record.setOverseasOutboundTime(getLocalDateTime(rawData, mappings.get("overseas_outbound_time"), "overseas_outbound_time"));
        record.setPaymentTime(getLocalDateTime(rawData, mappings.get("payment_time"), "payment_time"));
        record.setEstimatedArrivelTime(getString(rawData, mappings.get("estimated_arrivel_time"), "estimated_arrivel_time"));
        // 其他字段
        record.setCurrency(getString(rawData, mappings.get("currency_code"), "currency_code"));
        record.setRateStandard(getString(rawData, mappings.get("rate_standard"), "rate_standard"));
        record.setIsa(getString(rawData, mappings.get("isa"), "isa"));
        record.setDataVersion(context.getTaskId() + "-" + context.getTriggerMode().getCode());

        // 数据质量校验
        validateRecord(record);

        return record;
    }

    /**
     * 校验记录并收集质量问题
     *
     * @param record 标准化记录
     */
    private void validateRecord(StandardizedRecord record) {
        List<String> issues = record.getQualityIssues();

        // 必填字段校验
        if (record.getBillingDate() == null) {
            issues.add("计费日期为空");
        }
        if (!StringUtils.hasText(record.getWarehouseCode())) {
            issues.add("仓库代码为空");
        }
        if (!Objects.equals("OUT_SCRAP", record.getBusinessType())) {
            if (record.getQuantity() == null || record.getQuantity() <= 0) {
                issues.add("计提数量无效");
            }
        }

        // 记录质量问题数量
        if (!issues.isEmpty()) {
            log.debug("记录存在质量问题: sourceDetailId={}, issues={}",
                    record.getSourceDetailId(), issues);
        }
    }

    // ========== 类型转换工具方法 ==========

    private String getString(Map<String, Object> data, String mapping, String key) {
        if (mapping == null) return data.get(key) == null ? null : data.get(key).toString();
        Object value = data.get(extractFieldName(mapping));
        return value != null ? value.toString() : null;
    }

    private Integer getInteger(Map<String, Object> data, String mapping, String key) {
        if (mapping == null) return data.get(key) == null ? null : (Integer) data.get(key);
        Object value = data.get(extractFieldName(mapping));
        if (value == null) return null;
        if (value instanceof Integer) return (Integer) value;
        try {
            return Integer.parseInt(value.toString());
        } catch (NumberFormatException e) {
            log.warn("整数转换失败: mapping={}, value={}", mapping, value);
            return null;
        }
    }

    private BigDecimal getBigDecimal(Map<String, Object> data, String mapping, String key) {
        if (mapping == null) return data.get(key) == null ? null : (BigDecimal) data.get(key);
        Object value = data.get(extractFieldName(mapping));
        if (value == null) return null;
        if (value instanceof BigDecimal) return (BigDecimal) value;
        try {
            return new BigDecimal(value.toString());
        } catch (NumberFormatException e) {
            log.warn("数值转换失败: mapping={}, value={}", mapping, value);
            return null;
        }
    }

    private LocalDate getLocalDate(Map<String, Object> data, String mapping, String key) {
        if (mapping == null) return data.get(key) == null ? null : (LocalDate) data.get(key);
        Object value = data.get(extractFieldName(mapping));
        if (value == null) return null;
        if (value instanceof LocalDate) return (LocalDate) value;
        if (value instanceof java.sql.Date) {
            return ((java.sql.Date) value).toLocalDate();
        }
        // 其他日期类型转换...
        return null;
    }

    private LocalDateTime getLocalDateTime(Map<String, Object> data, String mapping, String key) {
        if (mapping == null) return data.get(key) == null ? null : (LocalDateTime) data.get(key);
        Object value = data.get(extractFieldName(mapping));
        if (value == null) return null;
        if (value instanceof LocalDateTime) return (LocalDateTime) value;
        if (value instanceof java.sql.Timestamp) {
            return ((java.sql.Timestamp) value).toLocalDateTime();
        }
        // 其他时间类型转换...
        return null;
    }

    /**
     * 从映射表达式中提取字段名
     * 例如："warehouse_order.billing_date" -> "billing_date"
     *
     * @param mapping 映射表达式
     * @return 字段名
     */
    private String extractFieldName(String mapping) {
        if (mapping == null) return null;
        int dotIndex = mapping.lastIndexOf('.');
        return dotIndex > 0 ? mapping.substring(dotIndex + 1) : mapping;
    }
}

