package org.bsq.tms.fee.modules.storage.processor;

import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.bsq.tms.fee.common.constants.PriceCardConstants;
import org.bsq.tms.fee.common.enums.BillingUnitEnum;
import org.bsq.tms.fee.common.enums.FeeCategoryEnum;
import org.bsq.tms.fee.common.enums.StorageAgeUnitEnum;
import org.bsq.tms.fee.common.enums.VolumeUnitEnum;
import org.bsq.tms.fee.modules.pricecard.domain.dto.ConditionRuleResult;
import org.bsq.tms.fee.modules.pricecard.domain.dto.RuleParser;
import org.bsq.tms.fee.modules.pricecard.domain.dto.WarehousePriceCardImportDTO;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 库龄阶梯费处理器
 * 负责库龄类数据的分组、排序和表达式生成
 */
@Component
@Slf4j
public class StorageAgeProcessor {

    @Resource
    private RuleParser ruleParser;

    /**
     * 处理库龄阶梯费数据
     *
     * @param dataList 所有导入数据
     * @return 分组后的库龄数据Map，key=groupKey, value=分组后的数据列表
     */
    public Map<String, List<WarehousePriceCardImportDTO>> groupAndSort(List<WarehousePriceCardImportDTO> dataList) {
        // 1. 识别库龄数据并分组
        Map<String, List<WarehousePriceCardImportDTO>> groups = new HashMap<>();

        for (WarehousePriceCardImportDTO dto : dataList) {
            if (isStorageAgeItem(dto)) {
                String groupKey = buildGroupKey(dto);
                groups.computeIfAbsent(groupKey, k -> new ArrayList<>()).add(dto);
            }
        }

        // 2. 对每组数据排序（按库龄范围的最小值排序）
        for (List<WarehousePriceCardImportDTO> group : groups.values()) {
            group.sort((dto1, dto2) -> {
                RangeInfo range1 = parseStorageAgeRange(dto1);
                RangeInfo range2 = parseStorageAgeRange(dto2);
                
                if (range1 == null && range2 == null) {
                    return 0;
                }
                if (range1 == null) {
                    return -1;
                }
                if (range2 == null) {
                    return 1;
                }
                
                // 按最小值排序
                return Integer.compare(range1.minValue, range2.minValue);
            });
        }

        return groups;
    }

