package org.bsq.tms.fee.integration.third.adapter;

import jakarta.annotation.Resource;
import org.bsq.tms.fee.common.enums.BillType;
import org.bsq.tms.fee.common.enums.WarehouseType;
import org.bsq.tms.fee.integration.third.entity.BillDetailHj;
import org.bsq.tms.fee.integration.third.entity.StorageBillDetailHj;
import org.bsq.tms.fee.integration.third.repository.BillDetailMapper;
import org.bsq.tms.fee.integration.third.repository.StorageBillDetailMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * @description:
 * @author: stan
 * @create: 2025-11-25 11:27
 */
@Component
public class HengjianAdapter implements IDataAdapter {

    private static final Logger logger = LoggerFactory.getLogger(HengjianAdapter.class);
    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    @Resource
    private BillDetailMapper billDetailMapper;

    @Resource
    private StorageBillDetailMapper storageBillDetailMapper;

    @Override
    public WarehouseType getWarehouseType() {
        return WarehouseType.HENGJIAN;
    }

    @Override
    public void saveBillDetail(List<Map<String, Object>> pageData, BillType billType) {
        List<Object> adaptedData = new ArrayList<Object>();
        if (billType == BillType.OPERATION_FEE) {
            adaptedData = adaptOperationFeeData(pageData);
            this.saveOperationFeeData(adaptedData);
        } else if (billType == BillType.STORAGE_FEE) {
            adaptedData = adaptStorageFeeData(pageData);
            this.saveStorageFeeData(adaptedData);
        }
    }

    private List<Object> adaptOperationFeeData(List<Map<String, Object>> rawData) {
        List<Object> adaptedData = new ArrayList<>();

        try {
            for (Map<String, Object> item : rawData) {
                BillDetailHj billDetail = new BillDetailHj();

                // 设置基本信息
                billDetail.setOrgName(getStringValue(item, "orgName"));
                billDetail.setOrgWarehouseCode(getStringValue(item, "orgWarehouseCode"));
                billDetail.setBillNo(getStringValue(item, "billNo"));
                billDetail.setTransactionNo(getStringValue(item, "transactionNo"));
                billDetail.setSettlementName(getStringValue(item, "settlementName"));

                // 设置类别信息
                billDetail.setFirstCategoryName(getStringValue(item, "firstCategoryName"));
                billDetail.setSecondCategoryName(getStringValue(item, "secondCategoryName"));
                billDetail.setThirdCategoryName(getStringValue(item, "thirdCategoryName"));
                billDetail.setFourthCategoryName(getStringValue(item, "fourthCategoryName"));
                billDetail.setChargingCategoryName(getStringValue(item, "chargingCategoryName"));
                billDetail.setCategoryUnit(getStringValue(item, "categoryUnit"));
                billDetail.setCategoryValueLabel(getStringValue(item, "categoryValueLabel"));
                billDetail.setCategoryLabelCondition(getStringValue(item, "categoryLabelCondition"));
                billDetail.setCategoryOrderType(getStringValue(item, "categoryOrderType"));
                billDetail.setCategoryStandardValue(getStringValue(item, "categoryStandardValue"));

                // 设置线路信息
                billDetail.setLineCode(getStringValue(item, "lineCode"));
                billDetail.setLineName(getStringValue(item, "lineName"));

                // 设置订单信息
                billDetail.setSourceNo(getStringValue(item, "sourceNo"));
                billDetail.setRelOrderNo(getStringValue(item, "relOrderNo"));
                billDetail.setPlatformOrderNo(getStringValue(item, "platformOrderNo"));
                billDetail.setTrackingNo(getStringValue(item, "trackingNo"));

                // 设置数量和尺寸信息
                billDetail.setCartonQty(getStringValue(item, "cartonQty"));
                billDetail.setContainerNo(getStringValue(item, "containerNo"));
                billDetail.setRelSku(getStringValue(item, "relSku"));
                billDetail.setHeight(getStringValue(item, "height"));
                billDetail.setLength(getStringValue(item, "length"));
                billDetail.setWidth(getStringValue(item, "width"));
                billDetail.setQty(getStringValue(item, "qty"));
                billDetail.setCategoryQty(getStringValue(item, "categoryQty"));
                billDetail.setWeight(getStringValue(item, "weight"));
                billDetail.setCount(getStringValue(item, "count"));

                // 设置费用信息
                billDetail.setOtherRate(getStringValue(item, "otherRate"));
                billDetail.setCost(getStringValue(item, "cost"));
                billDetail.setCurrency(getStringValue(item, "currency"));

                // 设置备注信息
                billDetail.setSettleRemark(getStringValue(item, "settleRemark"));
                billDetail.setRemark(getStringValue(item, "remark"));
                billDetail.setMeta(getStringValue(item, "meta"));
                billDetail.setErrorMessage(getStringValue(item, "errorMessage"));

                // 设置时间信息
                billDetail.setChargeAt(parseDateTimeField(item, "chargeAt"));
                billDetail.setSettlementAt(parseDateTimeField(item, "settlementAt"));
                billDetail.setBookAt(parseDateTimeField(item, "bookAt"));

                adaptedData.add(billDetail);
            }

            logger.info("恒健作业费数据适配完成，共处理 {} 条记录", adaptedData.size());

        } catch (Exception e) {
            logger.error("恒健作业费数据适配失败", e);
            throw new RuntimeException("恒健作业费数据适配失败", e);
        }

        return adaptedData;
    }

