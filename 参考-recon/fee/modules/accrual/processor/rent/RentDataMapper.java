package org.bsq.tms.fee.modules.accrual.processor.rent;

import cn.hutool.core.date.DateUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.bsq.tms.fee.modules.accrual.domain.dto.AccrualTaskContext;
import org.bsq.tms.fee.modules.accrual.domain.dto.StandardizedRecord;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * 仓租数据映射器
 * 负责将原始数据映射为标准化记录和计算结果
 * 
 * <p>根据仓租费用计提逻辑文档中的"映射明细总览"进行字段映射
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RentDataMapper {

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    /**
     * 将原始数据映射为计算结果
     *
     * @param rawData 原始数据列表
     * @param context 任务上下文
     * @return 计算结果列表
     */
    public List<StandardizedRecord> mapToCalculationResults(List<Map<String, Object>> rawData, 
                                                           AccrualTaskContext context) {
        if (rawData.isEmpty()) {
            log.warn("未抽取到数据，任务结束: taskId={}", context.getTaskId());
            return Collections.emptyList();
        }
        log.info("开始映射仓租数据: taskId={}, recordCount={}", 
                context.getTaskId(), rawData.size());

        List<StandardizedRecord> results = new ArrayList<>();

        for (Map<String, Object> record : rawData) {
            try {
                StandardizedRecord result = mapSingleRecord(record);
                results.add(result);
            } catch (Exception e) {
                log.error("数据映射失败: record={}", record, e);
                // 创建失败记录
                StandardizedRecord failedResult = createFailedResult(record, e.getMessage());
                results.add(failedResult);
            }
        }

        log.info("仓租数据映射完成: taskId={}, resultCount={}", 
                context.getTaskId(), results.size());
        return results;
    }

    /**
     * 映射单条记录
     */
    private StandardizedRecord mapSingleRecord(Map<String, Object> record) {
        // 创建标准化记录
        StandardizedRecord standardizedRecord = new StandardizedRecord();
        
        // 基础字段映射
        mapBasicFields(record, standardizedRecord);
        
        // 仓租特有字段映射
        mapRentSpecificFields(record, standardizedRecord);
        
        // 维表关联字段映射
        mapDimensionFields(record, standardizedRecord);
        
        // 预设置成功状态，具体计算在RentCalculationEngine中进行
        standardizedRecord.setSuccess(true);
        
        return standardizedRecord;
    }

    /**
     * 映射基础字段
     */
    private void mapBasicFields(Map<String, Object> record, StandardizedRecord standardizedRecord) {
        // 生成唯一ID
        standardizedRecord.setSourceDetailId(UUID.randomUUID().toString());

        Long id = getLongValue(record, "id");
        standardizedRecord.setSourceId(id);
        
        // 计费日期
        String billingDate = getDateValue(record, "billing_date");
        if (StringUtils.isNotBlank(billingDate)) {
            try {
                standardizedRecord.setBillingDate(LocalDate.parse(billingDate, DATE_FORMATTER));
            } catch (Exception e) {
                log.warn("计费日期格式错误: {}", billingDate);
            }
        }

        standardizedRecord.setBizTypeLevel1("STORAGE");
        standardizedRecord.setBizTypeLevel2("STORAGE_FEE");
        standardizedRecord.setBizTypeLevel3("STORAGE_FEE_DETAIL");

        // 仓库信息
        standardizedRecord.setWarehouseCode(getStringValue(record, "warehouse_code"));
        standardizedRecord.setWarehouseName(getStringValue(record, "warehouse_desc", "warehouse_name"));
        standardizedRecord.setServiceProvider(getStringValue(record, "bestqi_supplier_name"));
        standardizedRecord.setPayCompany(getStringValue(record, "pay_company_name"));

        // 国家代码
        standardizedRecord.setCountry(getStringValue(record, "country_code"));
        
        // 服务商信息
        standardizedRecord.setPayCompany(getStringValue(record, "pay_company_code", "pay_company_name"));
        
        // 渠道信息
        standardizedRecord.setChannel(getStringValue(record, "channel", "channel_name"));
        
        // 商品信息
        standardizedRecord.setOverseasSku(getStringValue(record, "overseas_sku", "overseas_warehouse_sku"));
        standardizedRecord.setItemCode(getStringValue(record, "item_code", "item"));
        standardizedRecord.setModel(getStringValue(record, "model"));

        // 数量信息
        String quantityStr = getStringValue(record, "quantity", "inventory_qty");
        if (StringUtils.isNotBlank(quantityStr)) {
            try {
                Integer inventoryQty = Integer.valueOf(quantityStr);
                standardizedRecord.setQuantity(inventoryQty);
                standardizedRecord.setOrderQuantity(inventoryQty);
            } catch (NumberFormatException e) {
                log.warn("数量格式错误: {}", quantityStr);
            }
        }

        String channelQtyStr = getStringValue(record, "channel_qty");
        if (StringUtils.isNotBlank(channelQtyStr)) {
            try {
                Integer channelQty = Integer.valueOf(channelQtyStr);
                standardizedRecord.setChannelQty(channelQty);
            } catch (NumberFormatException e) {
                log.warn("库存数量格式错误: {}", channelQtyStr);
            }
        }
        
        // 体积重量信息
        standardizedRecord.setVolumeCbm(getBigDecimalValue(record, "volume", "total_volume_m3", "single_volume_m3"));
        standardizedRecord.setWeightKg(getBigDecimalValue(record, "weight", "gross_weight"));
        
        // 尺寸信息
        standardizedRecord.setLengthCm(getBigDecimalValue(record, "length_cm", "length"));
        standardizedRecord.setWidthCm(getBigDecimalValue(record, "width_cm", "width"));
        standardizedRecord.setHeightCm(getBigDecimalValue(record, "height_cm", "height"));

        // 费用
        standardizedRecord.setStorageRentFee(getBigDecimalValue(record, "storage_rent_fee"));

        // 币种
        standardizedRecord.setCurrency(getStringValue(record, "currency"));

        // 费用
        //standardizedRecord.setAmount(getBigDecimalValue(record, "storage_rent_fee"));
        //standardizedRecord.setUnitPrice(getBigDecimalValue(record, "storage_rent_fee"));
    }

    /**
     * 映射仓租特有字段
     */
    private void mapRentSpecificFields(Map<String, Object> record, StandardizedRecord standardizedRecord) {
        standardizedRecord.setFeeTypeLevel1(getStringValue(record, "fee_type_level1"));
        standardizedRecord.setFeeTypeLevel2(getStringValue(record, "fee_type_level2"));
        standardizedRecord.setFeeTypeLevel3(getStringValue(record, "fee_type_level3"));
        
        // 业务单号
        String bizDocNo = getStringValue(record, "inbound_order_no", "biz_doc_no");
        if (StringUtils.isBlank(bizDocNo)) {
            bizDocNo = UUID.randomUUID().toString(); // 生成UUID作为业务单号
        }
        //standardizedRecord.setBizDocNo(bizDocNo);

        // 是否不良品
        String isDefective = getStringValue(record, "is_defective");
        standardizedRecord.setIsDefective(isDefective);
        
        // 库龄信息
        Integer rentAge = getIntegerValue(record, "age", "inventory_age");
        standardizedRecord.setRentAge(rentAge);
        
        // 根据库龄计算库龄段
        if (rentAge != null) {
            standardizedRecord.setRentAgeBucket(calculateRentAgeBucket(rentAge));
        }
        
        // 费用维度（用于幂等控制）
        //String feeDimension = String.format("%s-%s-%s",
        //        standardizedRecord.getWarehouseCode(),
        //        "仓租",
        //        standardizedRecord.getBizDocNo());
        //standardizedRecord.setFeeDimension(feeDimension);
        //
        //// 原始仓租费用（用于场景1&2）
        //standardizedRecord.setUnitPrice(getBigDecimalValue(record, "storage_rent_fee"));
    }

    /**
     * 映射维表关联字段
     */
    private void mapDimensionFields(Map<String, Object> record, StandardizedRecord standardizedRecord) {
        // 商品维度信息
        standardizedRecord.setProductLine(getStringValue(record, "product_line"));
        standardizedRecord.setCategoryLv1(getStringValue(record, "category_lv1", "big_type"));
        standardizedRecord.setCategoryLv3(getStringValue(record, "category_lv3", "small_type"));
        standardizedRecord.setModel(getStringValue(record, "model", "model_code", "old_sku"));
    }

    /**
     * 计算库龄段
     */
    private String calculateRentAgeBucket(Integer rentAge) {
        if (rentAge == null) {
            return null;
        }
        
        if (rentAge <= 30) {
            return "0-30天";
        } else if (rentAge <= 60) {
            return "31-60天";
        } else if (rentAge <= 90) {
            return "61-90天";
        } else if (rentAge <= 120) {
            return "91-120天";
        } else if (rentAge <= 180) {
            return "121-180天";
        } else if (rentAge <= 270) {
            return "181-270天";
        } else if (rentAge <= 360) {
            return "271-360天";
        } else {
            return ">360天";
        }
    }

    /**
     * 创建失败结果
     */
    private StandardizedRecord createFailedResult(Map<String, Object> record, String errorMessage) {
        StandardizedRecord standardizedRecord = new StandardizedRecord();
        standardizedRecord.setSourceDetailId(UUID.randomUUID().toString());
        standardizedRecord.setWarehouseCode(getStringValue(record, "warehouse_code"));
        standardizedRecord.setOverseasSku(getStringValue(record, "overseas_sku"));
        
        standardizedRecord.setSuccess(false);
        standardizedRecord.setFailureReason("数据映射失败: " + errorMessage);
        standardizedRecord.setIssueFlag(1);
        standardizedRecord.setIssueType("DATA_MAPPING_ERROR");
        
        return standardizedRecord;
    }

    /**
     * 获取字符串值（支持多个候选字段）
     */
    private String getStringValue(Map<String, Object> record, String... fieldNames) {
        for (String fieldName : fieldNames) {
            Object value = record.get(fieldName);
            if (value != null && StringUtils.isNotBlank(value.toString())) {
                return value.toString().trim();
            }
        }
        return null;
    }

    /**
     * 获取日期字符串值（支持多个候选字段）
     */
    private String getDateValue(Map<String, Object> record, String... fieldNames) {
        for (String fieldName : fieldNames) {
            Object value = record.get(fieldName);
            if (value != null) {
                try {
                    if (value instanceof Date) {
                        return DateUtil.format((Date) value, "yyyy-MM-dd");
                    } else {
                        String strValue = value.toString().trim();
                        if (StringUtils.isNotBlank(strValue)) {
                            return strValue;
                        }
                    }
                } catch (Exception e) {
                    log.warn("字段{}值转换失败: {}", fieldName, value);
                }
            }
        }
        return null;
    }

    /**
     * 获取BigDecimal值（支持多个候选字段）
     */
    private BigDecimal getBigDecimalValue(Map<String, Object> record, String... fieldNames) {
        for (String fieldName : fieldNames) {
            Object value = record.get(fieldName);
            if (value != null) {
                try {
                    if (value instanceof BigDecimal) {
                        return (BigDecimal) value;
                    } else if (value instanceof Number) {
                        return BigDecimal.valueOf(((Number) value).doubleValue());
                    } else {
                        String strValue = value.toString().trim();
                        if (StringUtils.isNotBlank(strValue)) {
                            return new BigDecimal(strValue);
                        }
                    }
                } catch (Exception e) {
                    log.warn("字段{}值转换失败: {}", fieldName, value);
                }
            }
        }
        return null;
    }

    /**
     * 获取Integer值（支持多个候选字段）
     */
    private Integer getIntegerValue(Map<String, Object> record, String... fieldNames) {
        for (String fieldName : fieldNames) {
            Object value = record.get(fieldName);
            if (value != null) {
                try {
                    if (value instanceof Integer) {
                        return (Integer) value;
                    } else if (value instanceof Number) {
                        return ((Number) value).intValue();
                    } else {
                        String strValue = value.toString().trim();
                        if (StringUtils.isNotBlank(strValue)) {
                            return Integer.valueOf(strValue);
                        }
                    }
                } catch (Exception e) {
                    log.warn("字段{}值转换失败: {}", fieldName, value);
                }
            }
        }
        return null;
    }

    /**
     * 获取Integer值（支持多个候选字段）
     */
    private Long getLongValue(Map<String, Object> record, String... fieldNames) {
        for (String fieldName : fieldNames) {
            Object value = record.get(fieldName);
            if (value != null) {
                try {
                    if (value instanceof Long) {
                        return (Long) value;
                    } else if (value instanceof Number) {
                        return ((Number) value).longValue();
                    } else {
                        String strValue = value.toString().trim();
                        if (StringUtils.isNotBlank(strValue)) {
                            return Long.valueOf(strValue);
                        }
                    }
                } catch (Exception e) {
                    log.warn("字段{}值转换失败: {}", fieldName, value);
                }
            }
        }
        return null;
    }
}
