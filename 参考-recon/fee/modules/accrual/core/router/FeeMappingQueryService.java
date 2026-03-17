package org.bsq.tms.fee.modules.accrual.core.router;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.fee.modules.accrual.enums.BusinessTypeEnum;
import org.bsq.tms.fee.modules.accrual.domain.entity.FeeAccrualFeeMapping;
import org.bsq.tms.fee.modules.accrual.mapper.FeeAccrualFeeMappingMapper;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 费用映射配置查询服务
 * 根据业务类型查询 FeeAccrualFeeMapping 获取费用项配置
 * 
 * <p>核心功能：
 * <ul>
 *   <li>根据业务类型查询费用映射配置</li>
 *   <li>费用项分组（出库费、入库费、尾程费、易仓履约费等）</li>
 *   <li>费用项过滤和优先级排序</li>
 * </ul>
 */
@Slf4j
@Service("accrualFeeMappingQueryService")
@RequiredArgsConstructor
public class FeeMappingQueryService {

    private final FeeAccrualFeeMappingMapper feeMappingMapper;

    /**
     * 根据业务类型查询费用映射
     *
     * @param businessTypeEnum 业务类型枚举
     * @param warehouseCode    仓库代码（可选，用于精确匹配）
     * @return 费用映射列表
     */
    /*public List<FeeAccrualFeeMapping> queryByBusinessType(BusinessTypeEnum businessTypeEnum, String warehouseCode) {
        if (businessTypeEnum == null) {
            log.warn("业务类型为空，无法查询费用映射");
            return Collections.emptyList();
        }

        log.debug("查询费用映射: businessType={}, warehouseCode={}", businessTypeEnum, warehouseCode);

        LambdaQueryWrapper<FeeAccrualFeeMapping> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(FeeAccrualFeeMapping::getStatus, 1) // 启用状态
                    .eq(FeeAccrualFeeMapping::getIsDeleted, 0); // 未删除

        // 根据业务类型匹配费用项
        // 这里简化处理，实际可能需要更复杂的映射逻辑
        String businessTypeStr = businessTypeEnum.getCode();
        
        // 模糊匹配费用项名称或收费项目
        queryWrapper.and(wrapper -> wrapper
                .like(FeeAccrualFeeMapping::getChargeItem, businessTypeStr)
                .or()
                .like(FeeAccrualFeeMapping::getFeeName, getFeeCategoryByBusinessType(businessTypeEnum))
        );

        // 如果指定了仓库代码，优先匹配仓库级别的配置
        if (warehouseCode != null && !warehouseCode.isEmpty()) {
            queryWrapper.and(wrapper -> wrapper
                    .eq(FeeAccrualFeeMapping::getWarehouseCode, warehouseCode)
                    .or()
                    .isNull(FeeAccrualFeeMapping::getWarehouseCode)
            );
            // 按照仓库代码排序，有仓库代码的优先
            queryWrapper.orderByDesc(FeeAccrualFeeMapping::getWarehouseCode);
        }

        List<FeeAccrualFeeMapping> result = feeMappingMapper.selectList(queryWrapper);
        log.debug("查询到费用映射数量: {}", result.size());

        return result;
    }*/

    /**
     * 按费用类型分组
     * 将费用映射按照费用类型（出库费、入库费、尾程费等）分组
     *
     * @param feeMappings 费用映射列表
     * @return 按费用类型分组的 Map
     */
    public Map<String, List<FeeAccrualFeeMapping>> groupByFeeType(List<FeeAccrualFeeMapping> feeMappings) {
        if (feeMappings == null || feeMappings.isEmpty()) {
            return Collections.emptyMap();
        }

        Map<String, List<FeeAccrualFeeMapping>> grouped = feeMappings.stream()
                .collect(Collectors.groupingBy(
                        mapping -> mapping.getFeeType() != null ? mapping.getFeeType() : "其他",
                        LinkedHashMap::new,
                        Collectors.toList()
                ));

        log.debug("费用映射分组结果: {}", grouped.keySet());
        return grouped;
    }

    /**
     * 获取出库费映射
     *
     * @param feeMappings 费用映射列表
     * @return 出库费映射列表
     */
    public List<FeeAccrualFeeMapping> getOutboundFeeMappings(List<FeeAccrualFeeMapping> feeMappings) {
        return filterByFeeType(feeMappings, "出库费", "库内费");
    }

    /**
     * 获取入库费映射
     *
     * @param feeMappings 费用映射列表
     * @return 入库费映射列表
     */
    public List<FeeAccrualFeeMapping> getInboundFeeMappings(List<FeeAccrualFeeMapping> feeMappings) {
        return filterByFeeType(feeMappings, "入库费", "库内费");
    }

