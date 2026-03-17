package org.bsq.tms.fee.modules.pricecard.validator;

import cn.hutool.core.collection.CollUtil;
import jakarta.annotation.Resource;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.bsq.tms.fee.common.constants.ImportErrorMessages;
import org.bsq.tms.fee.modules.pricecard.domain.dto.RuleParser;
import org.bsq.tms.fee.modules.pricecard.domain.dto.WarehousePriceCardImportDTO;
import org.bsq.tms.fee.modules.pricecard.domain.dto.WarehousePriceCardItemBatchEditParam;
import org.bsq.tms.fee.modules.pricecard.domain.entity.PriceCardConditionDict;
import org.bsq.tms.fee.common.enums.FeeCategoryEnum;
import org.bsq.tms.fee.modules.pricecard.service.IPriceCardConditionDictService;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 区间交叉校验器
 * 用于检测相同条件下的数值区间是否有重叠交叉
 */
@Component
@Slf4j
public class RangeOverlapValidator {

    @Resource
    private IPriceCardConditionDictService priceCardConditionDictService;

    @Resource
    private RuleParser ruleParser;

    /**
     * 校验数据中是否存在区间交叉（导入接口使用）
     *
     * @param dataList 待校验的数据列表
     */
    public void validateRangeOverlap(List<WarehousePriceCardImportDTO> dataList) {
        if (CollUtil.isEmpty(dataList)) {
            return;
        }

        // 1. 按照分组键分组
        Map<String, List<WarehousePriceCardImportDTO>> groups = groupByConditionKey(dataList);
        log.debug("区间交叉校验分组结果：共 {} 组", groups.size());

        // 2. 对每组数据检查区间是否有交叉
        for (Map.Entry<String, List<WarehousePriceCardImportDTO>> entry : groups.entrySet()) {
            List<WarehousePriceCardImportDTO> group = entry.getValue();
            log.debug("分组键：{}，数据条数：{}", entry.getKey(), group.size());

            checkRangeOverlapInGroup(group);
        }
    }

    /**
     * 校验批量编辑数据中是否存在区间交叉
     *
     * @param items 批量编辑的费用项列表
     * @return 错误信息列表（key为索引，value为错误信息）
     */
    public Map<Integer, List<String>> validateRangeOverlapForBatchEdit(
            List<WarehousePriceCardItemBatchEditParam.WarehousePriceCardItemParam> items) {

        Map<Integer, List<String>> errors = new HashMap<>();

        if (CollUtil.isEmpty(items)) {
            return errors;
        }

        // 转换为 WarehousePriceCardImportDTO 格式进行校验
        List<WarehousePriceCardImportDTO> dataList = convertBatchEditToImportDTO(items);

        // 1. 按照分组键分组
        Map<String, List<WarehousePriceCardImportDTO>> groups = groupByConditionKey(dataList);

        // 2. 对每组数据检查区间是否有交叉
        for (Map.Entry<String, List<WarehousePriceCardImportDTO>> entry : groups.entrySet()) {
            List<WarehousePriceCardImportDTO> group = entry.getValue();
            checkRangeOverlapInGroup(group);
        }

        // 3. 收集错误信息（通过rowIndex找到对应的item索引）
        for (int i = 0; i < dataList.size(); i++) {
            WarehousePriceCardImportDTO dto = dataList.get(i);
            if (dto.hasErrors()) {
                errors.put(i, dto.getErrors());
            }
        }

        return errors;
    }

