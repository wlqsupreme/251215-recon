package org.bsq.tms.fee.modules.reconciliation.processor;

import cn.hutool.core.util.StrUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.bsq.tms.fee.common.enums.ReconBillNoAccrualField;
import org.bsq.tms.fee.common.enums.ReconBillNoType;
import org.bsq.tms.fee.common.enums.StorageBillImportEnums;
import org.bsq.tms.fee.modules.accrual.domain.entity.FeeAccrualDetail;
import org.bsq.tms.fee.modules.accrual.domain.entity.FeeAccrualSnapshot;
import org.bsq.tms.fee.modules.accrual.mapper.FeeAccrualSnapshotMapper;
import org.bsq.tms.fee.modules.reconciliation.domain.dto.ReconBillNoRuleDTO;
import org.bsq.tms.fee.modules.reconciliation.service.ReconConfigAppService;
import org.bsq.tms.fee.modules.storage.domain.entity.StorageBillWide;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 对账单号解析器
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class BillNoResolver {


    /**
     * 解析账单的对账单号（使用外部传入的rules）
     * 支持多个结果，返回所有匹配到的规则结果列表
     */
    public List<BillNoResult> resolve(StorageBillWide bill, List<ReconBillNoRuleDTO> rules) {
        if (bill == null) {
            return Collections.emptyList();
        }

        if (rules == null || rules.isEmpty()) {
            return Collections.singletonList(new BillNoResult(null, ReconBillNoType.RULE_MISSING, null));
        }

        // 按优先级排序，收集所有非空的结果
        List<ReconBillNoRuleDTO> enabledRules = rules.stream()
                .filter(r -> r.getEnabled() != null && r.getEnabled())
                .sorted((r1, r2) -> {
                    Integer p1 = r1.getPriority() != null ? r1.getPriority() : Integer.MAX_VALUE;
                    Integer p2 = r2.getPriority() != null ? r2.getPriority() : Integer.MAX_VALUE;
                    return p1.compareTo(p2);
                })
                .collect(Collectors.toList());

        List<BillNoResult> results = new ArrayList<>();
        
        // 按顺序收集所有非空结果
        for (ReconBillNoRuleDTO rule : enabledRules) {
            String field = rule.getField();
            String value = getBillFieldValue(bill, field);
            if (StrUtil.isNotBlank(value)) {
                // recon_bill_no_type一律记录该规则的field（即便后续在计提中匹配到mapping_fields）
                // 同时返回mapping_fields，用于在计提中按顺序匹配
                ReconBillNoType billNoType = ReconBillNoType.fromCode(field);
                if (billNoType == null) {
                    // 如果无法识别字段类型，记录警告并使用原始字符串
                    log.warn("无法识别的账单字段类型 | field={}", field);
                    billNoType = ReconBillNoType.BILL_NO_MATCH_MISSING;
                }
                results.add(new BillNoResult(value, billNoType, rule.getMappingFields()));
            }
        }

        if (results.isEmpty()) {
            return Collections.singletonList(new BillNoResult(null, ReconBillNoType.BILL_NO_MATCH_MISSING, null));
        }

        return results;
    }
    

    /**
     * 匹配计提的对账单号
     */
    public BillNoResult matchAccrualBillNo(String billValue, List<String> mappingFields,
                                            FeeAccrualDetail accrual, FeeAccrualSnapshot snapshot) {
        if (StrUtil.isBlank(billValue) || mappingFields == null || mappingFields.isEmpty()) {
            return null;
        }

        // 按顺序匹配mapping_fields
        for (String mappingField : mappingFields) {
            String accrualValue = null;
            ReconBillNoAccrualField accrualField = ReconBillNoAccrualField.fromCode(mappingField);
            
            if (accrualField == null) {
                continue; // 不支持的字段，跳过
            }

            // 根据字段名从计提对象或快照对象中获取值
            switch (accrualField) {
                case OVERSEAS_ORDER_NO:
                    accrualValue = accrual.getOverseasOrderNo();
                    break;
                case PLATFORM_ORDER_NO:
                    accrualValue = accrual.getPlatformOrderNo();
                    break;
                case BUSINESS_CODE:
                    if (snapshot != null) {
                        accrualValue = snapshot.getBusinessCode();
                    }
                    break;
                case TRACKING_NO:
                    accrualValue = accrual.getTrackingNo();
                    break;
                case ISA:
                    accrualValue = accrual.getIsa();
                    break;
                default:
                    break;
            }

            // 如果匹配到，返回结果
            if (StrUtil.isNotBlank(accrualValue) && accrualValue.equals(billValue)) {
                // mappingField是计提侧字段，需要转换为对应的账单侧字段类型
                // 这里返回null，因为mappingField不是账单字段类型，无法直接映射
                return new BillNoResult(accrualValue, null, Collections.singletonList(mappingField));
            }
        }

        return null;
    }

    private String getBillFieldValue(StorageBillWide bill, String fieldName) {
        if (bill == null || StrUtil.isBlank(fieldName)) {
            return null;
        }

        // 根据字段名获取值
        ReconBillNoType billNoType = ReconBillNoType.fromCode(fieldName);
        if (billNoType == null) {
            return null;
        }

        switch (billNoType) {
            case OVERSEAS_WAREHOUSE_ORDER_ID:
                return bill.getOverseasWarehouseOrderId();
            case REFERENCE_ORDER_ID:
                return bill.getReferenceOrderId();
            case OUTBOUND_ORDER_ID:
                return bill.getOutboundOrderId();
            case PLATFORM_ORDER_ID:
                return bill.getPlatformOrderId();
            case ISA_PRODUCT_STATUS:
                return bill.getIsaProductStatus();
            case TRACKING_NUMBER:
                return bill.getTrackingNumber();
            default:
                return null;
        }
    }

    /**
     * 确定实际匹配的计提侧字段
     * 通过检查 accrual 和 mappingFields 来确定实际匹配的字段
     *
     * @param accrual 计提明细
     * @param accrualSnapshot 计提快照（用于获取 business_code）
     * @param billNoResult 账单对账单号解析结果
     * @param returnFirstFieldIfNotFound 如果无法确定，是否返回 mappingFields 的第一个字段（BillView使用true，AccrualView使用false）
     * @return 实际匹配的计提侧字段，如果无法确定则根据returnFirstFieldIfNotFound参数返回
     */
    public String determineAccrualField(FeeAccrualDetail accrual, FeeAccrualSnapshot accrualSnapshot,
                                        BillNoResult billNoResult, boolean returnFirstFieldIfNotFound) {
        if (billNoResult == null || CollectionUtils.isEmpty(billNoResult.getMappingFields()) || accrual == null) {
            return null;
        }

        String reconBillNo = billNoResult.getReconBillNo();
        if (StrUtil.isBlank(reconBillNo)) {
            // 如果无法确定，根据参数决定返回值
            if (returnFirstFieldIfNotFound && CollectionUtils.isNotEmpty(billNoResult.getMappingFields())) {
                return billNoResult.getMappingFields().get(0);
            }
            return null;
        }

        // 按 mappingFields 顺序检查，找到第一个匹配的字段
        for (String mappingField : billNoResult.getMappingFields()) {
            String accrualValue = null;
            ReconBillNoAccrualField accrualField = ReconBillNoAccrualField.fromCode(mappingField);
            
            if (accrualField == null) {
                continue; // 不支持的字段，跳过
            }

            switch (accrualField) {
                case OVERSEAS_ORDER_NO:
                    accrualValue = accrual.getOverseasOrderNo();
                    break;
                case PLATFORM_ORDER_NO:
                    accrualValue = accrual.getPlatformOrderNo();
                    break;
                case BUSINESS_CODE:
                    if (accrualSnapshot != null) {
                        accrualValue = accrualSnapshot.getBusinessCode();
                    }
                    break;
                case TRACKING_NO:
                    accrualValue = accrual.getTrackingNo();
                    break;
                case ISA:
                    accrualValue = accrual.getIsa();
                    break;
                default:
                    break;
            }

            // 如果匹配到，返回该字段
            if (StrUtil.isNotBlank(accrualValue) && accrualValue.equals(reconBillNo)) {
                return mappingField;
            }
        }

        // 如果无法确定，根据参数决定返回值
        if (returnFirstFieldIfNotFound && CollectionUtils.isNotEmpty(billNoResult.getMappingFields())) {
            return billNoResult.getMappingFields().get(0);
        }
        return null;
    }

    public static class BillNoResult {
        private final String reconBillNo;
        private final ReconBillNoType reconBillNoType;
        private final List<String> mappingFields;  // 计提侧映射字段列表

        public BillNoResult(String reconBillNo, ReconBillNoType reconBillNoType) {
            this(reconBillNo, reconBillNoType, null);
        }

        public BillNoResult(String reconBillNo, ReconBillNoType reconBillNoType, List<String> mappingFields) {
            this.reconBillNo = reconBillNo;
            this.reconBillNoType = reconBillNoType;
            this.mappingFields = mappingFields;
        }

        public String getReconBillNo() {
            return reconBillNo;
        }

        public ReconBillNoType getReconBillNoType() {
            return reconBillNoType;
        }
        
        /**
         * 获取对账单号类型代码（用于兼容字符串场景）
         */
        public String getReconBillNoTypeCode() {
            return reconBillNoType != null ? reconBillNoType.getCode() : null;
        }

        public List<String> getMappingFields() {
            return mappingFields;
        }
    }
}
