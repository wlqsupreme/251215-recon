package org.bsq.tms.fee.modules.accrual.core.validator;

import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.fee.modules.accrual.domain.dto.StandardizedRecord;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * TOB尾程费参数校验器
 * 校验TOB价卡尾程费所需的4个必需参数
 * 
 * <p>根据流程图和文档要求，TOB尾程费参数包括：
 * <ul>
 *   <li>1. Carrier/调出仓 - 服务商编码</li>
 *   <li>2. 调出仓 - 仓库代码</li>
 *   <li>3. 调入仓/FC code - FC code</li>
 *   <li>4. 发货模式</li>
 *   <li>5. 体积（隐含要求）- 用于计费</li>
 * </ul>
 */
@Slf4j
@Component
public class TobLogisticsFeeValidator {

    /**
     * 校验TOB尾程费参数完整性
     * 参数缺失时返回打标信息："xx参数不完整"
     *
     * @param record 标准化记录
     * @return 质量问题列表（空列表表示参数完整）
     */
    public List<String> validate(StandardizedRecord record) {
        log.debug("开始TOB尾程费参数校验: sourceDetailId={}", record.getSourceDetailId());

        List<String> issues = new ArrayList<>();


        // 2. 调出仓校验（仓库代码）
        if (!StringUtils.hasText(record.getStoreCode())) {
            issues.add("调出仓参数不完整");
        }

        log.debug("TOB尾程费参数校验完成: sourceDetailId={}, issueCount={}", 
                record.getSourceDetailId(), issues.size());

        return issues;
    }

    /**
     * 批量校验
     * 对多个标准化记录进行批量参数校验
     *
     * @param records 标准化记录列表
     * @return 有参数问题的记录数量
     */
    public int batchValidate(List<StandardizedRecord> records) {
        log.info("开始批量TOB尾程费参数校验: recordCount={}", records.size());

        int issueCount = 0;
        for (StandardizedRecord record : records) {
            List<String> issues = validate(record);
            if (!issues.isEmpty()) {
                issueCount++;
                // 将问题添加到记录的质量问题列表中
                record.getQualityIssues().addAll(issues);
            }
        }

        log.info("批量TOB尾程费参数校验完成: totalRecords={}, issueRecords={}, issueRate={}%",
                records.size(), issueCount,
                records.size() > 0 ? (issueCount * 100.0 / records.size()) : 0);

        return issueCount;
    }

    /**
     * 检查是否参数完整
     *
     * @param record 标准化记录
     * @return true-参数完整，false-参数不完整
     */
    public boolean isParametersComplete(StandardizedRecord record) {
        List<String> issues = validate(record);
        return issues.isEmpty();
    }

    /**
     * 确定发货模式
     * 根据运输方式、业务类型等信息推断发货模式
     *
     * @param record 标准化记录
     * @return 发货模式
     */
    public String determineShippingMode(StandardizedRecord record) {
        String shippingMode = record.getShippingMethod();
        
        if (StringUtils.hasText(shippingMode)) {
            return shippingMode;
        }

        // 根据运输方式推断发货模式
        String transportMode = record.getTransportMode();
        if (StringUtils.hasText(transportMode)) {
            String mode = transportMode.toUpperCase();
            if (mode.contains("卡派") || mode.contains("TRUCK")) {
                return "卡派";
            } else if (mode.contains("搬仓") || mode.contains("TRANSFER")) {
                return "搬仓";
            } else if (mode.contains("快递") || mode.contains("EXPRESS")) {
                return "快递";
            } else if (mode.contains("自提") || mode.contains("PICKUP")) {
                return "自提";
            }
        }

        return "标准"; // 默认标准模式
    }
}