    /**
     * 为一组库龄数据生成累加表达式（支持多条件灵活配对）
     * <p>
     * 支持场景：
     * 1. 单条件：库龄 + 单位1（如：库龄(月) + /m³·月）
     * 2. 多条件：柜型 + 库龄 + 单位1 + 单位2（如：柜型=20GP + 库龄(月) + /柜 + /m³·月）
     *
     * @param groupItems 同组的库龄数据（已排序）
     */
    public void generateExpressions(List<WarehousePriceCardImportDTO> groupItems) {
        if (groupItems.isEmpty()) {
            return;
        }
        
        // 打印排序后的数据，方便调试
        log.info("开始生成库龄阶梯表达式，共{}个阶梯", groupItems.size());
        for (int i = 0; i < groupItems.size(); i++) {
            RangeInfo range = parseStorageAgeRange(groupItems.get(i));
            if (range != null) {
                log.info("阶梯{}：行号={}, 规则={}, 范围={}{},{}{}",
                        i + 1,
                        groupItems.get(i).getRowIndex(),
                        getStorageAgeRule(groupItems.get(i)),
                        range.leftInclusive ? "[" : "(",
                        range.minValue,
                        range.maxValue,
                        range.rightInclusive ? "]" : ")");
            }
        }

        // 逐个生成累加表达式
        for (int i = 0; i < groupItems.size(); i++) {
            WarehousePriceCardImportDTO currentItem = groupItems.get(i);
            
            // 1. 智能识别库龄相关的单位和金额（支持unit1或unit2）
            StorageAgeConfig config = identifyStorageAgeConfig(currentItem);
            
            if (config == null) {
                log.warn("第{}个item未识别到库龄配置，跳过", i + 1);
                continue;
            }

            // 2. 解析当前阶梯的范围（支持四种边界组合）
            RangeInfo currentRange = parseStorageAgeRange(currentItem);
            if (currentRange == null) {
                log.warn("第{}个item无法解析库龄范围，跳过", i + 1);
                continue;
            }

            // 3. 构建累加表达式
            StringBuilder expr = new StringBuilder();

            // 3.1 处理固定费用部分（如果存在）
            if (config.hasFixedAmount) {
                expr.append(config.fixedAmountPart).append(" + ");
            }

            // 3.2 累加之前所有完整阶梯
            for (int j = 0; j < i; j++) {
                WarehousePriceCardImportDTO prevItem = groupItems.get(j);
                RangeInfo prevRange = parseStorageAgeRange(prevItem);
                if (prevRange == null) {
                    log.warn("第{}个item无法解析库龄范围，跳过累加", j + 1);
                    continue;
                }
                
                // 获取前一阶梯的库龄费率
                StorageAgeConfig prevConfig = identifyStorageAgeConfig(prevItem);
                if (prevConfig == null) {
                    log.warn("第{}个item未识别到库龄配置，跳过累加", j + 1);
                    continue;
                }
                String prevRate = prevConfig.storageAgeRate;

                // 计算该阶梯的实际天数/月数
                // 起始值：左开则+1，左闭则不变
                // 结束值：右闭则+1，右开则不变
                int startInclusive = prevRange.leftInclusive ? prevRange.minValue : prevRange.minValue + 1;
                
                // 如果是最后一个阶梯且没有明确的上限（如"超出120的部分"），则使用当前阶梯的起始值作为上限
                int endExclusive;
                if (prevRange.maxValue == Integer.MAX_VALUE && j < i - 1) {
                    // 如果不是最后一个阶梯，但maxValue是MAX_VALUE，则使用下一个阶梯的起始值
                    RangeInfo nextRange = parseStorageAgeRange(groupItems.get(j + 1));
                    if (nextRange != null) {
                        endExclusive = nextRange.leftInclusive ? nextRange.minValue : nextRange.minValue + 1;
                    } else {
                        // 如果无法解析下一个阶梯，则跳过当前阶梯
                        log.warn("无法确定阶梯{}的上限，跳过累加", j + 1);
                        continue;
                    }
                } else {
                    // 正常情况：右闭则+1，右开则不变
                    endExclusive = prevRange.rightInclusive ? prevRange.maxValue + 1 : prevRange.maxValue;
                }
                
                int days = endExclusive - startInclusive;

                // 只有当天数>0时才累加
                if (days > 0) {
                    expr.append(config.storageAgePrefix).append(" * ").append(days).append(" * ").append(prevRate);
                    expr.append(" + ");
                    
                    log.debug("累加第{}阶梯: {}天/月 * 费率{} (范围: {}{},{}{}, start={}, end={})", 
                            j + 1, days, prevRate,
                            prevRange.leftInclusive ? "[" : "(",
                            prevRange.minValue,
                            prevRange.maxValue,
                            prevRange.rightInclusive ? "]" : ")",
                            startInclusive, endExclusive);
                }
            }

            // 3.3 当前阶梯（使用变量）
            // 计算当前阶梯的起始值（用于变量表达式）
            // 修改：使用前一个阶梯的结束值而不是当前阶梯的起始值
            int currentStartValue;
            if (i == 0) {
                // 第一个阶梯，起始值为0
                currentStartValue = 0;
            } else {
                // 非第一个阶梯，起始值应为前一个阶梯的结束值
                RangeInfo prevRange = parseStorageAgeRange(groupItems.get(i - 1));
                if (prevRange != null) {
                    // 前一个阶梯的结束值：右闭则等于maxValue，右开则等于maxValue-1
                    currentStartValue = prevRange.rightInclusive ? prevRange.maxValue : prevRange.maxValue - 1;
                } else {
                    // 如果无法解析前一个阶梯，则回退到原来的逻辑
                    currentStartValue = currentRange.leftInclusive ? currentRange.minValue : currentRange.minValue + 1;
                }
            }
            
            expr.append(config.storageAgePrefix)
                    .append(" * (")
                    .append(config.ageParam)
                    .append(" - ")
                    .append(currentStartValue)
                    .append(") * ")
                    .append(config.storageAgeRate);

            // 3.4 设置到DTO
            currentItem.setCalculationExpression(expr.toString());

            log.debug("库龄阶梯{}表达式: {} (库龄单位: {}, 范围: {}{},{}{})", 
                    i + 1, expr, config.storageAgeUnit,
                    currentRange.leftInclusive ? "[" : "(",
                    currentRange.minValue,
                    currentRange.maxValue,
                    currentRange.rightInclusive ? "]" : ")");
        }
    }