    /**
     * 将批量编辑参数转换为导入DTO（用于复用校验逻辑）
     */
    private List<WarehousePriceCardImportDTO> convertBatchEditToImportDTO(
            List<WarehousePriceCardItemBatchEditParam.WarehousePriceCardItemParam> items) {

        List<WarehousePriceCardImportDTO> dtoList = new ArrayList<>();

        for (int i = 0; i < items.size(); i++) {
            WarehousePriceCardItemBatchEditParam.WarehousePriceCardItemParam item = items.get(i);
            WarehousePriceCardImportDTO dto = new WarehousePriceCardImportDTO();

            dto.setRowIndex(i + 1);  // 设置行号（从1开始）
            dto.setFeeCategoryCode(item.getFeeCategory());
            dto.setFeeItemCode(item.getFeeItem());
            dto.setInboundAttrCode(item.getInboundAttr());
            dto.setTransportModeCode(item.getTransportMode());
            dto.setInboundModeCode(item.getInboundMode());
            dto.setInventoryTypeCode(item.getInventoryType());
            dto.setDeliveryModeCode(item.getDeliveryMode());
            dto.setOrderAttrCode(item.getOrderAttr());
            dto.setChargedAmount1(item.getChargedAmount1().toString());
            dto.setBillingUnit1(item.getBillingUnit1());

            // 提取计费条件和规则
            if (CollUtil.isNotEmpty(item.getConditions())) {
                for (int j = 0; j < item.getConditions().size() && j < 3; j++) {
                    WarehousePriceCardItemBatchEditParam.WarehousePriceCardItemConditionParam condition =
                            item.getConditions().get(j);

                    if (j == 0) {
                        dto.setBillingCondition1Code(condition.getConditionCode());
                        dto.setConditionRule1(condition.getConditionExpressionName());
                    } else if (j == 1) {
                        dto.setBillingCondition2Code(condition.getConditionCode());
                        dto.setConditionRule2(condition.getConditionExpressionName());
                    } else {
                        dto.setBillingCondition3Code(condition.getConditionCode());
                        dto.setConditionRule3(condition.getConditionExpressionName());
                    }
                }
            }

            dtoList.add(dto);
        }

        return dtoList;
    }

    /**
     * 按照【费项分类、费用项、附加条件、计费条件1、计费条件2】分组
     */
    private Map<String, List<WarehousePriceCardImportDTO>> groupByConditionKey(
            List<WarehousePriceCardImportDTO> dataList) {

        Map<String, List<WarehousePriceCardImportDTO>> groups = new HashMap<>();

        for (WarehousePriceCardImportDTO dto : dataList) {
            String groupKey = buildConditionGroupKey(dto);
            groups.computeIfAbsent(groupKey, k -> new ArrayList<>()).add(dto);
        }

        return groups;
    }

    /**
     * 构建条件分组键
     * 键包含：费项分类 + 费用项 + 附加条件(根据费项分类不同而不同) + 计费条件1 + 计费条件2
     */
    private String buildConditionGroupKey(WarehousePriceCardImportDTO dto) {
        StringBuilder key = new StringBuilder();

        // 1. 基础字段
        key.append(nullToEmpty(dto.getFeeCategoryCode())).append("|");
        key.append(nullToEmpty(dto.getFeeItemCode())).append("|");

        // 2. 根据费项分类添加附加条件
        FeeCategoryEnum feeCategory = FeeCategoryEnum.fromCode(dto.getFeeCategoryCode());
        if (feeCategory != null) {
            switch (feeCategory) {
                case INBOUND -> {
                    // 入库费：国际运输方式 + 入库属性 + 入库方式
                    key.append(nullToEmpty(dto.getTransportModeCode())).append("|");
                    key.append(nullToEmpty(dto.getInboundAttrCode())).append("|");
                    key.append(nullToEmpty(dto.getInboundModeCode())).append("|");
                }
                case STORAGE -> {
                    // 仓租费：入库属性 + 库存类型
                    key.append(nullToEmpty(dto.getInboundAttrCode())).append("|");
                    key.append(nullToEmpty(dto.getInventoryTypeCode())).append("|");
                }
                case OUTBOUND -> {
                    // 出库费：派送方式 + 订单属性
                    key.append(nullToEmpty(dto.getDeliveryModeCode())).append("|");
                    key.append(nullToEmpty(dto.getOrderAttrCode())).append("|");
                }
                case VAS_FEE -> // 增getValue服务费：订单属性
                        key.append(nullToEmpty(dto.getOrderAttrCode())).append("|");
            }
        }

        // 3. 计费条件1和2
        key.append(nullToEmpty(dto.getBillingCondition1Code())).append("|");
        key.append(nullToEmpty(dto.getBillingUnit1())).append("|");
        key.append(nullToEmpty(dto.getBillingCondition2Code()));


        String result = key.toString();
        log.debug("第 {} 行分组键：{}", dto.getRowIndex(), result);
        return result;
    }

