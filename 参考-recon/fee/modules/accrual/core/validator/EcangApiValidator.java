package org.bsq.tms.fee.modules.accrual.core.validator;

import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.fee.modules.accrual.domain.dto.StandardizedRecord;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * 易仓接口参数校验器
 * 根据易仓接口返回的错误进行字段打标
 * 
 * <p>核心功能：
 * <ul>
 *   <li>解析易仓接口返回的错误信息</li>
 *   <li>根据缺失字段进行打标操作</li>
 *   <li>基础参数预校验</li>
 * </ul>
 * 
 * <p>易仓接口常见参数：
 * <ul>
 *   <li>仓库代码 - warehouse_code</li>
 *   <li>目的地国家 - country_code</li>
 *   <li>重量 - weight</li>
 *   <li>体积 - volume</li>
 *   <li>尺寸 - length/width/height</li>
 *   <li>运输方式 - transport_mode</li>
 *   <li>承运商 - carrier_code</li>
 *   <li>订单号 - order_no</li>
 *   <li>SKU - overseas_sku</li>
 *   <li>币种 - currency</li>
 * </ul>
 */
@Slf4j
@Component
public class EcangApiValidator {

    /**
     * 根据易仓接口返回的错误信息进行打标
     * 解析错误信息，识别缺失的字段
     *
     * @param errorMessage 易仓接口返回的错误信息
     * @return 质量问题列表
     */
    public List<String> parseErrorAndTag(String errorMessage) {
        log.debug("解析易仓接口错误信息: {}", errorMessage);

        List<String> issues = new ArrayList<>();

        if (!StringUtils.hasText(errorMessage)) {
            return issues;
        }

        String error = errorMessage.toLowerCase();

        // 根据易仓接口常见的错误信息进行打标
        if (error.contains("仓库代码") || error.contains("warehouse_code") || error.contains("warehouse")) {
            issues.add("仓库代码参数不完整");
        }
        if (error.contains("国家") || error.contains("country_code") || error.contains("country")) {
            issues.add("目的地国家参数不完整");
        }
        if (error.contains("重量") || error.contains("weight")) {
            issues.add("重量参数不完整");
        }
        if (error.contains("体积") || error.contains("volume") || error.contains("cbm")) {
            issues.add("体积参数不完整");
        }
        if (error.contains("尺寸") || error.contains("dimension") || 
            error.contains("length") || error.contains("width") || error.contains("height") ||
            error.contains("长") || error.contains("宽") || error.contains("高")) {
            issues.add("货物尺寸参数不完整");
        }
        if (error.contains("运输方式") || error.contains("transport_mode") || 
            error.contains("shipping_method") || error.contains("transport")) {
            issues.add("运输方式参数不完整");
        }
        if (error.contains("承运商") || error.contains("carrier_code") || error.contains("carrier")) {
            issues.add("承运商参数不完整");
        }
        if (error.contains("订单号") || error.contains("order_no") || error.contains("order")) {
            issues.add("订单号参数不完整");
        }
        if (error.contains("sku") || error.contains("item_code")) {
            issues.add("SKU参数不完整");
        }
        if (error.contains("币种") || error.contains("currency")) {
            issues.add("币种参数不完整");
        }
        if (error.contains("跟踪号") || error.contains("tracking_no") || error.contains("tracking")) {
            issues.add("跟踪号参数不完整");
        }
        if (error.contains("数量") || error.contains("quantity") || error.contains("qty")) {
            issues.add("数量参数不完整");
        }

        // 如果没有匹配到具体字段，使用通用错误
        if (issues.isEmpty()) {
            issues.add("易仓接口参数不完整");
        }

        log.debug("易仓接口错误解析完成: issueCount={}", issues.size());
        return issues;
    }