    /**
     * 库龄范围信息
     */
    private static class RangeInfo {
        int minValue;
        int maxValue;
        boolean leftInclusive;  // 左闭合
        boolean rightInclusive; // 右闭合
        boolean hasBothBounds;  // 是否有双边界
    }

    /**
     * 解析库龄范围，支持四种边界组合
     * 
     * @param dto 导入数据对象
     * @return 范围信息，如果无法解析则返回null
     */
    private RangeInfo parseStorageAgeRange(WarehousePriceCardImportDTO dto) {
        String conditionCode = null;
        String conditionRule = null;
        
        // 找到库龄条件
        if (StorageAgeUnitEnum.isStorageAgeParam(dto.getBillingCondition1Code())) {
            conditionCode = dto.getBillingCondition1Code();
            conditionRule = dto.getConditionRule1();
        } else if (StorageAgeUnitEnum.isStorageAgeParam(dto.getBillingCondition2Code())) {
            conditionCode = dto.getBillingCondition2Code();
            conditionRule = dto.getConditionRule2();
        } else if (StorageAgeUnitEnum.isStorageAgeParam(dto.getBillingCondition3Code())) {
            conditionCode = dto.getBillingCondition3Code();
            conditionRule = dto.getConditionRule3();
        }
        
        if (StringUtils.isBlank(conditionCode) || StringUtils.isBlank(conditionRule)) {
            return null;
        }
        
        try {
            // 使用RuleParser解析条件规则
            ConditionRuleResult result = ruleParser.parse(conditionCode, conditionRule);
            if (result == null || result.getParams() == null) {
                log.warn("RuleParser解析失败: conditionCode={}, conditionRule={}", conditionCode, conditionRule);
                return null;
            }
            
            Map<String, Object> params = result.getParams();
            RangeInfo range = new RangeInfo();
            
            // 双边范围：minValue operator X operator2 maxValue
            if (params.containsKey("minValue") && params.containsKey("maxValue")) {
                range.minValue = new BigDecimal(String.valueOf(params.get("minValue"))).intValue();
                range.maxValue = new BigDecimal(String.valueOf(params.get("maxValue"))).intValue();

                String operator = String.valueOf(params.get("operator"));
                String operator2 = String.valueOf(params.get("operator2"));
                
                // 左边界：>= 或 <= 表示闭合，> 或 < 表示开放
                range.leftInclusive = ">=".equals(operator) || "<=".equals(operator);
                
                // 右边界：<= 表示闭合，< 表示开放
                range.rightInclusive = "<=".equals(operator2);
                
                range.hasBothBounds = true;
                
                log.debug("解析双边范围: {}{},{}{} -> leftInclusive={}, rightInclusive={}", 
                        range.leftInclusive ? "[" : "(", range.minValue,
                        range.maxValue, range.rightInclusive ? "]" : ")",
                        range.leftInclusive, range.rightInclusive);
                
            } else if (params.containsKey("value")) {
                // 单边范围：X operator value
                int value = new BigDecimal(String.valueOf(params.get("value"))).intValue();
                String operator = String.valueOf(params.get("operator"));
                
                if (">".equals(operator)) {
                    // X > 180 → [181, ∞)
                    range.minValue = value + 1;
                    range.maxValue = Integer.MAX_VALUE;
                    range.leftInclusive = true;
                    range.rightInclusive = false;
                } else if (">=".equals(operator)) {
                    // X >= 180 → [180, ∞)
                    range.minValue = value;
                    range.maxValue = Integer.MAX_VALUE;
                    range.leftInclusive = true;
                    range.rightInclusive = false;
                } else if ("<".equals(operator)) {
                    // X < 60 → [0, 60)
                    range.minValue = 0;
                    range.maxValue = value;
                    range.leftInclusive = true;
                    range.rightInclusive = false;
                } else if ("<=".equals(operator)) {
                    // X <= 60 → [0, 60]
                    range.minValue = 0;
                    range.maxValue = value;
                    range.leftInclusive = true;
                    range.rightInclusive = true;
                }
            } else if (conditionRule.contains(PriceCardConstants.EXCEED)) {
                // 特殊处理"超出X的部分"格式
                Pattern pattern = Pattern.compile("([0-9.]+)");
                Matcher matcher = pattern.matcher(conditionRule);
                if (matcher.find()) {
                    int threshold = Integer.parseInt(matcher.group(1));
                    // 超出X的部分 → [X+1, ∞)
                    range.minValue = threshold + 1;
                    range.maxValue = Integer.MAX_VALUE;
                    range.leftInclusive = true;
                    range.rightInclusive = false;
                    
                    log.debug("解析'超出X的部分'格式: {} → [{}, ∞)",
                            conditionRule, range.minValue);
                }
                
                range.hasBothBounds = false;
                
                log.debug("解析单边范围: {} -> [{}, ∞)",
                        conditionRule, range.minValue);
            } else {
                log.warn("无法识别的参数格式: {}", params);
                return null;
            }
            
            return range;
            
        } catch (Exception e) {
            log.error("解析库龄范围失败: conditionCode={}, conditionRule={}", conditionCode, conditionRule, e);
            return null;
        }
    }