    private List<Object> adaptStorageFeeData(List<Map<String, Object>> rawData) {
        List<Object> adaptedData = new ArrayList<>();

        try {
            for (Map<String, Object> item : rawData) {
                StorageBillDetailHj billDetail = new StorageBillDetailHj();

                // 设置基本信息
                billDetail.setOrgName(getStringValue(item, "orgName"));
                billDetail.setOrgWarehouseCode(getStringValue(item, "orgWarehouseCode"));
                billDetail.setBillNo(getStringValue(item, "billNo"));
                billDetail.setTransactionNo(getStringValue(item, "transactionNo"));
                billDetail.setSettlementName(getStringValue(item, "settlementName"));

                // 设置线路信息
                billDetail.setLineCode(getStringValue(item, "lineCode"));
                billDetail.setLineName(getStringValue(item, "lineName"));

                // 设置SKU信息
                billDetail.setSku(getStringValue(item, "sku"));

                // 设置尺寸重量信息
                billDetail.setHeight(getDoubleValue(item, "height"));
                billDetail.setLength(getDoubleValue(item, "length"));
                billDetail.setWidth(getDoubleValue(item, "width"));
                billDetail.setWeight(getDoubleValue(item, "weight"));

                // 设置库存信息
                billDetail.setInventoryType(getStringValue(item, "sourceNo"));
                billDetail.setBatchNo(getStringValue(item, "sourceNo"));
                billDetail.setSourceNo(getStringValue(item, "sourceNo"));

                // 设置存储信息
                billDetail.setStorageDays(getDoubleValue(item, "storageDays"));
                billDetail.setInventoryQty(getIntegerValue(item, "inventoryQty"));

                // 设置计费信息
                billDetail.setCount(getDoubleValue(item, "count"));
                billDetail.setUnit(getStringValue(item, "unit"));
                billDetail.setCost(getDoubleValue(item, "cost"));
                billDetail.setCurrency(getStringValue(item, "currency"));

                // 设置备注信息
                billDetail.setSettleRemark(getStringValue(item, "settleRemark"));
                billDetail.setRemark(getStringValue(item, "remark"));
                billDetail.setErrorMessage(getStringValue(item, "errorMessage"));

                // 设置时间信息
                billDetail.setStockinAt(parseDateTimeField(item, "stockinAt"));
                billDetail.setSnapshotAt(parseDateField(item, "snapshotAt"));
                billDetail.setChargeAt(parseDateTimeField(item, "chargeAt"));
                billDetail.setSettlementAt(parseDateTimeField(item, "settlementAt"));
                billDetail.setBookAt(parseDateTimeField(item, "bookAt"));

                adaptedData.add(billDetail);
            }

            logger.info("恒健仓储费数据适配完成，共处理 {} 条记录", adaptedData.size());

        } catch (Exception e) {
            logger.error("恒健仓储费数据适配失败", e);
            throw new RuntimeException("恒健仓储费数据适配失败", e);
        }

        return adaptedData;
    }


