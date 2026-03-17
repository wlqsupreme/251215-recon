package org.bsq.tms.fee.modules.pricecard.validator;

import cn.hutool.core.util.StrUtil;
import jakarta.annotation.Resource;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.fee.common.constants.TobImportErrorMessages;
import org.bsq.tms.fee.modules.pricecard.domain.dto.RuleParser;
import org.bsq.tms.fee.modules.pricecard.domain.dto.TobPriceCardImportDTO;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.*;

/**
 * ToB价卡范围校验器
 * 负责校验数量范围的重叠和断层
 */
@Component
@Slf4j
public class TobPriceCardRangeValidator {

    @Resource
    private RuleParser ruleParser;

    /**
     * 校验范围重叠（导入场景）
     */
    public void validateRangeOverlap(List<TobPriceCardImportDTO> dataList) {
        // 按条件分组
        Map<String, List<TobPriceCardImportDTO>> groupedData = groupByCondition(dataList);

        for (Map.Entry<String, List<TobPriceCardImportDTO>> entry : groupedData.entrySet()) {
            List<TobPriceCardImportDTO> group = entry.getValue();
            if (group.size() <= 1) {
                continue;
            }

            // 检查该组内的范围重叠
            checkRangeOverlapInGroup(group);
        }
    }

    /**
     * 按条件分组
     * 分组key: 起始仓FC code + 目的仓FC code + 运输方式 + 发货模式 + 托盘类型
     */
    private Map<String, List<TobPriceCardImportDTO>> groupByCondition(List<TobPriceCardImportDTO> dataList) {
        Map<String, List<TobPriceCardImportDTO>> groupedData = new HashMap<>();

        for (TobPriceCardImportDTO dto : dataList) {
            String groupKey = buildGroupKey(dto);
            groupedData.computeIfAbsent(groupKey, k -> new ArrayList<>()).add(dto);
        }

        return groupedData;
    }

    /**
     * 构建分组key
     */
    private String buildGroupKey(TobPriceCardImportDTO dto) {
        return String.join("|",
                StrUtil.blankToDefault(dto.getOriginFcCode(), ""),
                StrUtil.blankToDefault(dto.getDestFcCode(), ""),
                StrUtil.blankToDefault(dto.getDeliveryModeCode(), ""),
                StrUtil.blankToDefault(dto.getShippingModeCode(), ""),
                StrUtil.blankToDefault(dto.getPalletTypeCode(), "")
        );
    }

    /**
     * 检查组内范围重叠
     */
    private void checkRangeOverlapInGroup(List<TobPriceCardImportDTO> group) {
        List<RangeInfo> ranges = new ArrayList<>();

        // 解析所有范围
        for (TobPriceCardImportDTO dto : group) {
            RangeInfo rangeInfo = parseRangeFromRule(dto.getQuantityRange(), dto);
            if (rangeInfo != null) {
                rangeInfo.setDto(dto);
                rangeInfo.setRowIndex(dto.getRowIndex());
                ranges.add(rangeInfo);
            }
        }

        // 检查两两之间是否有重叠
        for (int i = 0; i < ranges.size(); i++) {
            for (int j = i + 1; j < ranges.size(); j++) {
                RangeInfo range1 = ranges.get(i);
                RangeInfo range2 = ranges.get(j);

                if (isOverlapping(range1, range2)) {
                    // 有重叠，给两行都添加错误信息
                    String errorMsg = String.format(TobImportErrorMessages.QUANTITY_RANGE_OVERLAP,
                            range1.getRowIndex() + "," + range2.getRowIndex());

                    range1.getDto().addError(errorMsg);
                    range2.getDto().addError(errorMsg);

                    log.warn("发现范围重叠：第{}行 和 第{}行", range1.getRowIndex(), range2.getRowIndex());
                }
            }
        }

        // 检查范围断层
        checkRangeGaps(ranges);
    }