    /**
     * 智能识别库龄配置（支持unit1或unit2）
     * <p>
     * 场景1：单条件（库龄 + unit1）
     * - 条件1: 库龄(月), 规则1: 0<库龄≤30
     * - 金额1: 1, 单位1: /m³·月
     * <p>
     * 场景2：多条件（其他条件 + 库龄 + unit1 + unit2）
     * - 条件1: 柜型, 规则1: 20GP
     * - 条件2: 库龄(月), 规则2: 0<库龄≤30
     * - 金额1: 20, 单位1: /柜
     * - 金额2: 1, 单位2: /m³·月
     *
     * @return 库龄配置，如果无法识别则返回null
     */
    private StorageAgeConfig identifyStorageAgeConfig(WarehousePriceCardImportDTO dto) {
        // 1. 尝试从unit1识别库龄单位
        String unit1 = dto.getBillingUnit1();
        BillingUnitEnum billingUnit1 = BillingUnitEnum.fromUnit(unit1);
        
        if (billingUnit1 != null && billingUnit1.isStorageAgeType()) {
            // unit1是库龄单位（单条件场景）
            return buildStorageAgeConfig(dto, unit1, billingUnit1, dto.getChargedAmount1(), null, null, null);
        }

        // 2. 尝试从unit2识别库龄单位
        String unit2 = dto.getBillingUnit2();
        if (StringUtils.isBlank(unit2)) {
            log.warn("unit1和unit2都不是库龄单位: unit1={}, unit2={}", unit1, unit2);
            return null;
        }

        BillingUnitEnum billingUnit2 = BillingUnitEnum.fromUnit(unit2);
        if (billingUnit2 != null && billingUnit2.isStorageAgeType()) {
            // unit2是库龄单位，需要找到非库龄条件来生成固定费用表达式
            NonStorageAgeCondition fixedCondition = findNonStorageAgeCondition(dto);
            if (fixedCondition != null) {
                // unit2是库龄单位，unit1是固定费用单位（多条件场景）
                return buildStorageAgeConfig(dto, unit2, billingUnit2, dto.getChargedAmount2(),
                        dto.getChargedAmount1(), fixedCondition.conditionCode, fixedCondition.conditionRule);
            } else {
                log.warn("未找到非库龄条件，无法生成固定费用表达式");
                return null;
            }
        }

        log.warn("unit1和unit2都不是库龄单位: unit1={}, unit2={}", unit1, unit2);
        return null;
    }