    /**
     * 易仓尾程接口参数预校验
     * 在调用易仓接口前进行基础参数校验
     *
     * @param record 标准化记录
     * @return 质量问题列表（空列表表示参数完整）
     */
    public List<String> validateEcangLogistics(StandardizedRecord record) {
        log.debug("开始易仓尾程接口参数预校验: sourceDetailId={}", record.getSourceDetailId());

        List<String> issues = new ArrayList<>();

        // 1. 仓库代码校验
        if (!StringUtils.hasText(record.getWarehouseCode())) {
            issues.add("仓库代码参数不完整");
        }

        // 2. 目的地国家校验
        if (!StringUtils.hasText(record.getCountry())) {
            issues.add("目的地国家参数不完整");
        }

        // 3. 重量校验
        BigDecimal weight = record.getWeightKg();
        if (weight == null || weight.compareTo(BigDecimal.ZERO) <= 0) {
            issues.add("重量参数不完整");
        }

        // 4. 体积校验
        BigDecimal volume = record.getVolumeCbm();
        if (volume == null || volume.compareTo(BigDecimal.ZERO) <= 0) {
            issues.add("体积参数不完整");
        }

        // 5. 尺寸校验（长宽高）
        BigDecimal length = record.getLengthCm();
        BigDecimal width = record.getWidthCm();
        BigDecimal height = record.getHeightCm();
        if (length == null || length.compareTo(BigDecimal.ZERO) <= 0 ||
            width == null || width.compareTo(BigDecimal.ZERO) <= 0 ||
            height == null || height.compareTo(BigDecimal.ZERO) <= 0) {
            issues.add("货物尺寸参数不完整");
        }

        // 6. 运输方式校验
        if (!StringUtils.hasText(record.getTransportMode())) {
            issues.add("运输方式参数不完整");
        }

        // 7. 币种校验
        if (!StringUtils.hasText(record.getCurrency())) {
            issues.add("币种参数不完整");
        }

        log.debug("易仓尾程接口参数预校验完成: sourceDetailId={}, issueCount={}", 
                record.getSourceDetailId(), issues.size());

        return issues;
    }

    /**
     * 易仓履约费参数预校验
     * 在匹配 order_price_analysis 数据前进行基础参数校验
     *
     * @param record 标准化记录
     * @return 质量问题列表（空列表表示参数完整）
     */
    public List<String> validateEcangFulfillment(StandardizedRecord record) {
        log.debug("开始易仓履约费参数预校验: sourceDetailId={}", record.getSourceDetailId());

        List<String> issues = new ArrayList<>();

        // 匹配 order_price_analysis 所需的关键字段
        boolean hasPlatformOrderNo = StringUtils.hasText(record.getPlatformOrderNo());
        boolean hasOverseasOrderNo = StringUtils.hasText(record.getOverseasWarehouseNo());
        boolean hasSystemOutboundNo = StringUtils.hasText(record.getSystemOutboundNo());

        // 至少需要一个订单号用于匹配
        if (!hasPlatformOrderNo && !hasOverseasOrderNo && !hasSystemOutboundNo) {
            issues.add("平台订单号参数不完整");
            issues.add("海外仓订单号参数不完整");
            issues.add("系统出库单号参数不完整");
        }

        log.debug("易仓履约费参数预校验完成: sourceDetailId={}, issueCount={}", 
                record.getSourceDetailId(), issues.size());

        return issues;
    }

    /**
     * 批量校验易仓尾程接口参数
     *
     * @param records 标准化记录列表
     * @return 有参数问题的记录数量
     */
    public int batchValidateEcangLogistics(List<StandardizedRecord> records) {
        log.info("开始批量易仓尾程接口参数校验: recordCount={}", records.size());

        int issueCount = 0;
        for (StandardizedRecord record : records) {
            List<String> issues = validateEcangLogistics(record);
            if (!issues.isEmpty()) {
                issueCount++;
                record.getQualityIssues().addAll(issues);
            }
        }

        log.info("批量易仓尾程接口参数校验完成: totalRecords={}, issueRecords={}, issueRate={}%",
                records.size(), issueCount,
                records.size() > 0 ? (issueCount * 100.0 / records.size()) : 0);

        return issueCount;
    }

    /**
     * 批量校验易仓履约费参数
     *
     * @param records 标准化记录列表
     * @return 有参数问题的记录数量
     */
    public int batchValidateEcangFulfillment(List<StandardizedRecord> records) {
        log.info("开始批量易仓履约费参数校验: recordCount={}", records.size());

        int issueCount = 0;
        for (StandardizedRecord record : records) {
            List<String> issues = validateEcangFulfillment(record);
            if (!issues.isEmpty()) {
                issueCount++;
                record.getQualityIssues().addAll(issues);
            }
        }

        log.info("批量易仓履约费参数校验完成: totalRecords={}, issueRecords={}, issueRate={}%",
                records.size(), issueCount,
                records.size() > 0 ? (issueCount * 100.0 / records.size()) : 0);

        return issueCount;
    }

    /**
     * 检查易仓尾程接口参数是否完整
     *
     * @param record 标准化记录
     * @return true-参数完整，false-参数不完整
     */
    public boolean isEcangLogisticsParametersComplete(StandardizedRecord record) {
        List<String> issues = validateEcangLogistics(record);
        return issues.isEmpty();
    }

    /**
     * 检查易仓履约费参数是否完整
     *
     * @param record 标准化记录
     * @return true-参数完整，false-参数不完整
     */
    public boolean isEcangFulfillmentParametersComplete(StandardizedRecord record) {
        List<String> issues = validateEcangFulfillment(record);
        return issues.isEmpty();
    }
}
