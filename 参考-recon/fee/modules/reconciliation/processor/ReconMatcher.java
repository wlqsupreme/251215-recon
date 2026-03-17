package org.bsq.tms.fee.modules.reconciliation.processor;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.bsq.tms.fee.common.enums.ReconBillNoAccrualField;
import org.bsq.tms.fee.modules.accrual.domain.entity.FeeAccrualDetail;
import org.bsq.tms.fee.modules.accrual.mapper.FeeAccrualDetailMapper;
import org.bsq.tms.fee.modules.storage.domain.entity.StorageBillWide;
import org.bsq.tms.fee.modules.storage.mapper.StorageBillWideMapper;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.stream.Collectors;
import java.util.Objects;

/**
 * 对账匹配器
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ReconMatcher {

    private final FeeAccrualDetailMapper feeAccrualDetailMapper;
    private final StorageBillWideMapper storageBillWideMapper;


    /**
     * 根据费用映射条件匹配计提数据（精确匹配）
     * 根据策略进行匹配：
     * 非仓租场景：服务商 + 1级费项 + 3级费项 + 对账单号
     * 仓租场景：服务商 + 1级费项 + 3级费项 + 海外仓sku
     * 
     * @param reconBillNo 对账单号（仓租匹配可能为空）
     * @param mappingFields 对账单号字段列表（仓租匹配可能为空）
     * @param overseasSku 海外仓SKU（仓租场景必需）
     * @param serviceProvider 服务商（对应d.service_provider，即base_bestqi_supplier.short_name）
     * @param feeTypeLevel1 费用类型一级（对应d.fee_type_level1）
     * @param feeTypeLevel2 费用类型二级（对应d.fee_type_level2，已废弃，不再使用）
     * @param feeDimension 费用维度（对应d.fee_dimension，3级费项）
     * @param needReconBillNo 是否需要对账单号（仓租匹配为false）
     * @param needOverseasSku 是否需要海外仓sku（仓租匹配为true）
     * @return Map包含两个key: "accruals" (List<FeeAccrualDetail>) 和 "matchedField" (String，匹配到的字段名)
     */
    public Map<String, Object> matchAccrualsByFeeMapping(String reconBillNo, List<String> mappingFields,
                                                             String overseasSku,
                                                             String serviceProvider, String feeTypeLevel1, 
                                                             String feeTypeLevel2, String feeDimension,
                                                             boolean needReconBillNo, boolean needOverseasSku) {
        Map<String, Object> result = new HashMap<>();
        result.put("accruals", Collections.emptyList());
        result.put("matchedField", null);
        
        // 场景1：仓租匹配 - 不需要对账单号，需要使用海外仓sku
        if (!needReconBillNo) {
            // 仓租匹配：服务商 + 1级费项 + 3级费项 + 海外仓sku
            List<FeeAccrualDetail> found = feeAccrualDetailMapper.selectByFeeMappingConditions(
                    null, overseasSku, null, null, serviceProvider, feeTypeLevel1, null, feeDimension);
            if (CollUtil.isNotEmpty(found)) {
                result.put("accruals", found);
                result.put("matchedField", "warehouse_rent");
            }
            return result;
        }
        
        // 场景2：非仓租匹配 - 需要对账单号
        // 非仓租匹配：服务商 + 1级费项 + 3级费项 + 对账单号
        // 按mappingFields顺序匹配，匹配到就停止
        for (String mappingField : mappingFields) {
            ReconBillNoAccrualField accrualField = ReconBillNoAccrualField.fromCode(mappingField);
            if (accrualField == null) {
                continue; // 不支持的字段，跳过
            }
            
            // 根据字段类型构建查询参数
            String businessCode = null;
            String orderNo = null;
            String orderField = null;
            
            if (accrualField == ReconBillNoAccrualField.BUSINESS_CODE) {
                businessCode = reconBillNo;
            } else {
                orderNo = reconBillNo;
                orderField = accrualField.getCode();
            }
            
            // 统一调用查询方法
            List<FeeAccrualDetail> found = feeAccrualDetailMapper.selectByFeeMappingConditions(
                    businessCode, null, orderNo, orderField,
                    serviceProvider, feeTypeLevel1, null, feeDimension);
            
            if (CollUtil.isNotEmpty(found)) {
                result.put("accruals", found);
                result.put("matchedField", mappingField);
                return result; // 匹配到就停止，不再查询后续字段
            }
        }

        return result;
    }


    /**
     * 根据完整条件查询账单ID列表（用于计提对账）
     * 匹配条件：vendor_code + overseas_sku + fee_type + fee_item + fee_name
     * @param vendorCode 倍思奇服务商编码
     * @param overseasSku 海外仓SKU
     * @param feeItem 费用项（来自费用映射表）
     * @param feeType 费用类型（来自费用映射表）
     * @param feeName 费用名称（来自费用映射表）
     * @return 账单ID列表，如果未找到返回空列表
     */
    public List<Long> matchBillIdsByAccrualDetail(String vendorCode, String overseasSku, String feeItem,
                                          String feeType, String feeName) {
        if (StrUtil.isBlank(vendorCode) || StrUtil.isBlank(overseasSku) || StrUtil.isBlank(feeType)
                || StrUtil.isBlank(feeItem) || StrUtil.isBlank(feeName)) {
            return Collections.emptyList();
        }

        // 构建查询条件，查询多条
        LambdaQueryWrapper<StorageBillWide> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(StorageBillWide::getVendorCode, vendorCode)
                .eq(StorageBillWide::getOverseasSku, overseasSku)
                .eq(StorageBillWide::getFeeItem, feeItem)  // 1级
                .eq(StorageBillWide::getFeeType, feeType)  // 2级
                .eq(StorageBillWide::getFeeName, feeName) // 3级
                .eq(StorageBillWide::getArchiveStatus, 0)
                .select(StorageBillWide::getId);

        List<StorageBillWide> bills = storageBillWideMapper.selectList(wrapper);
        if (CollUtil.isEmpty(bills)) {
            return Collections.emptyList();
        }

        return bills.stream()
                .map(StorageBillWide::getId)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
    }

}