    /**
     * 查找非库龄条件（用于生成固定费用表达式）
     */
    private NonStorageAgeCondition findNonStorageAgeCondition(WarehousePriceCardImportDTO dto) {
        // 检查条件1
        if (StringUtils.isNotBlank(dto.getBillingCondition1Code()) &&
                !StorageAgeUnitEnum.isStorageAgeParam(dto.getBillingCondition1Code())) {
            return new NonStorageAgeCondition(dto.getBillingCondition1Code(), dto.getConditionRule1());
        }

        // 检查条件2
        if (StringUtils.isNotBlank(dto.getBillingCondition2Code()) &&
                !StorageAgeUnitEnum.isStorageAgeParam(dto.getBillingCondition2Code())) {
            return new NonStorageAgeCondition(dto.getBillingCondition2Code(), dto.getConditionRule2());
        }

        // 检查条件3
        if (StringUtils.isNotBlank(dto.getBillingCondition3Code()) &&
                !StorageAgeUnitEnum.isStorageAgeParam(dto.getBillingCondition3Code())) {
            return new NonStorageAgeCondition(dto.getBillingCondition3Code(), dto.getConditionRule3());
        }

        return null;
    }

    /**
     * 非库龄条件内部类
     */
    private static class NonStorageAgeCondition {
        String conditionCode;
        String conditionRule;

        NonStorageAgeCondition(String conditionCode, String conditionRule) {
            this.conditionCode = conditionCode;
            this.conditionRule = conditionRule;
        }
    }