    /**
     * 检查同一组内的区间是否有交叉和断层
     */
    private void checkRangeOverlapInGroup(List<WarehousePriceCardImportDTO> group) {
        // 1. 先按固定值条件分组（如柜型、托盘类型等）
        Map<String, List<DataWithRange>> fixedValueGroups = groupByFixedValues(group);
        log.debug("固定值分组结果：共 {} 个子组", fixedValueGroups.size());

        // 2. 对每个固定值组检查区间是否有交叉和断层
        for (Map.Entry<String, List<DataWithRange>> entry : fixedValueGroups.entrySet()) {
            List<DataWithRange> dataWithRanges = entry.getValue();
            log.debug("固定值键：{}，数据条数：{}", entry.getKey(), dataWithRanges.size());
            
            if (dataWithRanges.size() <= 1) {
                continue;
            }

            // 检查区间是否有交叉
            findOverlappingRanges(dataWithRanges);

            // 检查范围断层
            checkRangeGaps(dataWithRanges);
        }
    }

    /**
     * 按固定值条件分组
     * 固定值条件包括：ENUM、BOOLEAN 类型的条件
     */
    private Map<String, List<DataWithRange>> groupByFixedValues(List<WarehousePriceCardImportDTO> group) {
        Map<String, List<DataWithRange>> fixedValueGroups = new HashMap<>();

        for (WarehousePriceCardImportDTO dto : group) {
            // 提取固定值条件的值（枚举、布尔类型）
            String fixedValueKey = buildFixedValueKey(dto);

            // 解析区间条件
            DataWithRange dataWithRange = new DataWithRange();
            dataWithRange.setDto(dto);
            dataWithRange.setFixedValueKey(fixedValueKey);

            // 解析条件规则1的区间
            RangeInfo range1 = parseRangeFromRule(dto.getConditionRule1(), dto.getBillingCondition1Code(), dto);
            dataWithRange.setRange1(range1);

            // 解析条件规则2的区间
            RangeInfo range2 = parseRangeFromRule(dto.getConditionRule2(), dto.getBillingCondition2Code(), dto);
            dataWithRange.setRange2(range2);

            if (StringUtils.isNotBlank(dto.getBillingCondition1Code()) && StringUtils.isNotBlank(dto.getBillingCondition2Code())) {
                continue;
            }

            fixedValueGroups.computeIfAbsent(fixedValueKey, k -> new ArrayList<>()).add(dataWithRange);
        }

        return fixedValueGroups;
    }

    /**
     * 构建固定值键
     * 包括：枚举类型、布尔类型的条件值
     */
    private String buildFixedValueKey(WarehousePriceCardImportDTO dto) {
        StringBuilder key = new StringBuilder();

        // 条件1
        if (StringUtils.isNotBlank(dto.getBillingCondition1Code())) {
            PriceCardConditionDict dict1 = getConditionDict(dto.getBillingCondition1Code());
            if (dict1 != null && isFixedValueType(dict1.getConditionType())) {
                key.append(nullToEmpty(dto.getConditionRule1())).append("|");
            }
        }

        // 条件2
        if (StringUtils.isNotBlank(dto.getBillingCondition2Code())) {
            PriceCardConditionDict dict2 = getConditionDict(dto.getBillingCondition2Code());
            if (dict2 != null && isFixedValueType(dict2.getConditionType())) {
                key.append(nullToEmpty(dto.getConditionRule2())).append("|");
            }
        }

        // 条件3
        if (StringUtils.isNotBlank(dto.getBillingCondition3Code())) {
            PriceCardConditionDict dict3 = getConditionDict(dto.getBillingCondition3Code());
            if (dict3 != null && isFixedValueType(dict3.getConditionType())) {
                key.append(nullToEmpty(dto.getConditionRule3()));
            }
        }

        return key.toString();
    }

