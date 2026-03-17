package org.bsq.tms.fee.modules.accrual.core.validator;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.fee.modules.accrual.core.classifier.ContainerTypeClassifier;
import org.bsq.tms.fee.modules.accrual.core.engine.MergeField;
import org.bsq.tms.fee.modules.accrual.domain.dto.StandardizedRecord;
import org.bsq.tms.fee.modules.accrual.enums.BusinessTypeEnum;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * 入库费参数校验器
 * 校验入库费仓库价卡所需的9个必需参数
 * 
 * <p>根据流程图和文档要求，入库费参数包括：
 * <ul>
 *   <li>1. 仓库编码 - 仓库编码</li>
 *   <li>2. 入库属性 - 默认标准</li>
 *   <li>3. 柜型 - 国际运输方式（判断整柜/散货）</li>
 *   <li>4. 入库方式 - 整柜按箱，散货按托</li>
 *   <li>5. 柜型 - 柜型</li>
 *   <li>6. 柜数 - 整柜时≥1，散货时=0</li>
 *   <li>7. 托数（汇总） - 散货时≥1</li>
 *   <li>8. 箱数（汇总） - 箱数</li>
 *   <li>9. 海外仓SKU种数 - SKU种类</li>
 *   <li>10. 计费数量 - 件数</li>
 * </ul>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class InboundFeeValidator {

    private final ContainerTypeClassifier containerTypeClassifier;

    /**
     * 校验入库费参数完整性
     * 参数缺失时返回打标信息："xx参数不完整"
     *
     * @param record 标准化记录
     * @return 质量问题列表（空列表表示参数完整）
     */
    public List<String> validate(StandardizedRecord record, MergeField mergeField) {
        log.debug("开始入库费参数校验: sourceDetailId={}", record.getSourceDetailId());

        List<String> issues = new ArrayList<>();

        // 1. 仓库编码校验
        if (!StringUtils.hasText(record.getWarehouseCode())) {
            issues.add("仓库编码参数不完整");
        }

        // 2. 入库属性校验（默认标准，通常不会缺失）
        // 这里不需要校验，因为默认值为"标准"

        // 4. 判断整柜还是散货
        boolean isFullContainer = containerTypeClassifier.isFullContainer(record.getContainerType());
        boolean isLCL = containerTypeClassifier.isLCL(record.getContainerType());

        if (!isFullContainer && !isLCL) {
            log.debug("柜型无法判断整柜/散货，默认当作整柜处理: transportMode={}", record.getTransportMode());
            isFullContainer = true; // 默认当作整柜
        }

        // 5. 入库方式校验（根据整柜/散货自动确定，无需校验）
        ContainerTypeClassifier.InboundMethod inboundMethod = containerTypeClassifier.getInboundMethod(record.getTransportMode());
        log.debug("入库方式: {}", inboundMethod);

        // 7. 退货事，不进行托数校验
//        if (!Objects.equals(BusinessTypeEnum.IN_RETURN.getCode(), record.getBusinessType())) {
//            if (!isFullContainer) {
//                // 散货时，托数≥1
//                Integer totalPalletCount = mergeField.getTotalPalletCount();
//                if (totalPalletCount == null || totalPalletCount < 1) {
//                    issues.add("托数（汇总）参数不完整");
//                }
//            }
//        }


        // 8. 箱数校验
        Integer boxCount = mergeField.getTotalBoxCount();
        if (isFullContainer) {
            if (boxCount == null || boxCount < 0) {
                issues.add("箱数（汇总）参数不完整");
            }
        }


        // 9. 海外仓SKU种数校验
        Integer skuCount = mergeField.getTotalSkuCount();
        if (skuCount == null || skuCount < 1) {
            issues.add("海外仓SKU种数参数不完整");
        }

        // 10. 计费数量校验（件数）
        Integer quantity = mergeField.getTotalQuantity();
        if (quantity == null || quantity < 1) {
            issues.add("计费数量参数不完整");
        }

        log.debug("入库费参数校验完成: sourceDetailId={}, issueCount={}", 
                record.getSourceDetailId(), issues.size());

        return issues;
    }

}