    private int saveOperationFeeData(List<Object> adaptedData) {
        List<BillDetailHj> billDetails = new ArrayList<>();
        for (Object obj : adaptedData) {
            if (obj instanceof BillDetailHj) {
                billDetails.add((BillDetailHj) obj);
            }
        }

        if (!billDetails.isEmpty()) {
            try {
                int savedCount = billDetailMapper.batchInsert(billDetails);
                logger.info("恒健作业费账单明细保存成功，共保存 {} 条记录", savedCount);
                return savedCount;
            } catch (Exception e) {
                logger.error("恒健作业费账单明细保存失败", e);
                throw new RuntimeException("恒健作业费账单明细保存失败", e);
            }
        }
        return 0;
    }

    private int saveStorageFeeData(List<Object> adaptedData) {
        List<StorageBillDetailHj> billDetails = new ArrayList<>();
        LocalDateTime now = LocalDateTime.now();
        for (Object obj : adaptedData) {
            if (obj instanceof StorageBillDetailHj) {
                StorageBillDetailHj billDetail = (StorageBillDetailHj) obj;
                // 确保更新时间设置为当前时间（用于插入和更新）
                if (billDetail.getCreatedAt() == null) {
                    billDetail.setCreatedAt(now);
                }
                billDetail.setUpdatedAt(now);
                billDetails.add(billDetail);
            }
        }
        if (!billDetails.isEmpty()) {
            try {
                int savedCount = storageBillDetailMapper.batchInsert(billDetails);
                logger.info("恒健仓储费账单明细保存成功，共保存 {} 条记录", savedCount);
                return savedCount;
            } catch (Exception e) {
                logger.error("恒健仓储费账单明细保存失败", e);
                throw new RuntimeException("恒健仓储费账单明细保存失败", e);
            }
        }
        return 0;
    }

    /**
     * 安全获取字符串值
     */
    private String getStringValue(Map<String, Object> data, String key) {
        Object value = data.get(key);
        return value != null ? value.toString() : null;
    }

    /**
     * 安全获取整数值
     */
    private Integer getIntegerValue(Map<String, Object> data, String key) {
        Object value = data.get(key);
        if (value != null) {
            if (value instanceof Integer) {
                return (Integer) value;
            } else if (value instanceof Number) {
                return ((Number) value).intValue();
            } else {
                try {
                    return Integer.parseInt(value.toString());
                } catch (NumberFormatException e) {
                    logger.warn("无法解析整数值: {} = {}", key, value);
                    return null;
                }
            }
        }
        return null;
    }

    /**
     * 安全获取双精度值
     */
    private Double getDoubleValue(Map<String, Object> data, String key) {
        Object value = data.get(key);
        if (value != null) {
            if (value instanceof Double) {
                return (Double) value;
            } else if (value instanceof Number) {
                return ((Number) value).doubleValue();
            } else {
                try {
                    return Double.parseDouble(value.toString());
                } catch (NumberFormatException e) {
                    logger.warn("无法解析双精度值: {} = {}", key, value);
                    return null;
                }
            }
        }
        return null;
    }

    /**
     * 解析时间字段（支持Map对象和字符串两种格式）
     */
    private LocalDateTime parseDateTimeField(Map<String, Object> item, String fieldName) {
        Object timeValue = item.get(fieldName);
        if (timeValue == null) {
            return null;
        }

        if (timeValue instanceof Map) {
            // 处理复杂对象格式
            try {
                @SuppressWarnings("unchecked")
                Map<String, Object> timeMap = (Map<String, Object>) timeValue;
                return convertTimeMapToLocalDateTime(timeMap);
            } catch (Exception e) {
                logger.warn("转换时间Map失败: {} = {}", fieldName, timeValue, e);
                return null;
            }
        } else if (timeValue instanceof String) {
            // 处理字符串格式
            return parseDateTime((String) timeValue);
        } else {
            logger.warn("时间字段 {} 的格式不支持: {} (类型: {})", fieldName, timeValue, timeValue.getClass().getSimpleName());
            return null;
        }
    }