    /**
     * 判断是否为固定值类型（ENUM、BOOLEAN）
     */
    private boolean isFixedValueType(String conditionType) {
        return "ENUM".equals(conditionType) || "BOOLEAN".equals(conditionType);
    }

    /**
     * 查找区间交叉的数据
     */
    private void findOverlappingRanges(List<DataWithRange> dataWithRanges) {
        int size = dataWithRanges.size();

        for (int i = 0; i < size; i++) {
            for (int j = i + 1; j < size; j++) {
                DataWithRange data1 = dataWithRanges.get(i);
                DataWithRange data2 = dataWithRanges.get(j);

                // 检查区间1是否有交叉
                boolean range1NotNull = data1.getRange1() != null && data2.getRange1() != null;
                if (range1NotNull && isRangeOverlap(data1.getRange1(), data2.getRange1())) {
                    addOverlapError(data1.getDto(), data2.getDto(), "条件规则1");
                    continue;
                }

                // 检查区间2是否有交叉
                boolean range2NotNull = data1.getRange2() != null && data2.getRange2() != null;
                if (range2NotNull && isRangeOverlap(data1.getRange2(), data2.getRange2())) {
                    addOverlapError(data1.getDto(), data2.getDto(), "条件规则2");
                }
            }
        }
    }

    /**
     * 检查范围断层
     * 检查条件规则1和条件规则2的范围是否连续，如果有断层则添加警告
     */
    private void checkRangeGaps(List<DataWithRange> dataWithRanges) {
        // 收集所有有效的条件规则1范围（创建可变列表）
        List<RangeInfo> range1List = dataWithRanges.stream()
                .map(DataWithRange::getRange1)
                .filter(Objects::nonNull)
                .collect(Collectors.toCollection(ArrayList::new));

        // 检查条件规则1的断层
        if (!range1List.isEmpty()) {
            checkRangeGapsForCondition(range1List, "条件规则1");
        }

        // 收集所有有效的条件规则2范围（创建可变列表）
        List<RangeInfo> range2List = dataWithRanges.stream()
                .map(DataWithRange::getRange2)
                .filter(Objects::nonNull)
                .collect(Collectors.toCollection(ArrayList::new));

        // 检查条件规则2的断层
        if (!range2List.isEmpty()) {
            checkRangeGapsForCondition(range2List, "条件规则2");
        }
    }

    /**
     * 检查特定条件的范围断层
     */
    private void checkRangeGapsForCondition(List<RangeInfo> ranges, String conditionName) {
        if (ranges.isEmpty()) {
            return;
        }

        // 按最小值排序
        ranges.sort(Comparator.comparing(r -> r.getMin() != null ? r.getMin() : BigDecimal.valueOf(Long.MIN_VALUE)));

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
                    current.isIncludeMax() && next.isIncludeMin()) {
                    // 整数连续，不报断层
                    continue;
                }

