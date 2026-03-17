package org.bsq.tms.fee.modules.pricecard.builder;

import cn.hutool.core.collection.CollectionUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.bsq.tms.fee.common.constants.PriceCardConstants;
import org.bsq.tms.fee.common.enums.BillingUnitEnum;
import org.bsq.tms.fee.common.enums.StorageAgeUnitEnum;
import org.bsq.tms.fee.common.enums.WeightUnitEnum;
import org.bsq.tms.fee.modules.pricecard.domain.dto.ConditionRuleResult;
import org.bsq.tms.fee.modules.pricecard.domain.dto.WarehousePriceCardImportDTO;
import org.bsq.tms.fee.modules.storage.processor.StorageAgeProcessor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/**
 * 表达式构建器
 * 负责生成warehouse_price_card_item的calculation_expression字段
 */
@Component
@Slf4j
public class ExpressionBuilder {

    /**
     * 构建收费表达式（主入口）
     *
     * @param dto        导入数据对象
     * @param conditions 解析后的条件规则列表
     * @return 收费表达式
     */
    public String build(WarehousePriceCardImportDTO dto, List<ConditionRuleResult> conditions) {
        log.debug("开始构建表达式 - 费项分类: {}, 费用项: {}, 单位1: {}, 金额1: {}",
                dto.getFeeCategoryCode(), dto.getFeeItemCode(), dto.getBillingUnit1(), dto.getChargedAmount1());

        // 1. 判断场景
        if (isStorageAgeItem(dto)) {
            // 库龄阶梯费（由StorageAgeProcessor统一处理）
            log.debug("识别为库龄阶梯费，返回null");
            return null;
        }

        // 2. 检查费用类型，需要特殊处理
        String expression;
        if (hasExcessKeyword(conditions, dto)) {
            // 超额费
            log.debug("识别为超额费，使用buildExcessExpression");
            expression = buildExcessExpression(dto, conditions);
        } else {
            // 普通费用
            log.debug("识别为普通费用，使用buildNormalExpression");
            expression = buildNormalExpression(dto);
        }

        return expression;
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
     * 判断是否包含"超出"关键字
     */
    private boolean hasExcessKeyword(List<ConditionRuleResult> conditions, WarehousePriceCardImportDTO dto) {
        boolean excess = (StringUtils.isNotBlank(dto.getConditionRule1()) && dto.getConditionRule1().contains(PriceCardConstants.EXCEED)) ||
                (StringUtils.isNotBlank(dto.getConditionRule2()) && dto.getConditionRule2().contains(PriceCardConstants.EXCEED)) ||
                (StringUtils.isNotBlank(dto.getConditionRule3()) && dto.getConditionRule3().contains(PriceCardConstants.EXCEED));
        for (ConditionRuleResult condition : conditions) {
            if (condition != null && condition.getParams() != null &&
                    condition.getParams().containsKey("operator") &&
                    ">".equals(condition.getParams().get("operator")) && excess) {
                return true;
            }
        }
        return false;
    }

    /**
     * 构建普通费用表达式
     * <p>
     * 格式：param1 * amount1 [+ param2 * amount2]
     * 示例：containerCount * 20
     * pcsCount * 1 + skuKinds * 0.4
     */
    private String buildNormalExpression(WarehousePriceCardImportDTO dto) {
        log.debug("构建普通表达式 - 单位1: {}, 金额1: {}", dto.getBillingUnit1(), dto.getChargedAmount1());

        StringBuilder expr = new StringBuilder();

        // 获取单位1对应的参数
        String param1 = getParameterByUnit(dto.getBillingUnit1());
        if (hasSheetUnit(dto)) {
            param1 = resolveSheetParameter(dto);
        }
        log.debug("单位1对应参数: {}", param1);

        if (new BigDecimal(dto.getChargedAmount1()).compareTo(BigDecimal.ZERO) == 0) {
            expr.append("0");
        } else {
            expr.append(param1).append(" * ").append(dto.getChargedAmount1());
        }

        log.debug("基础表达式: {}", expr);

        BillingUnitEnum billingUnit = BillingUnitEnum.fromUnit(dto.getBillingUnit1());
        if (Objects.nonNull(billingUnit)) {
            if (billingUnit.isPalletType() && StringUtils.equals(dto.getBillingCondition1Code(), "selfPickupDays")) {
                expr = new StringBuilder(expr.toString().replace("palletCount", "selfPickupDays"));
                expr.append(" * ").append("palletCount");
            }
            if (billingUnit.isBoxVolumeType()) {
                // 体积类：volume / 体积转换系数
                double volumeFactor = StorageAgeProcessor.extractVolumeConversionFactor(billingUnit.getUnit());
                expr.append(" /").append(StorageAgeProcessor.formatFactor(volumeFactor));
            }
            if (billingUnit.equals(BillingUnitEnum.LB) || billingUnit.equals(BillingUnitEnum.LB_SKU)) {
                // 重量类：weight / 重量转换系数
                expr.append(" / ").append(WeightUnitEnum.LB.getToKgRate());
            }
        }
        if (BillingUnitEnum.BY_100_BOX.getUnit().equals(dto.getBillingUnit1())) {
            expr = new StringBuilder();
            // 100箱的100个单位需要使用ceilTo函数进行向上取整
            expr.append("ceilTo(").append(param1).append(" / 100")
                    .append(") * ").append(dto.getChargedAmount1());
        }
        // 如果有单位2
        if (StringUtils.isNotBlank(dto.getChargedAmount2())) {
            String param2 = getParameterByUnit(dto.getBillingUnit2());
            expr.append(" + ").append(param2).append(" * ").append(dto.getChargedAmount2());
        }

        BillingUnitEnum billingUnit2 = BillingUnitEnum.fromUnit(dto.getBillingUnit2());
        if (Objects.nonNull(billingUnit2)) {
            if (billingUnit2.isPalletType() && StringUtils.equals(dto.getBillingCondition2Code(), "selfPickupDays")) {
                expr = new StringBuilder(expr.toString().replace("palletCount", "selfPickupDays"));
                expr.append(" * ").append("palletCount");
            }
            if (billingUnit2.isBoxVolumeType()) {
                // 体积类：volume / 体积转换系数
                double volumeFactor = StorageAgeProcessor.extractVolumeConversionFactor(billingUnit2.getUnit());
                expr.append(" /").append(StorageAgeProcessor.formatFactor(volumeFactor));
            }
            if (billingUnit2.equals(BillingUnitEnum.LB) || billingUnit2.equals(BillingUnitEnum.LB_SKU)) {
                // 重量类：weight / 重量转换系数
                expr.append(" / ").append(WeightUnitEnum.LB.getToKgRate());
            }
        }

        return expr.toString();
    }

    /**
     * 构建超额费表达式
     * <p>
     * 格式：param1 * amount1 + (param2 - threshold) * amount2
     * 示例：containerCount * 20 + (boxCount - 500) * 0.3
     */
    private String buildExcessExpression(WarehousePriceCardImportDTO dto, List<ConditionRuleResult> conditions) {
        StringBuilder expr = new StringBuilder();
        if (CollectionUtil.isEmpty(conditions)) {
            return expr.toString();
        }

        BillingUnitEnum billingUnit = BillingUnitEnum.fromUnit(dto.getBillingUnit1());
        if (Objects.isNull(billingUnit)) {
            return expr.toString();
        }

        String param1 = getParameterByUnit(dto.getBillingUnit1());
        if (hasSheetUnit(dto)) {
            param1 = resolveSheetParameter(dto);
        }

        // 找到"超出"条件，提取阈值
        ConditionRuleResult excessCondition = findExcessCondition(conditions);

        if (StringUtils.isNotBlank(dto.getChargedAmount2())) {
            // 基础部分
            expr.append(param1).append(" * ").append(dto.getChargedAmount1());
            // 超额部分
            if (excessCondition != null && excessCondition.getParams().containsKey("value")) {
                String threshold = String.valueOf(excessCondition.getParams().get("value"));


                BillingUnitEnum billingUni2 = BillingUnitEnum.fromUnit(dto.getBillingUnit2());
                if (Objects.isNull(billingUni2)) {
                    return expr.toString();
                }

                String param2 = getParameterByUnit(billingUni2.getUnit());
                List<String> units = Arrays.asList(BillingUnitEnum.KG.getUnit(), BillingUnitEnum.LB.getUnit());
                List<String> skuUnits = Arrays.asList(BillingUnitEnum.KG_SKU.getUnit(), BillingUnitEnum.LB_SKU.getUnit());

                if (billingUni2.equals(BillingUnitEnum.LB) || billingUni2.equals(BillingUnitEnum.LB_SKU)) {
                    // 重量类：weight / 重量转换系数
                    threshold = threshold + " * " + WeightUnitEnum.LB.getToKgRate();
                }

                // 重量的单位需要使用ceilTo函数进行向上取整
                if (units.contains(billingUni2.getUnit())) {
                    expr.append(" + ceilTo(").append(param2).append(" - ").append(threshold)
                            .append(") * ").append(dto.getChargedAmount2());
                } else if (skuUnits.contains(billingUni2.getUnit()) && StringUtils.equals(billingUnit.getUnit(), BillingUnitEnum.PCS_SKU.getUnit())) {
                    expr.append(" + ceilTo(").append(param2).append(" - ").append(threshold)
                            .append(") * ").append(dto.getChargedAmount2()).append(" * ").append(BillingUnitEnum.PCS_SKU.getParams());
                } else if (BillingUnitEnum.BY_100_BOX.getUnit().equals(billingUni2.getUnit())) {
                    // 100箱的100个单位需要使用ceilTo函数进行向上取整
                    expr.append(" + ceilTo((").append(param2).append(" - ").append(threshold).append(") / 100")
                            .append(") * ").append(dto.getChargedAmount2());
                } else {
                    expr.append(" + (").append(param2).append(" - ").append(threshold)
                            .append(") * ").append(dto.getChargedAmount2());
                }

                if (billingUni2.isPalletType() && StringUtils.equals(dto.getBillingCondition1Code(), "selfPickupDays")) {
                    expr = new StringBuilder(expr.toString().replace("palletCount", "selfPickupDays"));
                    expr.append(" * ").append("palletCount");
                }

                if (billingUni2.isBoxVolumeType()) {
                    // 体积类：volume / 体积转换系数
                    double volumeFactor = StorageAgeProcessor.extractVolumeConversionFactor(billingUnit.getUnit());
                    expr.append(" /").append(StorageAgeProcessor.formatFactor(volumeFactor));
                }
                if (billingUni2.equals(BillingUnitEnum.LB) || billingUni2.equals(BillingUnitEnum.LB_SKU)) {
                    // 重量类：weight / 重量转换系数
                    expr.append(" / ").append(WeightUnitEnum.LB.getToKgRate());
                }
            }
        } else {
            if (excessCondition != null && excessCondition.getParams().containsKey("value")) {
                Object threshold = excessCondition.getParams().get("value");
                if (Objects.nonNull(excessCondition.getParams().get("standardValue"))) {
                    threshold = excessCondition.getParams().get("standardValue");
                }
                expr.append("(").append(param1).append(" - ").append(threshold)
                        .append(")").append(" * ").append(dto.getChargedAmount1());

                if (billingUnit.equals(BillingUnitEnum.LB) || billingUnit.equals(BillingUnitEnum.LB_SKU)) {
                    // 重量类：weight * 重量转换系数
                    expr.append(" / ").append(WeightUnitEnum.LB.getToKgRate());
                }

                if (BillingUnitEnum.BY_100_BOX.getUnit().equals(dto.getBillingUnit1())) {
                    expr = new StringBuilder();
                    // 100箱的100个单位需要使用ceilTo函数进行向上取整
                    expr.append("ceilTo((").append(param1).append(" - ").append(threshold).append(") / 100")
                            .append(") * ").append(dto.getChargedAmount1());
                }

            }
            if (billingUnit.isPalletType() && StringUtils.equals(dto.getBillingCondition1Code(), "selfPickupDays")) {
                expr = new StringBuilder(expr.toString().replace("palletCount", "selfPickupDays"));
                expr.append(" * ").append("palletCount");
            }

            if (billingUnit.isBoxVolumeType()) {
                expr = new StringBuilder();
                expr.append(param1).append(" * ").append(dto.getChargedAmount1());
                // 体积类：volume / 体积转换系数
                double volumeFactor = StorageAgeProcessor.extractVolumeConversionFactor(billingUnit.getUnit());
                expr.append(" /").append(StorageAgeProcessor.formatFactor(volumeFactor));
            }
        }

        return expr.toString();
    }

    /**
     * 找到超额条件
     */
    private ConditionRuleResult findExcessCondition(List<ConditionRuleResult> conditions) {
        for (ConditionRuleResult condition : conditions) {
            if (Objects.isNull(condition)) {
                continue;
            }
            if (CollectionUtil.isNotEmpty(condition.getParams()) && condition.getParams().containsKey("operator") &&
                    ">".equals(condition.getParams().get("operator")) &&
                    condition.getParams().containsKey("value")) {
                return condition;
            }
        }
        return null;
    }

    /**
     * 根据单位获取参数名
     *
     * @param unit 单位（如：/柜、/箱、/PCS）
     * @return 参数名（如：containerCount、boxCount、pcsCount）
     */
    private String getParameterByUnit(String unit) {
        if (StringUtils.isBlank(unit)) {
            return "0";
        }

        BillingUnitEnum billingUnit = BillingUnitEnum.fromUnit(unit);
        if (billingUnit == null) {
            log.warn("未找到单位映射: {}", unit);
            return "0";
        }

        return billingUnit.getParameterName();
    }

    /**
     * 判断是否包含 /张 单位
     */
    private boolean hasSheetUnit(WarehousePriceCardImportDTO dto) {
        return "/张".equals(dto.getBillingUnit1()) || "/张".equals(dto.getBillingUnit2());
    }

    /**
     * 构建 /张 单位的表达式
     * 根据计费条件动态替换 sheetCount
     */
    private String buildSheetExpression(WarehousePriceCardImportDTO dto, List<ConditionRuleResult> conditions) {
        // 1. 从计费条件中找到对应的参数
        String sheetParam = resolveSheetParameter(dto);

        // 2. 如果没有找到对应的计费条件，返回空字符串
        if (sheetParam == null) {
            log.warn("单位为/张，但未找到对应的计费条件（箱唛数/托唛数/更换标签数/SKU标签数/透明标签数），返回空表达式");
            return "";
        }

        // 3. 构建表达式，将 sheetCount 替换为实际参数
        StringBuilder expr = new StringBuilder();

        // 处理单位1
        if ("/张".equals(dto.getBillingUnit1())) {
            expr.append(sheetParam).append(" * ").append(dto.getChargedAmount1());
        } else {
            String param1 = getParameterByUnit(dto.getBillingUnit1());
            expr.append(param1).append(" * ").append(dto.getChargedAmount1());
        }

        // 处理单位2
        if (StringUtils.isNotBlank(dto.getChargedAmount2())) {
            if (hasExcessKeyword(conditions, dto)) {
                // 超额费逻辑
                ConditionRuleResult excessCondition = findExcessCondition(conditions);
                if (excessCondition != null && excessCondition.getParams().containsKey("value")) {
                    Object threshold = excessCondition.getParams().get("value");
                    String param2 = "/张".equals(dto.getBillingUnit2()) ? sheetParam : getParameterByUnit(dto.getBillingUnit2());
                    expr.append(" + (").append(param2).append(" - ").append(threshold)
                            .append(") * ").append(dto.getChargedAmount2());
                }
            } else {
                // 普通费用
                String param2 = "/张".equals(dto.getBillingUnit2()) ? sheetParam : getParameterByUnit(dto.getBillingUnit2());
                expr.append(" + ").append(param2).append(" * ").append(dto.getChargedAmount2());
            }
        }

        return expr.toString();
    }

    /**
     * 解析 /张 单位对应的参数
     * 根据计费条件决定使用哪个参数
     *
     * @param dto 导入数据对象
     * @return 参数名（boxMarkCount/palletMarkCount/changeTagCount/skuTagCount），如果没有找到则返回null
     */
    private String resolveSheetParameter(WarehousePriceCardImportDTO dto) {
        // 检查所有计费条件
        String condition1 = dto.getBillingCondition1Code();
        String condition2 = dto.getBillingCondition2Code();
        String condition3 = dto.getBillingCondition3Code();

        // 箱唛数
        if ("boxMarkCount".equals(condition1) || "boxMarkCount".equals(condition2) || "boxMarkCount".equals(condition3)) {
            log.debug("检测到计费条件：箱唛数，使用参数：boxMarkCount");
            return "boxMarkCount";
        }

        // 托唛数
        if ("palletMarkCount".equals(condition1) || "palletMarkCount".equals(condition2) || "palletMarkCount".equals(condition3)) {
            log.debug("检测到计费条件：托唛数，使用参数：palletMarkCount");
            return "palletMarkCount";
        }

        // 更换标签数
        if ("changeTagCount".equals(condition1) || "changeTagCount".equals(condition2) || "changeTagCount".equals(condition3)) {
            log.debug("检测到计费条件：更换标签数，使用参数：changeTagCount");
            return "changeTagCount";
        }

        // SKU标签数
        if ("skuTagCount".equals(condition1) || "skuTagCount".equals(condition2) || "skuTagCount".equals(condition3)) {
            log.debug("检测到计费条件：SKU标签数，使用参数：skuTagCount");
            return "skuTagCount";
        }

        // 透明标签数
        if ("trnTagCount".equals(condition1) || "trnTagCount".equals(condition2) || "trnTagCount".equals(condition3)) {
            log.debug("检测到计费条件：透明标签数，使用参数：trnTagCount");
            return "trnTagCount";
        }

        // 没有找到对应的计费条件
        log.warn("单位为/张，但未找到对应的计费条件，条件1: {}, 条件2: {}, 条件3: {}",
                condition1, condition2, condition3);
        return "1";
    }
}