    /**
     * 将时间Map转换为LocalDateTime
     */
    private LocalDateTime convertTimeMapToLocalDateTime(Map<String, Object> timeMap) {
        try {
            // 恒健API使用monthValue和dayOfMonth字段
            if (timeMap.containsKey("year") && timeMap.containsKey("monthValue") && timeMap.containsKey("dayOfMonth")) {
                int year = ((Number) timeMap.get("year")).intValue();
                int month = ((Number) timeMap.get("monthValue")).intValue();
                int day = ((Number) timeMap.get("dayOfMonth")).intValue();

                if (timeMap.containsKey("hour") && timeMap.containsKey("minute") && timeMap.containsKey("second")) {
                    int hour = ((Number) timeMap.get("hour")).intValue();
                    int minute = ((Number) timeMap.get("minute")).intValue();
                    int second = ((Number) timeMap.get("second")).intValue();
                    return LocalDateTime.of(year, month, day, hour, minute, second);
                } else {
                    // 如果没有时间信息，使用00:00:00
                    return LocalDateTime.of(year, month, day, 0, 0, 0);
                }
            }
        } catch (Exception e) {
            logger.warn("转换时间Map失败: {}", e.getMessage());
        }
        return null;
    }

    /**
     * 解析日期时间字符串
     * 支持两种格式：
     * 1. "yyyy-MM-dd HH:mm:ss" - 完整日期时间格式
     * 2. "yyyy-MM-dd" - 仅日期格式（自动补充时间为00:00:00）
     */
    private LocalDateTime parseDateTime(String dateTimeStr) {
        if (dateTimeStr == null || dateTimeStr.trim().isEmpty()) {
            return null;
        }

        try {
            // 首先尝试完整日期时间格式
            return LocalDateTime.parse(dateTimeStr, DATE_TIME_FORMATTER);
        } catch (Exception e1) {
            try {
                // 如果失败，尝试仅日期格式，并补充时间为00:00:00
                LocalDate date = LocalDate.parse(dateTimeStr, DATE_FORMATTER);
                return date.atStartOfDay();
            } catch (Exception e2) {
                logger.warn("无法解析日期时间字符串: {} (尝试了完整格式和仅日期格式)", dateTimeStr);
                return null;
            }
        }
    }

    /**
     * 解析日期字段（支持Map对象和字符串两种格式）
     */
    private LocalDate parseDateField(Map<String, Object> item, String fieldName) {
        Object timeValue = item.get(fieldName);
        if (timeValue == null) {
            return null;
        }

        if (timeValue instanceof Map) {
            // 处理复杂对象格式
            try {
                @SuppressWarnings("unchecked")
                Map<String, Object> timeMap = (Map<String, Object>) timeValue;
                return convertTimeMapToLocalDate(timeMap);
            } catch (Exception e) {
                logger.warn("转换时间Map失败: {} = {}", fieldName, timeValue, e);
                return null;
            }
        } else if (timeValue instanceof String) {
            // 处理字符串格式
            return parseDate((String) timeValue);
        } else {
            logger.warn("日期字段 {} 的格式不支持: {} (类型: {})", fieldName, timeValue, timeValue.getClass().getSimpleName());
            return null;
        }
    }

    /**
     * 将时间Map转换为LocalDate
     */
    private LocalDate convertTimeMapToLocalDate(Map<String, Object> timeMap) {
        try {
            // 恒健API使用monthValue和dayOfMonth字段
            if (timeMap.containsKey("year") && timeMap.containsKey("monthValue") && timeMap.containsKey("dayOfMonth")) {
                int year = ((Number) timeMap.get("year")).intValue();
                int month = ((Number) timeMap.get("monthValue")).intValue();
                int day = ((Number) timeMap.get("dayOfMonth")).intValue();
                return LocalDate.of(year, month, day);
            }
        } catch (Exception e) {
            logger.warn("转换时间Map失败: {}", e.getMessage());
        }
        return null;
    }

    /**
     * 解析日期字符串（仅日期格式：yyyy-MM-dd）
     */
    private LocalDate parseDate(String dateStr) {
        if (dateStr == null || dateStr.trim().isEmpty()) {
            return null;
        }

        try {
            return LocalDate.parse(dateStr, DATE_FORMATTER);
        } catch (Exception e) {
            logger.warn("无法解析日期字符串: {}", dateStr);
            return null;
        }
    }
}