    /**
     * 构建库龄配置
     *
     * @param dto                库龄数据DTO
     * @param storageAgeUnit     库龄单位（如：/m³·月）
     * @param billingUnit        计费单位枚举
     * @param storageAgeRate     库龄费率（如：1）
     * @param fixedAmount        固定金额（如：20），可为null
     * @param fixedConditionCode 固定费用的条件code（如：containerType），可为null
     * @param fixedConditionRule 固定费用的条件规则（如：20GP），可为null
     * @return 库龄配置
     */
    private StorageAgeConfig buildStorageAgeConfig(WarehousePriceCardImportDTO dto,
                                                   String storageAgeUnit,
                                                   BillingUnitEnum billingUnit,
                                                   String storageAgeRate,
                                                   String fixedAmount,
                                                   String fixedConditionCode,
                                                   String fixedConditionRule) {
        StorageAgeConfig config = new StorageAgeConfig();
        config.storageAgeUnit = storageAgeUnit;
        config.storageAgeRate = storageAgeRate;

        // 1. 确定库龄参数（inventoryAgeDay 或 inventoryAgeMonth）
        StorageAgeUnitEnum ageUnit = StorageAgeUnitEnum.fromUnitString(storageAgeUnit);
        config.ageParam = ageUnit.getParamCode();

        // 2. 构建库龄计算前缀
        if (billingUnit.isVolumeType()) {
            // 体积类：pcsCount * volume * 体积转换系数
            double volumeFactor = extractVolumeConversionFactor(storageAgeUnit);
            config.storageAgePrefix = "pcsCount * volume / " + formatFactor(volumeFactor);
        } else if (billingUnit.isPalletType()) {
            // 托数类：palletCount
            config.storageAgePrefix = "palletCount";
        } else {
            log.warn("未知的库龄单位类型: {}", storageAgeUnit);
            return null;
        }

        // 3. 处理固定费用部分（如果存在）
        if (StringUtils.isNotBlank(fixedAmount) && !"0".equals(fixedAmount)) {
            config.hasFixedAmount = true;
            
            // 使用 RuleParser 解析非库龄条件生成表达式
            if (StringUtils.isNotBlank(fixedConditionCode) && StringUtils.isNotBlank(fixedConditionRule)) {
                try {
                    ConditionRuleResult result = ruleParser.parse(fixedConditionCode, fixedConditionRule);
                    if (result != null && StringUtils.isNotBlank(result.getExpression())) {
                        // 生成固定费用表达式：条件表达式 * 金额
                        // 例如：containerType=20GP → (containerType == '20GP' ? 1 : 0) * 20
                        // 但实际上对于ENUM类型，RuleParser会生成类似 containerCount 这样的参数
                        // 所以最终表达式为：containerCount * 20
                        config.fixedAmountPart = result.getExpression() + " * " + fixedAmount;
                        log.debug("生成固定费用表达式: {}", config.fixedAmountPart);
                    } else {
                        log.warn("RuleParser解析失败，使用固定金额: {}", fixedAmount);
                        config.fixedAmountPart = fixedAmount;
                    }
                } catch (Exception e) {
                    log.error("解析固定费用条件失败: conditionCode={}, conditionRule={}", 
                            fixedConditionCode, fixedConditionRule, e);
                    config.fixedAmountPart = fixedAmount;
                }
            } else {
                // 没有条件，直接使用固定金额
                config.fixedAmountPart = fixedAmount;
            }
        }

        return config;
    }

    /**
     * 库龄配置内部类
     */
    private static class StorageAgeConfig {
        /**
         * 库龄单位（如：/m³·月）
         */
        String storageAgeUnit;
        
        /**
         * 库龄费率（如：1）
         */
        String storageAgeRate;
        
        /**
         * 库龄参数（inventoryAgeDay 或 inventoryAgeMonth）
         */
        String ageParam;
        
        /**
         * 库龄计算前缀（如：pcsCount * volume * 1000000）
         */
        String storageAgePrefix;
        
        /**
         * 是否有固定费用
         */
        boolean hasFixedAmount = false;
        
        /**
         * 固定费用部分（如：20）
         */
        String fixedAmountPart;
    }

    /**
     * 判断是否为库龄项
     */
    private boolean isStorageAgeItem(WarehousePriceCardImportDTO dto) {
        return StorageAgeUnitEnum.isStorageAgeParam(dto.getBillingCondition1Code()) ||
                StorageAgeUnitEnum.isStorageAgeParam(dto.getBillingCondition2Code()) ||
                StorageAgeUnitEnum.isStorageAgeParam(dto.getBillingCondition3Code());
    }