                // 如果当前范围的includeMax=false且下一个范围的includeMin=false
                // 或者两个范围之间有明显的数值差距
                if ((!current.isIncludeMax() && !next.isIncludeMin() && gapStart.equals(gapEnd)) ||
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
            String gapMessage = String.format(ImportErrorMessages.RANGE_GAP_WARNING,
                    String.join("\n", gaps));

            for (RangeInfo range : ranges) {
                if (range.getDto() != null) {
                    range.getDto().addError(gapMessage);
                }
            }

            log.warn("发现{}断层：{}", conditionName, String.join(", ", gaps));
        }
    }

    /**
     * 判断两个区间是否有交叉
     * <p>
     * 区间表示：
     * - range1: [min1, max1] 或 (min1, max1) 或 [min1, max1) 或 (min1, max1]
     * - range2: [min2, max2] 或 (min2, max2) 或 [min2, max2) 或 (min2, max2]
     * <p>
     * 交叉判断：
     * 1. 如果两个区间的值域有重叠部分，则认为有交叉
     * 2. 如果边界值相同，需要检查是否都包含该边界（开区间vs闭区间）
     */
    private boolean isRangeOverlap(RangeInfo range1, RangeInfo range2) {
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
            // 但：[0, 10) 和 (10, 15] 没有交叉（都不包含10）
            // 且：[0, 10] 和 (10, 15] 没有交叉（只有一个包含10）
            return range1.isIncludeMax() && range2.isIncludeMin();
        }

        // 情况2：min1 == max2（区间1的左边界 = 区间2的右边界）
        if (min1.compareTo(max2) == 0) {
            // 只有当两个区间都包含这个边界点时才有交叉
            return range1.isIncludeMin() && range2.isIncludeMax();
        }

        // 情况3：一般情况，使用标准区间相交判断
        // 两个区间有交集的充要条件：min1 < max2 && max1 > min2
        return min1.compareTo(max2) < 0 && max1.compareTo(min2) > 0;
    }

    /**
     * 添加区间交叉错误
     */
    private void addOverlapError(WarehousePriceCardImportDTO dto1, WarehousePriceCardImportDTO dto2, String ruleName) {
        String errorMsg = String.format(ImportErrorMessages.RANGE_OVERLAP, dto1.getRowIndex(), dto2.getRowIndex(), ruleName);

        dto1.addError(errorMsg);
        dto2.addError(errorMsg);

        log.warn("发现区间交叉：{}", errorMsg);
    }

    /**
     * 从条件规则文本中解析区间信息（复用RuleParser的解析逻辑）
     * 支持格式：
     * - 双边界：0 < 重量 < 34, 9 < 重量 ≤ 14, 0 ≤ 重量 < 34, 0 ≤ 重量 ≤ 34, 0 <= 重量 <= 34
     * - 单边界：重量 > 20, 重量 ≥ 5, 重量 < 100, 重量 ≤ 50, 重量 >= 5, 重量 <= 100
     */
    private RangeInfo parseRangeFromRule(String ruleText, String conditionCode, WarehousePriceCardImportDTO dto) {
        if (StringUtils.isBlank(ruleText) || StringUtils.isBlank(conditionCode)) {
            return null;
        }

        // 获取条件配置
        PriceCardConditionDict dict = getConditionDict(conditionCode);
        if (Objects.isNull(dict) || !"RANGE".equals(dict.getConditionType())) {
            return null;  // 只处理 RANGE 类型
        }

        // 使用RuleParser解析范围文本
        RuleParser.RangeParseResult parseResult = ruleParser.parseRangeTextPublic(ruleText);
        if (parseResult == null) {
            log.warn("RuleParser解析范围失败: {}", ruleText);
            return null;
        }

        // 将RuleParser.RangeParseResult转换为RangeInfo
        return convertToRangeInfo(parseResult, dto);
    }

    /**
     * 将RuleParser的解析结果转换为RangeInfo
     * <p>
     * RuleParser返回的operator格式：<=, <, >=, >
     * 注意：RuleParser对双边范围的第一个运算符已经进行了反转
     * <p>
     * 双边范围示例：
     * - "0 <= x < 10" → operator=">=", operator2="<", minValue=0, maxValue=10
     * - "0 < x <= 10" → operator=">", operator2="<=", minValue=0, maxValue=10
     * - "3 <= x < 13" → operator=">=", operator2="<", minValue=3, maxValue=13
     * <p>
     * 单边范围示例：
     * - "x < 10" → operator="<", value=10
     * - "x >= 5" → operator=">=", value=5
     */
    private RangeInfo convertToRangeInfo(RuleParser.RangeParseResult parseResult, WarehousePriceCardImportDTO dto) {
        RangeInfo rangeInfo = new RangeInfo();
        rangeInfo.setDto(dto);  // 关联数据对象

        if (StringUtils.isNotBlank(parseResult.operator2)) {
            // 双边范围：minValue operator x operator2 maxValue
            // 注意：operator 已经被 RuleParser 反转过了
            // 例如：原始 "3 <= x < 13"，解析后 operator=">=", operator2="<"
            BigDecimal min = BigDecimal.valueOf(parseResult.minValue);
            BigDecimal max = BigDecimal.valueOf(parseResult.maxValue);
            
            // 校验：最小值不能大于最大值
            if (min.compareTo(max) > 0) {
                dto.addError(String.format("条件规则无效：最小值(%s)不能大于最大值(%s)", min, max));
                return null;
            }
            
            // 校验：如果最小值等于最大值，两边必须都是闭区间（表示等于该值）
            // 例如：2<=x<=2 有效（等于2），2<x<=2、2<=x<2、2<x<2 都无效
            boolean includeMin = ">=".equals(parseResult.operator) || "<=".equals(parseResult.operator);
            boolean includeMax = "<=".equals(parseResult.operator2);
            if (min.compareTo(max) == 0 && !(includeMin && includeMax)) {
                dto.addError(String.format("条件规则无效：当最小值等于最大值(%s)时，两边必须都是闭区间（例如：%s<=数值<=%s）", min, min, max));
                return null;
            }
            
            rangeInfo.setMin(min);
            rangeInfo.setMax(max);
            
            // 左边界包含判断：operator 是 >= 或 <= 时包含边界
            rangeInfo.setIncludeMin(includeMin);
            // 右边界包含判断：operator2 是 <= 时包含边界
            rangeInfo.setIncludeMax(includeMax);
        } else {
            // 单边范围：x operator value
            if (parseResult.operator.contains("<")) {
                // x < 10 或 x <= 10（只有上界）
                rangeInfo.setMin(null);  // 无下界
                rangeInfo.setMax(BigDecimal.valueOf(parseResult.value));
                rangeInfo.setIncludeMin(false);
                rangeInfo.setIncludeMax("<=".equals(parseResult.operator));
            } else {
                // x > 5 或 x >= 5（只有下界）
                rangeInfo.setMin(BigDecimal.valueOf(parseResult.value));
                rangeInfo.setMax(null);  // 无上界
                rangeInfo.setIncludeMin(">=".equals(parseResult.operator));
                rangeInfo.setIncludeMax(false);
            }
        }

        return rangeInfo;
    }

    /**
     * 获取条件字典配置
     */
    private PriceCardConditionDict getConditionDict(String conditionCode) {
        return priceCardConditionDictService.lambdaQuery()
                .eq(PriceCardConditionDict::getConditionCode, conditionCode)
                .eq(PriceCardConditionDict::getEnabled, 1)
                .one();
    }

    /**
     * null转空字符串
     */
    private String nullToEmpty(String str) {
        return str == null ? "" : str.trim();
    }

    /**
     * 数据和区间信息的包装类
     */
    @Data
    private static class DataWithRange {
        private WarehousePriceCardImportDTO dto;
        private String fixedValueKey;
        private RangeInfo range1;
        private RangeInfo range2;
        private RangeInfo range3;
    }

    /**
     * 区间信息
     */
    @Data
    private static class RangeInfo {
        private BigDecimal min;
        private BigDecimal max;
        private boolean includeMin;  // 是否包含最小值（闭区间）
        private boolean includeMax;  // 是否包含最大值（闭区间）
        private WarehousePriceCardImportDTO dto;  // 关联的数据对象（用于添加错误信息）
    }
}