    /**
     * 检查范围断层
     */
    private void checkRangeGaps(List<RangeInfo> ranges) {
        if (ranges.isEmpty()) {
            return;
        }

        // 按最小值排序
        ranges.sort(Comparator.comparing(r -> r.getMin() != null ? r.getMin() : BigDecimal.ZERO));

        // 查找断层
        List<String> gaps = new ArrayList<>();

        for (int i = 0; i < ranges.size() - 1; i++) {
            RangeInfo current = ranges.get(i);
            RangeInfo next = ranges.get(i + 1);

            // 检查当前范围的最大值和下一个范围的最小值之间是否有断层
            if (current.getMax() != null && next.getMin() != null) {
                BigDecimal gapStart = current.getMax();
                BigDecimal gapEnd = next.getMin();
                BigDecimal diff = gapEnd.subtract(gapStart);

                // 特殊处理：对于整数范围，如果差值为1且两边都包含边界，认为是连续的
                // 例如：[0, 10] 和 [11, 20] 对于整数来说是连续的
                if (diff.compareTo(BigDecimal.ONE) == 0 && 
                    current.isMaxInclusive() && next.isMinInclusive()) {
                    // 整数连续，不报断层
                    continue;
                }

                // 如果当前范围的maxInclusive=false且下一个范围的minInclusive=false
                // 或者两个范围之间有明显的数值差距
                if ((!current.isMaxInclusive() && !next.isMinInclusive() && gapStart.equals(gapEnd)) ||
                        gapStart.compareTo(gapEnd) < 0) {

                    String gapDesc;
                    if (gapStart.equals(gapEnd)) {
                        gapDesc = String.format("数量等于 %s 的区间", gapStart);
                    } else {
                        gapDesc = String.format("数量大于 %s，小于 %s 的区间", gapStart, gapEnd);
                    }
                    gaps.add(gapDesc);
                }
            }
        }

        // 如果有断层，给该组所有行添加警告信息
        if (!gaps.isEmpty()) {
            String gapMessage = String.format(TobImportErrorMessages.QUANTITY_RANGE_GAP_WARNING,
                    String.join("\n", gaps));

            for (RangeInfo range : ranges) {
                range.getDto().addError(gapMessage);
            }
        }
    }

    /**
     * 判断两个范围是否重叠（优化版）
     * <p>
     * 优化策略：提前处理边界相等的特殊情况，然后使用标准区间相交判断
     */
    private boolean isOverlapping(RangeInfo range1, RangeInfo range2) {
        // 如果任一范围无法解析，不判断重叠
        if (range1 == null || range2 == null) {
            return false;
        }

        BigDecimal min1 = range1.getMin();
        BigDecimal max1 = range1.getMax();
        BigDecimal min2 = range2.getMin();
        BigDecimal max2 = range2.getMax();

        // 处理无界情况
        if (min1 == null) {
            min1 = new BigDecimal(Long.MIN_VALUE);
        }
        if (max1 == null) {
            max1 = new BigDecimal(Long.MAX_VALUE);
        }
        if (min2 == null) {
            min2 = new BigDecimal(Long.MIN_VALUE);
        }
        if (max2 == null) {
            max2 = new BigDecimal(Long.MAX_VALUE);
        }

        // 先检查边界相等的特殊情况
        // 情况1：max1 == min2（区间1的右边界 = 区间2的左边界）
        if (max1.compareTo(min2) == 0) {
            // 只有当两个区间都包含这个边界点时才有交叉
            // 例如：[0, 10] 和 [10, 15] 有交叉（都包含10）
            // 但：[0, 10) 和 (10, 15] 没有交叉（都不包含10）✅
            return range1.isMaxInclusive() && range2.isMinInclusive();
        }

        // 情况2：min1 == max2（区间1的左边界 = 区间2的右边界）
        if (min1.compareTo(max2) == 0) {
            // 只有当两个区间都包含这个边界点时才有交叉
            return range1.isMinInclusive() && range2.isMaxInclusive();
        }

        // 情况3：一般情况，使用标准区间相交判断
        // 两个区间有交集的充要条件：min1 < max2 && max1 > min2
        return min1.compareTo(max2) < 0 && max1.compareTo(min2) > 0;
    }

    /**
     * 从数量范围规则文本中解析范围信息（复用RuleParser）
     * <p>
     * 支持格式：
     * - 双边界：0 < 数量 < 10, 0 <= 数量 <= 10
     * - 单边界：数量 > 5, 数量 >= 5, 数量 < 10, 数量 <= 10
     * - 精确值：数量 = 5
     */
    private RangeInfo parseRangeFromRule(String ruleText, TobPriceCardImportDTO dto) {
        if (StrUtil.isBlank(ruleText)) {
            return null;
        }

        try {
            // 使用RuleParser解析范围文本
            RuleParser.RangeParseResult parseResult = ruleParser.parseRangeTextPublic(ruleText);
            if (parseResult == null) {
                log.warn("RuleParser解析数量范围失败: {}", ruleText);
                return null;
            }

            // 将RuleParser.RangeParseResult转换为RangeInfo
            return convertToRangeInfo(parseResult, dto);

        } catch (Exception e) {
            log.error("解析数量范围失败：{}", ruleText, e);
            return null;
        }
    }