    /**
     * 构建分组Key
     * 根据费项分类确定分组字段，并包含非库龄条件的值（用于多条件场景）
     * <p>
     * 例如：柜型+库龄的场景，需要将柜型的值加入分组key，这样20GP和40GP的库龄阶梯会分到不同组
     */
    private String buildGroupKey(WarehousePriceCardImportDTO dto) {
        StringBuilder key = new StringBuilder();
        key.append(dto.getFeeCategoryCode()).append("|");
        key.append(dto.getFeeItemCode()).append("|");

        FeeCategoryEnum feeCategory = FeeCategoryEnum.fromCode(dto.getFeeCategoryCode());
        if (feeCategory == null) {
            return key.toString();
        }

        switch (feeCategory) {
            case INBOUND -> {
                // 入库费：费用项 + 国际物流入库模式 + 入库属性 + 入库方式
                key.append(StringUtils.defaultString(dto.getTransportModeCode())).append("|");
                key.append(StringUtils.defaultString(dto.getInboundAttrCode())).append("|");
                key.append(StringUtils.defaultString(dto.getInboundModeCode()));
            }
            case STORAGE -> {
                // 仓租费：费用项 + 入库属性 + 库存类型
                key.append(StringUtils.defaultString(dto.getInboundAttrCode())).append("|");
                key.append(StringUtils.defaultString(dto.getInventoryTypeCode()));
            }
            case OUTBOUND -> {
                // 出库费：费用项 + 派送方式 + 订单属性
                key.append(StringUtils.defaultString(dto.getDeliveryModeCode())).append("|");
                key.append(StringUtils.defaultString(dto.getOrderAttrCode()));
            }
            case VAS_FEE -> // 增getValue服务费：费用项 + 入库属性
                    key.append(StringUtils.defaultString(dto.getInboundAttrCode()));
            default -> throw new IllegalStateException("Unexpected value: " + feeCategory);
        }

        // 添加非库龄条件的值（用于多条件分组）
        // 例如：条件1=柜型，条件2=库龄，则需要将柜型的值加入分组key
        key.append("|");
        appendNonStorageAgeConditionValues(dto, key);

        return key.toString();
    }

    /**
     * 将非库龄条件的值追加到分组key中
     * <p>
     * 用于多条件场景，确保不同的非库龄条件值（如不同柜型）的库龄阶梯分到不同组
     */
    private void appendNonStorageAgeConditionValues(WarehousePriceCardImportDTO dto, StringBuilder key) {
        // 条件1：如果不是库龄，则加入其值
        if (StringUtils.isNotBlank(dto.getBillingCondition1Code()) &&
                !StorageAgeUnitEnum.isStorageAgeParam(dto.getBillingCondition1Code())) {
            key.append(StringUtils.defaultString(dto.getConditionRule1())).append("|");
        }

        // 条件2：如果不是库龄，则加入其值
        if (StringUtils.isNotBlank(dto.getBillingCondition2Code()) &&
                !StorageAgeUnitEnum.isStorageAgeParam(dto.getBillingCondition2Code())) {
            key.append(StringUtils.defaultString(dto.getConditionRule2())).append("|");
        }

        // 条件3：如果不是库龄，则加入其值
        if (StringUtils.isNotBlank(dto.getBillingCondition3Code()) &&
                !StorageAgeUnitEnum.isStorageAgeParam(dto.getBillingCondition3Code())) {
            key.append(StringUtils.defaultString(dto.getConditionRule3()));
        }
    }

    /**
     * 从条件规则中提取阶梯最大值
     * <p>
     * 示例：
     * "0<库龄≤30" → 30
     * "30<库龄≤60" → 60
     * "库龄>180" → Integer.MAX_VALUE
     */
    private int extractMaxValue(WarehousePriceCardImportDTO dto) {
        // 尝试从3个条件规则中提取
        String rule = getStorageAgeRule(dto);

        if (StringUtils.isBlank(rule)) {
            return 0;
        }
        // 替换为标准格式
        rule = rule.replace(">=", "≥").replace("<=", "≤");

        // 双边范围：0<库龄≤30
        Pattern doublePattern = Pattern.compile("[0-9]+\\s*[<＜≤]\\s*[^0-9]+\\s*[<＜≤]\\s*([0-9]+)");
        Matcher matcher = doublePattern.matcher(rule);
        if (matcher.find()) {
            return Integer.parseInt(matcher.group(1));
        }

        // 单边范围：库龄≤30
        Pattern singlePattern = Pattern.compile("[<＜≤]\\s*([0-9]+)");
        matcher = singlePattern.matcher(rule);
        if (matcher.find()) {
            return Integer.parseInt(matcher.group(1));
        }

        // 大于：库龄>180
        Pattern gtPattern = Pattern.compile("[>＞≥]\\s*([0-9]+)");
        matcher = gtPattern.matcher(rule);
        if (matcher.find()) {
            return Integer.MAX_VALUE; // 最后一个阶梯
        }

        return 0;
    }

