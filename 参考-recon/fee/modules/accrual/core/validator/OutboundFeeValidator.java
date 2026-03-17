package org.bsq.tms.fee.modules.accrual.core.validator;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.fee.modules.accrual.core.classifier.ShippingMethodClassifier;
import org.bsq.tms.fee.modules.accrual.domain.dto.StandardizedRecord;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * 出库费参数校验器
 * 校验出库费仓库价卡所需的5个必需参数
 * 
 * <p>根据流程图和文档要求，出库费参数包括：
 * <ul>
 *   <li>1. 费项分类 - 出库费</li>
 *   <li>2. 仓库编码 - 仓库编码</li>
 *   <li>3. 运输方式 - 派送方式</li>
 *   <li>4. 运输方式 - 是否自提</li>
 *   <li>5. 订单属性</li>
 * </ul>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OutboundFeeValidator {

    private final ShippingMethodClassifier shippingMethodClassifier;

    /**
     * 校验出库费参数完整性
     * 参数缺失时返回打标信息："xx参数不完整"
     *
     * @param record 标准化记录
     * @return 质量问题列表（空列表表示参数完整）
     */
    public List<String> validate(StandardizedRecord record) {
        log.debug("开始出库费参数校验: sourceDetailId={}", record.getSourceDetailId());

        List<String> issues = new ArrayList<>();

        // 1. 费项分类校验（这里固定为"出库费"，无需校验）
        // 在调用时已经明确是出库费场景

        // 2. 仓库编码校验
        if (!StringUtils.hasText(record.getWarehouseCode())) {
            issues.add("仓库编码参数不完整");
        }

        // 3. 运输方式校验（派送方式）
        if (!StringUtils.hasText(record.getTransportMode())) {
            if (!Objects.equals("OUT_SCRAP", record.getBusinessType())) {
                issues.add("运输方式参数不完整");
                // 运输方式缺失，无法判断是否自提
                issues.add("是否自提参数不完整");
            }
        } else {
            // 4. 是否自提校验（从运输方式中判断）
            ShippingMethodClassifier.ShippingMethodDetail detail = 
                    shippingMethodClassifier.classifyDetail(record.getTransportMode());
            
            if (detail.getType() == ShippingMethodClassifier.ShippingMethodType.UNKNOWN) {
                log.warn("运输方式无法识别，可能影响计费: transportMode={}", record.getTransportMode());
                // 不强制报错，但记录警告
            }
            
            // 将是否自提的判断结果记录到扩展字段中
            record.getExtFields().put("isPickup", detail.isPickup());
            record.getExtFields().put("shippingMethodType", detail.getType().name());
        }

        // 5. 订单属性校验
        if (!StringUtils.hasText(record.getOrderAttribute())) {
            record.setOrderAttribute("to_b");
        }

        log.debug("出库费参数校验完成: sourceDetailId={}, issueCount={}", 
                record.getSourceDetailId(), issues.size());

        return issues;
    }

}