    /**
     * 将RuleParser的解析结果转换为RangeInfo
     * <p>
     * RuleParser返回的operator格式：<=, <, >=, >
     * 注意：RuleParser对双边范围的第一个运算符已经进行了反转
     * <p>
     * 双边范围示例：
     * - "0 <= 数量 < 10" → operator=">=", operator2="<", minValue=0, maxValue=10
     * - "0 < 数量 <= 10" → operator=">", operator2="<=", minValue=0, maxValue=10
     * - "3 <= 数量 < 13" → operator=">=", operator2="<", minValue=3, maxValue=13
     * <p>
     * 单边范围示例：
     * - "数量 < 10" → operator="<", value=10
     * - "数量 >= 5" → operator=">=", value=5
     */
    private RangeInfo convertToRangeInfo(RuleParser.RangeParseResult parseResult, TobPriceCardImportDTO dto) {
        RangeInfo rangeInfo = new RangeInfo();

        if (parseResult.isDoubleRange) {
            // 双边范围：minValue operator x operator2 maxValue
            // 注意：operator 已经被 RuleParser 反转过了
            // 例如：原始 "3 <= 数量 < 13"，解析后 operator=">=", operator2="<"
            BigDecimal min = BigDecimal.valueOf(parseResult.minValue);
            BigDecimal max = BigDecimal.valueOf(parseResult.maxValue);
            
            // 校验：最小值不能大于最大值
            if (min.compareTo(max) > 0) {
                dto.addError(String.format("数量范围无效：最小值(%s)不能大于最大值(%s)", min, max));
                return null;
            }
            
            // 校验：如果最小值等于最大值，两边必须都是闭区间（表示等于该值）
            // 例如：2<=数量<=2 有效（等于2），2<数量<=2、2<=数量<2、2<数量<2 都无效
            boolean minInclusive = ">=".equals(parseResult.operator) || "<=".equals(parseResult.operator) || "=".equals(parseResult.operator);
            boolean maxInclusive = "<=".equals(parseResult.operator2) || "=".equals(parseResult.operator2);
            if (min.compareTo(max) == 0 && !(minInclusive && maxInclusive)) {
                dto.addError(String.format("数量范围无效：当最小值等于最大值(%s)时，两边必须都是闭区间（例如：%s<=数量<=%s）", min, min, max));
                return null;
            }
            
            rangeInfo.setMin(min);
            rangeInfo.setMax(max);
            
            // 左边界包含判断：operator 是 >= 或 <= 时包含边界
            rangeInfo.setMinInclusive(minInclusive);
            // 右边界包含判断：operator2 是 <= 时包含边界
            rangeInfo.setMaxInclusive(maxInclusive);
        } else {
            // 单边范围：x operator value
            if (parseResult.operator.contains("<")) {
                // 数量 < 10 或 数量 <= 10（只有上界）
                rangeInfo.setMin(null);  // 无下界
                rangeInfo.setMax(BigDecimal.valueOf(parseResult.value));
                rangeInfo.setMinInclusive(false);
                rangeInfo.setMaxInclusive("<=".equals(parseResult.operator));
            } else {
                // 数量 > 5 或 数量 >= 5（只有下界）
                rangeInfo.setMin(BigDecimal.valueOf(parseResult.value));
                rangeInfo.setMax(null);  // 无上界
                rangeInfo.setMinInclusive(">=".equals(parseResult.operator));
                rangeInfo.setMaxInclusive(false);
            }
        }

        return rangeInfo;
    }

    /**
     * 范围信息
     */
    @Data
    private static class RangeInfo {
        /**
         * 最小值（null表示无下界）
         */
        private BigDecimal min;

        /**
         * 最大值（null表示无上界）
         */
        private BigDecimal max;

        /**
         * 最小值是否包含边界
         */
        private boolean minInclusive;

        /**
         * 最大值是否包含边界
         */
        private boolean maxInclusive;

        /**
         * 关联的DTO
         */
        private TobPriceCardImportDTO dto;

        /**
         * 行号
         */
        private Integer rowIndex;
    }
}