    /**
     * 从条件规则中提取阶梯最小值
     */
    private int extractMinValue(WarehousePriceCardImportDTO dto) {
        String rule = getStorageAgeRule(dto);
        if (StringUtils.isBlank(rule)) {
            return 0;
        }

        // 双边范围：0<库龄≤30 → 0
        Pattern doublePattern = Pattern.compile("([0-9]+)\\s*[<＜]\\s*[^0-9]+\\s*[<＜≤]\\s*[0-9]+");
        Matcher matcher = doublePattern.matcher(rule);
        if (matcher.find()) {
            return Integer.parseInt(matcher.group(1));
        }

        // 大于：库龄>180 → 180
        Pattern gtPattern = Pattern.compile("[>＞]\\s*([0-9]+)");
        matcher = gtPattern.matcher(rule);
        if (matcher.find()) {
            return Integer.parseInt(matcher.group(1));
        }

        return 0;
    }

    /**
     * 获取库龄相关的条件规则
     */
    private String getStorageAgeRule(WarehousePriceCardImportDTO dto) {
        if (StorageAgeUnitEnum.isStorageAgeParam(dto.getBillingCondition1Code())) {
            return dto.getConditionRule1();
        } else if (StorageAgeUnitEnum.isStorageAgeParam(dto.getBillingCondition2Code())) {
            return dto.getConditionRule2();
        } else if (StorageAgeUnitEnum.isStorageAgeParam(dto.getBillingCondition3Code())) {
            return dto.getConditionRule3();
        }
        return null;
    }

    /**
     * 从计费单位中提取体积转换系数
     *
     * @param unit 计费单位，如：/立方米·天、/m³·天、/立方英尺·天
     * @return 转换系数（转换为立方厘米）
     */
    public static double extractVolumeConversionFactor(String unit) {
        if (unit == null || unit.isEmpty()) {
            log.warn("计费单位为空，使用默认转换系数1.0");
            return 1.0;
        }
        unit = unit.replaceAll("\\s+", "");
        // 移除开头的"/"和结尾的时间单位（·天、·月）
        String volumePart = unit.replaceAll("\\s+","").replace("/", "")
                .replaceAll("·天$", "")
                .replaceAll("·月$", "");

        // 尝试从枚举中获取体积单位
        VolumeUnitEnum volumeUnit = VolumeUnitEnum.fromSymbol(volumePart);
        if (volumeUnit != null) {
            double factor = volumeUnit.getToCubicCentimeter();
            log.debug("体积单位：{}，转换系数：{}", volumePart, factor);
            return factor;
        }

        log.warn("无法识别体积单位：{}，使用默认转换系数1.0", volumePart);
        return 1.0;
    }

    /**
     * 格式化转换系数
     * 如果是整数，则不带小数点；如果是小数，则保留必要的小数位
     */
    public static String formatFactor(double factor) {
        if (factor == (long) factor) {
            // 是整数，不带小数点
            return String.valueOf((long) factor);
        } else {
            // 是小数，去掉尾随的零
            String formatted = String.format("%.4f", factor);
            formatted = formatted.replaceAll("0+$", "").replaceAll("\\.$", "");
            return formatted;
        }
    }


    public static String extractStorageUnit(String text) {
        if (StringUtils.isBlank(text) || !text.contains("库龄")) {
            return text;
        }
        return text
                .replaceAll("\\s+", "")
                .replace("(", "（").replace(")", "）");
    }
}

