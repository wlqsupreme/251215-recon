package org.bsq.tms.fee.modules.reconciliation.utils;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson.JSON;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.fee.common.enums.StorageBillImportEnums;
import org.bsq.tms.fee.common.util.DateUtils;
import org.bsq.tms.fee.modules.accrual.domain.assembler.StorageBillImportAssembler;
import org.bsq.tms.fee.modules.accrual.domain.dto.StorageBillImportUserConfigCompareDTO;
import org.bsq.tms.fee.modules.accrual.domain.dto.StorageBillImportUserConfigItemSaveRequest;
import org.bsq.tms.fee.modules.accrual.domain.entity.FeeAccrualDetail;
import org.bsq.tms.fee.modules.accrual.domain.entity.FeeAccrualFeeMappingCategory;
import org.bsq.tms.fee.modules.accrual.mapper.FeeAccrualFeeMappingCategoryMapper;
import org.bsq.tms.fee.modules.reconciliation.domain.dto.*;
import org.bsq.tms.fee.modules.storage.domain.entity.StorageBillImportUserConfig;
import org.bsq.tms.fee.modules.storage.domain.entity.StorageBillWide;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * 日志处理工具类
 *
 * @author bsq
 * @date 2021/09/08
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class LogHandlerUtils {

    /**
     * 业务类型分类类型常量
     */
    private static final String CATEGORY_TYPE_BIZ = "BIZ";

    /**
     * 启用状态：启用
     */
    private static final Integer STATUS_ENABLED = 1;

    /**
     * 删除标志：未删除
     */
    private static final Integer IS_DELETED_NO = 0;

    private final FeeAccrualFeeMappingCategoryMapper categoryMapper;

    /**
     * 创建账单对账对比DTO
     *
     * @param reconBillViewId 对账记录ID
     * @param bill            账单数据
     * @param accrualDetail   计提明细数据（可能为null）
     * @return 对比DTO
     */
    public BillReconCompareDTO createBillReconCompareDTO(Long reconBillViewId, StorageBillWide bill, FeeAccrualDetail accrualDetail) {
        BillReconCompareDTO compareDTO = new BillReconCompareDTO();
        compareDTO.setReconBillViewId(reconBillViewId);

        if (Objects.nonNull(bill)) {
            compareDTO.setBillItems(List.of(convertBillToDTO(bill)));
        }
        if (Objects.nonNull(accrualDetail)) {
            compareDTO.setDetailItems(List.of(convertAccrualDetailToDTO(accrualDetail)));
        }
        return compareDTO;
    }



    /**
     * 构建对账单号配置（设置）比较DTO对象
     * 字段与 ReconBillNoConfigVO 保持一致
     */
    public ReconBillNoConfigCompareDTO buildBillNoCompareDTO(StorageBillImportUserConfig config, Boolean isUpdate) {
        ReconBillNoConfigCompareDTO dto = new ReconBillNoConfigCompareDTO();
        dto.setId(config.getId());
        // 设置配置类型
        if (StrUtil.isNotBlank(config.getConfigType())) {
            try {
                dto.setConfigType(StorageBillImportEnums.Type.fromCode(config.getConfigType()));
            } catch (IllegalArgumentException e) {
                log.warn("无法解析配置类型: {}", config.getConfigType(), e);
            }
        }
        dto.setVendorCode(config.getVendorCode());
        dto.setVendorName(config.getVendorName());
        dto.setSheetName(config.getSheetName());
        // 从 configPayload 中解析 rules，与 listBillNoConfig 方法保持一致
        List<ReconBillNoRuleDTO> rules = JSON.parseArray(toPayloadString(config), ReconBillNoRuleDTO.class);
        // 将 ReconBillNoRuleDTO 转换为 ReconBillNoRule
        List<ReconBillNoConfigCompareDTO.ReconBillNoRule> ruleList = Optional.ofNullable(rules)
                .map(ruleDTOList -> ruleDTOList.stream()
                        .map(ruleDto -> convertToRule(ruleDto, isUpdate))
                        .collect(Collectors.toList()))
                .orElse(null);
        dto.setRules(ruleList);
        return dto;
    }



    /**
     * 构建账单对账差异系数比较DTO对象
     * 字段与 ReconDiffThresholdVO 保持一致
     */
    public ReconDiffThresholdConfigCompareDTO buildDiffThresholdCompareDTO(StorageBillImportUserConfig config,Boolean isUpdate) {
        ReconDiffThresholdConfigCompareDTO dto = new ReconDiffThresholdConfigCompareDTO();
        dto.setId(config.getId());
        // 设置配置类型
        if (StrUtil.isNotBlank(config.getConfigType())) {
            try {
                dto.setConfigType(StorageBillImportEnums.Type.fromCode(config.getConfigType()));
            } catch (IllegalArgumentException e) {
                log.warn("无法解析配置类型: {}", config.getConfigType(), e);
            }
        }
        dto.setVendorCode(config.getVendorCode());
        dto.setVendorName(config.getVendorName());
        dto.setSheetName(config.getSheetName());
        // 从 configPayload 中解析 metrics，与 listDiffThresholdConfig 方法保持一致
        String payloadStr = Optional.ofNullable(config.getConfigPayload())
                .map(String::valueOf)
                .filter(StrUtil::isNotBlank)
                .orElse("{}");
        ReconDiffThresholdConfigPayload payload = JSON.parseObject(payloadStr, ReconDiffThresholdConfigPayload.class);
        // 将 ReconDiffThresholdMetricDTO 转换为 ReconDiffThresholdMetric
        List<ReconDiffThresholdConfigCompareDTO.ReconDiffThresholdMetric> metrics = Optional.ofNullable(payload)
                .map(ReconDiffThresholdConfigPayload::getMetrics)
                .map(metricDTOList -> metricDTOList.stream()
                        .map(metricDto -> convertToMetric(metricDto, isUpdate))
                        .collect(Collectors.toList()))
                .orElse(null);
        dto.setMetrics(metrics);
        return dto;
    }



    /**
     * 构建账单配置（编辑）比较DTO对象
     * 字段与 StorageBillImportUserConfigVO 保持一致
     */
    public StorageBillImportUserConfigCompareDTO buildConfigCompareDTO(StorageBillImportUserConfig config, Boolean isUpdate) {
        StorageBillImportUserConfigCompareDTO dto = new StorageBillImportUserConfigCompareDTO();
        dto.setId(config.getId());
        // 设置配置类型
        if (StrUtil.isNotBlank(config.getConfigType())) {
            try {
                dto.setConfigType(StorageBillImportEnums.Type.fromCode(config.getConfigType()));
            } catch (IllegalArgumentException e) {
                log.warn("无法解析配置类型: {}", config.getConfigType(), e);
            }
        }
        dto.setVendorCode(config.getVendorCode());
        dto.setVendorName(config.getVendorName());
        dto.setSheetName(config.getSheetName());
        // 从 configPayload 中解析 configItems，与 toUserConfigVO 方法保持一致
        List<StorageBillImportUserConfigItemSaveRequest> configItems = StorageBillImportAssembler.parseConfigItems(config.getConfigPayload());
        // 将 StorageBillImportUserConfigItemSaveRequest 转换为 StorageBillImportConfigItem
        List<StorageBillImportUserConfigCompareDTO.StorageBillImportConfigItem> items = Optional.ofNullable(configItems)
                .map(itemList -> itemList.stream()
                        .map(item -> convertToConfigItem(item, isUpdate))
                        .collect(Collectors.toList()))
                .orElse(null);
        dto.setConfigItems(items);
        return dto;
    }

    /**
     * 转换账单为DTO
     *
     * @param bill 账单数据（非空）
     * @return 账单DTO
     */
    @SuppressWarnings("null")
    private BillReconCompareDTO.StorageBillWideDTO convertBillToDTO(StorageBillWide bill) {
        BillReconCompareDTO.StorageBillWideDTO billItem = new BillReconCompareDTO.StorageBillWideDTO();
        // 使用BeanUtils复制同名字段
        BeanUtils.copyProperties(bill, billItem);
        // 处理字段名不同的映射：id -> billId
        billItem.setBillId(bill.getId());
        // 处理Date类型到String类型的转换
        if (bill.getOrderTime() != null) {
            billItem.setOrderTime(DateUtils.formatDate(bill.getOrderTime()));
        }
        if (bill.getEstimatedPickupTime() != null) {
            billItem.setEstimatedPickupTime(DateUtils.formatDate(bill.getEstimatedPickupTime()));
        }
        if (bill.getShippingTime() != null) {
            billItem.setShippingTime(DateUtils.formatDate(bill.getShippingTime()));
        }
        return billItem;
    }

    /**
     * 转换计提明细为DTO
     *
     * @param accrualDetail 计提明细数据（非空）
     * @return 计提明细DTO
     */
    @SuppressWarnings("null")
    private BillReconCompareDTO.FeeAccrualDetailDTO convertAccrualDetailToDTO(FeeAccrualDetail accrualDetail) {
        BillReconCompareDTO.FeeAccrualDetailDTO detailItem = new BillReconCompareDTO.FeeAccrualDetailDTO();
        // 先使用BeanUtils复制同名字段
        BeanUtils.copyProperties(accrualDetail, detailItem);
        detailItem.setAccrualId(accrualDetail.getId());
        // 处理LocalDate类型到String类型的转换
        if (accrualDetail.getBillingDate() != null) {
            detailItem.setBillingDate(DateUtils.localDate2StrDate(accrualDetail.getBillingDate()));
        }
        // 处理字段名不同的映射：overseasSku -> aoverseasSku（DTO中字段名拼写错误）
        detailItem.setAoverseasSku(accrualDetail.getOverseasSku());
        // 处理LocalDateTime类型到String类型的转换
        if (accrualDetail.getOverseasOutboundTime() != null) {
            detailItem.setOverseasOutboundTime(DateUtils.formatToDateTimeString(accrualDetail.getOverseasOutboundTime()));
        }
        if (accrualDetail.getPaymentTime() != null) {
            detailItem.setPaymentTime(DateUtils.formatToDateTimeString(accrualDetail.getPaymentTime()));
        }
        // 处理业务类型
        detailItem.setBizTypeLevel1(getCategoryName(accrualDetail.getBizTypeLevel1(), 1));
        detailItem.setBizTypeLevel2(getCategoryName(accrualDetail.getBizTypeLevel2(), 2));
        detailItem.setBizTypeLevel3(getCategoryName(accrualDetail.getBizTypeLevel3(), 3));
        return detailItem;
    }

    /**
     * 根据分类编码和层级获取分类名称
     *
     * @param categoryCode 分类编码
     * @param level        分类层级（1-3）
     * @return 分类名称，如果查询不到则返回null
     */
    private String getCategoryName(String categoryCode, Integer level) {
        if (categoryCode == null) {
            return null;
        }
        try {
            LambdaQueryWrapper<FeeAccrualFeeMappingCategory> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(FeeAccrualFeeMappingCategory::getCategoryCode, categoryCode)
                    .eq(FeeAccrualFeeMappingCategory::getCategoryType, CATEGORY_TYPE_BIZ)
                    .eq(FeeAccrualFeeMappingCategory::getStatus, STATUS_ENABLED)
                    .eq(FeeAccrualFeeMappingCategory::getIsDeleted, IS_DELETED_NO)
                    .eq(FeeAccrualFeeMappingCategory::getCategoryLevel, level);
            FeeAccrualFeeMappingCategory category = categoryMapper.selectOne(wrapper);
            return category != null ? category.getCategoryName() : null;
        } catch (Exception e) {
            log.warn("查询业务类型分类失败 | categoryCode={}, level={}", categoryCode, level, e);
            return null;
        }
    }

    @SuppressWarnings("null")
    private String toPayloadString(StorageBillImportUserConfig config) {
        if (config == null || config.getConfigPayload() == null) {
            return "[]";
        }
        return String.valueOf(config.getConfigPayload());
    }

    /**
     * 将 ReconBillNoRuleDTO 转换为 ReconBillNoRule
     */
    @SuppressWarnings("null")
    private ReconBillNoConfigCompareDTO.ReconBillNoRule convertToRule(ReconBillNoRuleDTO dto, Boolean isUpdate) {
        ReconBillNoConfigCompareDTO.ReconBillNoRule rule = new ReconBillNoConfigCompareDTO.ReconBillNoRule();
        rule.setField(dto.getField());
        rule.setDisplayName(dto.getDisplayName());
        rule.setEnabled(dto.getEnabled() != null ? String.valueOf(dto.getEnabled()) : null);
        rule.setPriority(dto.getPriority() != null ? String.valueOf(dto.getPriority()) : null);

        // 处理 mappingFields
        if (CollUtil.isNotEmpty(dto.getMappingFields())) {
            if (isUpdate) {
                // 更新时显示为：显示名称：映射字段列表
                String displayName = StrUtil.blankToDefault(dto.getDisplayName(), dto.getField());
                rule.setMappingFields(displayName + "：" + String.join("、", dto.getMappingFields()));
            } else {
                // 新增时直接显示映射字段列表
                rule.setMappingFields(String.join("、", dto.getMappingFields()));
            }
        } else {
            rule.setMappingFields(null);
        }

        return rule;
    }

    /**
     * 将 ReconDiffThresholdMetricDTO 转换为 ReconDiffThresholdMetric
     */
    @SuppressWarnings("null")
    private ReconDiffThresholdConfigCompareDTO.ReconDiffThresholdMetric convertToMetric(ReconDiffThresholdMetricDTO dto, Boolean isUpdate) {
        ReconDiffThresholdConfigCompareDTO.ReconDiffThresholdMetric metric = new ReconDiffThresholdConfigCompareDTO.ReconDiffThresholdMetric();
        metric.setMetricType(dto.getMetricType());
        metric.setDisplayName(dto.getDisplayName());
        if (isUpdate){
            metric.setRatioThreshold(dto.getDisplayName() + "：" + dto.getRatioThreshold());
            metric.setAbsThreshold(dto.getDisplayName() + "：" + dto.getAbsThreshold());
        }else{
            metric.setRatioThreshold(String.valueOf(dto.getRatioThreshold()));
            metric.setAbsThreshold(String.valueOf(dto.getAbsThreshold()));
        }

        return metric;
    }

    /**
     * 将 StorageBillImportUserConfigItemSaveRequest 转换为 StorageBillImportConfigItem
     */
    @SuppressWarnings("null")
    private StorageBillImportUserConfigCompareDTO.StorageBillImportConfigItem convertToConfigItem(
            StorageBillImportUserConfigItemSaveRequest dto, Boolean isUpdate) {
        StorageBillImportUserConfigCompareDTO.StorageBillImportConfigItem item =
                new StorageBillImportUserConfigCompareDTO.StorageBillImportConfigItem();
        item.setDbField(dto.getDbField());
        item.setDisplayName(dto.getDisplayName());
        item.setMappingMode(dto.getMappingMode() != null ? dto.getMappingMode().name() : null);
        item.setContent(dto.getContent());
        item.setValueType(dto.getValueType());
        item.setRequired(dto.getRequired() != null ? String.valueOf(dto.getRequired()) : null);
        item.setSort(dto.getSort() != null ? String.valueOf(dto.getSort()) : null);

        // 处理 vendorHeaderList
        if (CollUtil.isNotEmpty(dto.getVendorHeaderList())) {
            if (isUpdate) {
                // 更新时显示为：显示名称：表头列表
                String displayName = StrUtil.blankToDefault(dto.getDisplayName(), dto.getDbField());
                item.setVendorHeaderList(displayName + "：" + String.join("、", dto.getVendorHeaderList()));
            } else {
                // 新增时直接显示表头列表
                item.setVendorHeaderList(String.join("、", dto.getVendorHeaderList()));
            }
        } else {
            item.setVendorHeaderList(null);
        }

        return item;
    }

}