    /**
     * 获取尾程费映射
     *
     * @param feeMappings 费用映射列表
     * @return 尾程费映射列表
     */
    public List<FeeAccrualFeeMapping> getLogisticsFeeMappings(List<FeeAccrualFeeMapping> feeMappings) {
        return filterByFeeType(feeMappings, "尾程费", "物流费");
    }

    /**
     * 获取易仓履约费映射
     *
     * @param feeMappings 费用映射列表
     * @return 易仓履约费映射列表
     */
    public List<FeeAccrualFeeMapping> getEcangFulfillmentFeeMappings(List<FeeAccrualFeeMapping> feeMappings) {
        return filterByFeeType(feeMappings, "易仓履约费", "履约费");
    }

    /**
     * 根据费用类型过滤
     *
     * @param feeMappings 费用映射列表
     * @param keywords    关键词（多个关键词任意匹配）
     * @return 过滤后的费用映射列表
     */
    private List<FeeAccrualFeeMapping> filterByFeeType(List<FeeAccrualFeeMapping> feeMappings, String... keywords) {
        if (feeMappings == null || feeMappings.isEmpty()) {
            return Collections.emptyList();
        }

        return feeMappings.stream()
                .filter(mapping -> {
                    String feeType = mapping.getFeeType();
                    String feeName = mapping.getFeeName();
                    if (feeType == null && feeName == null) {
                        return false;
                    }
                    for (String keyword : keywords) {
                        if ((feeType != null && feeType.contains(keyword)) ||
                            (feeName != null && feeName.contains(keyword))) {
                            return true;
                        }
                    }
                    return false;
                })
                .collect(Collectors.toList());
    }

    /**
     * 根据业务类型获取费用分类
     * 用于查询时的模糊匹配
     *
     * @param businessTypeEnum 业务类型枚举
     * @return 费用分类字符串
     */
    private String getFeeCategoryByBusinessType(BusinessTypeEnum businessTypeEnum) {
        if (businessTypeEnum == null) {
            return "";
        }

        String code = businessTypeEnum.getCode();
        
        if (code.startsWith("OUT_")) {
            return "出库费";
        } else if (code.startsWith("IN_")) {
            return "入库费";
        } else {
            return "";
        }
    }

    /**
     * 根据业务类型和费用类型查询费用映射
     * 更精确的查询方式
     *
     * @param businessTypeEnum 业务类型枚举
     * @param feeType          费用类型（出库费、入库费、尾程费等）
     * @param warehouseCode    仓库代码（可选）
     * @return 费用映射列表
     */
    /*public List<FeeAccrualFeeMapping> queryByBusinessTypeAndFeeType(
            BusinessTypeEnum businessTypeEnum, 
            String feeType, 
            String warehouseCode) {
        
        if (businessTypeEnum == null || feeType == null) {
            log.warn("业务类型或费用类型为空，无法查询费用映射");
            return Collections.emptyList();
        }

        log.debug("查询费用映射: businessType={}, feeType={}, warehouseCode={}", 
                businessTypeEnum, feeType, warehouseCode);

        LambdaQueryWrapper<FeeAccrualFeeMapping> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(FeeAccrualFeeMapping::getStatus, 1)
                    .eq(FeeAccrualFeeMapping::getIsDeleted, 0)
                    .like(FeeAccrualFeeMapping::getFeeType, feeType);

        // 业务类型匹配
        String businessTypeStr = businessTypeEnum.getCode();
        queryWrapper.like(FeeAccrualFeeMapping::getChargeItem, businessTypeStr);

        // 仓库代码匹配
        if (warehouseCode != null && !warehouseCode.isEmpty()) {
            queryWrapper.and(wrapper -> wrapper
                    .eq(FeeAccrualFeeMapping::getWarehouseCode, warehouseCode)
                    .or()
                    .isNull(FeeAccrualFeeMapping::getWarehouseCode)
            );
        }

        List<FeeAccrualFeeMapping> result = feeMappingMapper.selectList(queryWrapper);
        log.debug("查询到费用映射数量: {}", result.size());

        return result;
    }*/

    /**
     * 判断是否存在费用映射
     *
     * @param businessTypeEnum 业务类型枚举
     * @return true-存在，false-不存在
     */
    /*public boolean hasFeeMapping(BusinessTypeEnum businessTypeEnum) {
        List<FeeAccrualFeeMapping> mappings = queryByBusinessType(businessTypeEnum, null);
        return mappings != null && !mappings.isEmpty();
    }*/
}
