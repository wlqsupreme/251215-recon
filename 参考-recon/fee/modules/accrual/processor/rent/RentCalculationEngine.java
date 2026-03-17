package org.bsq.tms.fee.modules.accrual.processor.rent;

import cn.hutool.core.util.StrUtil;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.bsq.tms.fee.common.enums.AccrualErrorTypeEnum;
import org.bsq.tms.fee.modules.accrual.core.calculate.WarehousePriceCardWrapper;
import org.bsq.tms.fee.modules.accrual.core.engine.MergeField;
import org.bsq.tms.fee.modules.accrual.core.lookup.PriceCardLookupService;
import org.bsq.tms.fee.modules.accrual.domain.dto.AccrualTaskContext;
import org.bsq.tms.fee.modules.accrual.domain.dto.StandardizedRecord;
import org.bsq.tms.fee.modules.pricecard.domain.entity.PriceCard;
import org.bsq.tms.fee.modules.pricecard.domain.vo.PriceCalculateResponse;
import org.bsq.tms.fee.modules.pricecard.service.impl.PriceCardServiceImpl;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.Collectors;

/**
 * 仓租计算引擎
 * 负责三个仓租场景的费用计算
 *
 * <p>三个计算场景：
 * <ol>
 *   <li>场景1：自营仓（有item匹配）- 按渠道库存比例分摊</li>
 *   <li>场景2：配件（无item匹配）- 直接使用原仓租费用</li>
 *   <li>场景3：非自营仓（AUSLAX01）- 根据TMS仓租价卡计算</li>
 * </ol>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RentCalculationEngine {

    private final PriceCardServiceImpl priceCardService;

    // 价卡查询服务
    private final PriceCardLookupService priceCardLookupService;

    private final WarehousePriceCardWrapper warehousePriceCardWrapper;

    // 创建一个固定大小的线程池用于异步处理
    private final ExecutorService executorService = Executors.newFixedThreadPool(
            Runtime.getRuntime().availableProcessors());

    /**
     * 计算仓租费用
     *
     * @param mappedResults 映射后的计算结果列表
     * @param context       任务上下文
     * @return 计算完成的结果列表
     */
    public List<StandardizedRecord> calculateRentFees(List<StandardizedRecord> mappedResults,
                                                      AccrualTaskContext context) {
        log.info("开始仓租费用计算: taskId={}, recordCount={}",
                context.getTaskId(), mappedResults.size());

        List<StandardizedRecord> calculatedResults = new ArrayList<>();

        // 按场景分组处理
        Map<RentScenario, List<StandardizedRecord>> scenarioGroups = groupByScenario(mappedResults);

        for (Map.Entry<RentScenario, List<StandardizedRecord>> entry : scenarioGroups.entrySet()) {
            RentScenario scenario = entry.getKey();
            List<StandardizedRecord> results = entry.getValue();

            log.info("处理仓租场景{}: recordCount={}", scenario.getDescription(), results.size());

            try {
                switch (scenario) {
                    case SELF_OPERATED_WITH_ITEM -> calculatedResults.addAll(calculateSelfOperatedRent(results));
                    case ACCESSORY_WITHOUT_ITEM -> calculatedResults.addAll(calculateAccessoryRent(results));
                    case NON_SELF_OPERATED_AUSLAX01 -> calculatedResults.addAll(calculateNonSelfOperatedRent(results));
                    default -> log.warn("未知的仓租场景: {}", scenario);
                }
            } catch (Exception e) {
                log.error("仓租场景{}计算失败", scenario.getDescription(), e);
                // 将失败的记录标记为计算错误
                for (StandardizedRecord result : results) {
                    result.setSuccess(false);
                    result.setFailureReason("场景计算失败: " + e.getMessage());
                    result.setIssueFlag(1);
                    result.setIssueType(AccrualErrorTypeEnum.DATA_INCOMPLETE.getCode());
                    calculatedResults.add(result);
                }
            }
        }

        log.info("仓租费用计算完成: taskId={}, resultCount={}",
                context.getTaskId(), calculatedResults.size());
        return calculatedResults;
    }

    /**
     * 按场景分组
     */
    private Map<RentScenario, List<StandardizedRecord>> groupByScenario(List<StandardizedRecord> results) {
        Map<RentScenario, List<StandardizedRecord>> groups = new HashMap<>();

        for (StandardizedRecord result : results) {
            RentScenario scenario = determineScenario(result);
            groups.computeIfAbsent(scenario, k -> new ArrayList<>()).add(result);
        }

        return groups;
    }

    /**
     * 判断仓租场景
     */
    private RentScenario determineScenario(StandardizedRecord record) {
        String warehouseCode = record.getWarehouseCode();
        String itemCode = record.getItemCode();

        // 场景3：非自营仓（AUSLAX01仓库）
        if ("AUSLAX01".equals(warehouseCode)) {
            if (StringUtils.isBlank(itemCode)) {
                return RentScenario.ACCESSORY_WITHOUT_ITEM;
            }
            return RentScenario.NON_SELF_OPERATED_AUSLAX01;
        }

        // 场景1：自营仓（有item匹配）
        if (StringUtils.isNotBlank(itemCode)) {
            return RentScenario.SELF_OPERATED_WITH_ITEM;
        }

        // 场景2：配件（无item匹配）
        return RentScenario.ACCESSORY_WITHOUT_ITEM;
    }

    /**
     * 场景1：非自营仓按渠道库存比例分摊
     */
    private List<StandardizedRecord> calculateSelfOperatedRent(List<StandardizedRecord> results) {
        log.info("开始计算非自营仓仓租费用（按比例分摊）: recordCount={}", results.size());
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");

        // 按仓库+item+计费日期分组，计算每组的渠道分摊比例
        Map<String, List<StandardizedRecord>> groups = results.stream()
                .collect(Collectors.groupingBy(r -> {
                    // 确保日期不为null后再进行格式化
                    String billingDateStr = "";
                    if (r.getBillingDate() != null) {
                        try {
                            billingDateStr = sdf.format(java.sql.Date.valueOf(r.getBillingDate()));
                        } catch (Exception e) {
                            log.warn("日期格式化失败: {}", r.getBillingDate());
                            billingDateStr = r.getBillingDate().toString();
                        }
                    }
                    return String.format("%s_%s_%s",
                            r.getSourceId(),
                            billingDateStr,
                            r.getWarehouseCode());
                }));

        List<StandardizedRecord> calculatedResults = new ArrayList<>();

        for (List<StandardizedRecord> group : groups.values()) {
            try {
                calculatedResults.addAll(calculateGroupAllocation(group));
            } catch (Exception e) {
                log.error("分组分摊计算失败", e);
                // 标记整组失败
                for (StandardizedRecord result : group) {
                    result.setSuccess(false);
                    result.setFailureReason("分摊计算失败: " + e.getMessage());
                    result.setIssueFlag(1);
                    result.setIssueType(AccrualErrorTypeEnum.DATA_INCOMPLETE.getCode());
                    calculatedResults.add(result);
                }
            }
        }

        return calculatedResults;
    }

    /**
     * 计算分组分摊
     */
    private List<StandardizedRecord> calculateGroupAllocation(List<StandardizedRecord> group) {
        if (group.isEmpty()) {
            return new ArrayList<>();
        }

        // 计算总库存数量
        int totalQty = group.stream()
                .map(StandardizedRecord::getChannelQty)
                .filter(qty -> qty != null && qty > 0).reduce(0, Integer::sum);
        int reduce = group.get(0).getQuantity();
        for (int i = 0; i < group.size(); i++) {
            StandardizedRecord result = group.get(i);
            result.setQuantity(i == 0 ? reduce : 0);

            Integer channelQty = Optional.ofNullable(result.getChannelQty()).orElse(0);
            BigDecimal rentAmount = Optional.ofNullable(result.getStorageRentFee()).orElse(BigDecimal.ZERO);

            BigDecimal ratio = BigDecimal.ONE;
            // 计算分摊费用（保留4位小数）
            BigDecimal amount;
            if (totalQty <= 0) {
                amount = rentAmount;
            } else {
                // 计算分摊比例（保留6位小数）
                ratio = new BigDecimal(channelQty).divide(new BigDecimal(totalQty), 6, RoundingMode.HALF_UP);
                amount = rentAmount.multiply(ratio);
            }
            if (reduce > 0) {
                result.setRentAllocationQuantity(new BigDecimal(reduce).multiply(ratio).setScale(6, RoundingMode.HALF_UP));
            }

            if (amount.compareTo(BigDecimal.ZERO) <= 0) {
                result.setSuccess(false);
                result.setFailureReason("仓租费分摊费用为0");
                result.setIssueFlag(1);
                result.setIssueType(AccrualErrorTypeEnum.PRICE_NOT_FOUND.getCode());
                continue;
            }
            amount = amount.setScale(6, RoundingMode.HALF_UP);

            // 填充计算结果
            fillCalculationResult(result, "仓租费（按比例分摊）", rentAmount, amount,
                    String.format("仓租费用(%s) * 库存比例(%s/%s=%s) = %s",
                            rentAmount, channelQty, totalQty, ratio, amount));
        }

        return group;
    }

    /**
     * 场景2：配件直接计费
     */
    private List<StandardizedRecord> calculateAccessoryRent(List<StandardizedRecord> results) {
        log.info("开始计算配件仓租费用（直接计费）: recordCount={}", results.size());

        for (StandardizedRecord result : results) {
            try {
                BigDecimal rentAmount = result.getStorageRentFee();

                if (!StrUtil.equals("AUSLAX01", result.getWarehouseCode())) {
                    if (rentAmount == null || rentAmount.compareTo(BigDecimal.ZERO) <= 0) {
                        result.setSuccess(false);
                        result.setFailureReason("配件仓租费用缺失或无效");
                        result.setIssueFlag(1);
                        result.setIssueType(AccrualErrorTypeEnum.DATA_INCOMPLETE.getCode());
                        continue;
                    }
                } else {
                    rentAmount = BigDecimal.ZERO;
                }

                if (result.getQuantity() != null && result.getQuantity() > 0) {
                    result.setRentAllocationQuantity(new BigDecimal(result.getQuantity()));
                }

                result.setChannel("客服-备件");
                result.setItemCode("配件");

                // 配件直接使用原费用，无需分摊
                fillCalculationResult(result, "配件仓租费（直接计费）", rentAmount, rentAmount,
                        String.format("配件仓租费用 = %s", rentAmount));

            } catch (Exception e) {
                log.error("配件仓租费用计算失败", e);
                result.setSuccess(false);
                result.setFailureReason("配件计算失败: " + e.getMessage());
                result.setIssueFlag(1);
                result.setIssueType(AccrualErrorTypeEnum.DATA_INCOMPLETE.getCode());
            }
        }

        return results;
    }

    /**
     * 场景3：自营仓价卡计算
     */
    private List<StandardizedRecord> calculateNonSelfOperatedRent(List<StandardizedRecord> results) {
        log.info("开始计算自营仓仓租费用（价卡计算）: recordCount={}", results.size());

        // 调用价卡计算
        results.forEach(this::processNonSelfOperatedRecord);

        // 过滤掉无效数据
        results = results.stream().filter(e -> e.getStorageRentFee() != null && e.getStorageRentFee().compareTo(BigDecimal.ZERO) > 0).toList();

        // 费用分摊：按渠道数量比例分摊费用与数量
        Map<String, List<StandardizedRecord>> groups = results.stream()
                .collect(Collectors.groupingBy(r -> {
                    String billingDateStr = "";
                    if (r.getBillingDate() != null) {
                        try {
                            billingDateStr = new SimpleDateFormat("yyyy-MM-dd").format(java.sql.Date.valueOf(r.getBillingDate()));
                        } catch (Exception e) {
                            billingDateStr = r.getBillingDate().toString();
                        }
                    }
                    return getRowUniqueKey(r, billingDateStr);
                }));

        List<StandardizedRecord> calculatedResults = new ArrayList<>();
        for (List<StandardizedRecord> group : groups.values()) {
            try {
                calculatedResults.addAll(calculateGroupAllocation(group));
            } catch (Exception e) {
                log.error("AUSLAX01分摊计算失败", e);
                for (StandardizedRecord result : group) {
                    result.setSuccess(false);
                    result.setFailureReason("分摊计算失败: " + e.getMessage());
                    result.setIssueFlag(1);
                    result.setIssueType(AccrualErrorTypeEnum.DATA_INCOMPLETE.getCode());
                    calculatedResults.add(result);
                }
            }
        }

        return calculatedResults;
    }

    private static String getRowUniqueKey(StandardizedRecord r, String billingDateStr) {
        return String.format("%s_%s_%s_%s_%s_%s_%s_%s_%s_%s",
                r.getWarehouseCode(),
                r.getItemCode(),
                r.getOverseasSku(),
                r.getRentAge(),
                r.getLengthCm(),
                r.getHeightCm(),
                r.getWidthCm(),
                r.getWeightKg(),
                billingDateStr,
                r.getIsDefective());
    }

    /**
     * 处理单条非自营仓记录
     */
    private void processNonSelfOperatedRecord(StandardizedRecord result) {
        try {
            // 校验必要参数
            if (!validateNonSelfOperatedParams(result)) {
                return;
            }

            // 调用价卡接口获取单价
            BigDecimal unitPrice = getPriceFromPriceCard(result);
            if (unitPrice == null || unitPrice.compareTo(BigDecimal.ZERO) <= 0) {
                return;
            }
            // 存储价卡计算结果，待分摊
            result.setStorageRentFee(unitPrice);
            result.setUnitPrice(unitPrice);

        } catch (Exception e) {
            log.error("自营仓仓租费用计算失败", e);
            result.setSuccess(false);
            result.setFailureReason("非自营仓计算失败: " + e.getMessage());
            result.setIssueFlag(1);
            result.setIssueType(AccrualErrorTypeEnum.DATA_INCOMPLETE.getCode());
        }
    }

    /**
     * 校验非自营仓计算参数
     */
    private boolean validateNonSelfOperatedParams(StandardizedRecord record) {
        if (record.getLengthCm() == null || record.getLengthCm().compareTo(BigDecimal.ZERO) <= 0) {
            record.setSuccess(false);
            record.setFailureReason("长度参数缺失或无效");
            record.setIssueFlag(1);
            record.setIssueType(AccrualErrorTypeEnum.DATA_INCOMPLETE.getCode());
            return false;
        }

        if (record.getWidthCm() == null || record.getWidthCm().compareTo(BigDecimal.ZERO) <= 0) {
            record.setSuccess(false);
            record.setFailureReason("宽度参数缺失或无效");
            record.setIssueFlag(1);
            record.setIssueType(AccrualErrorTypeEnum.DATA_INCOMPLETE.getCode());
            return false;
        }

        if (record.getHeightCm() == null || record.getHeightCm().compareTo(BigDecimal.ZERO) <= 0) {
            record.setSuccess(false);
            record.setFailureReason("高度参数缺失或无效");
            record.setIssueFlag(1);
            record.setIssueType(AccrualErrorTypeEnum.DATA_INCOMPLETE.getCode());
            return false;
        }

        if (record.getRentAge() == null || record.getRentAge() <= 0) {
            record.setSuccess(false);
            record.setFailureReason("库龄参数缺失或无效");
            record.setIssueFlag(1);
            record.setIssueType(AccrualErrorTypeEnum.DATA_INCOMPLETE.getCode());
            return false;
        }

        return true;
    }

    /**
     * 计算体积（立方米）
     */
    private BigDecimal calculateVolume(StandardizedRecord record) {
        try {
            BigDecimal length = record.getLengthCm();
            BigDecimal width = record.getWidthCm();
            BigDecimal height = record.getHeightCm();

            // 体积(立方米) = 长(cm) * 宽(cm) * 高(cm) / 1000000
            return length.multiply(width).multiply(height)
                    .divide(new BigDecimal("1000000"), 8, RoundingMode.HALF_UP);
        } catch (Exception e) {
            log.error("体积计算失败", e);
            return null;
        }
    }

    /**
     * 从价卡接口获取单价
     */
    private BigDecimal getPriceFromPriceCard(StandardizedRecord record) {
        try {
            // 调用仓库价卡计算入库费
            MergeField generate = new MergeField();
            generate.setTotalWeight(record.getWeightKg());
            PriceCalculateResponse response = warehousePriceCardWrapper.calculate(record, "仓租费", generate);
            BigDecimal totalAmount = warehousePriceCardWrapper.getTotalAmount(response);
            String currency = response.getTotalFee().getCurrency() != null ?
                    response.getTotalFee().getCurrency() : StrUtil.EMPTY;
            PriceCard priceCard = Optional.ofNullable(response.getPriceCard()).orElse(new PriceCard());
            record.setCurrency(currency);
            record.setPriceTableId(String.valueOf(priceCard.getId()));
            record.setPriceVersion(priceCard.getCardVersion());
            String errorMessage = warehousePriceCardWrapper.getErrorMessage(response);
            if (StringUtils.isNotBlank(errorMessage)) {
                String issue = "出库费计算失败" + ": " + errorMessage;
                record.getQualityIssues().add(issue);
                log.warn("出库费计算失败: sourceDetailId={}, error={}",
                        record.getSourceDetailId(), errorMessage);
            }
            return totalAmount;

        } catch (Exception e) {
            log.error("价卡接口调用失败", e);
            return null;
        }
    }

    /**
     * 根据库龄获取示例价格（临时实现）
     */
    private BigDecimal getPriceByRentAge(Integer rentAge) {
        if (rentAge <= 30) {
            return new BigDecimal("0.15");
        } else if (rentAge <= 60) {
            return new BigDecimal("0.18");
        } else if (rentAge <= 90) {
            return new BigDecimal("0.22");
        } else {
            return new BigDecimal("0.25");
        }
    }

    /**
     * 填充计算结果
     */
    private void fillCalculationResult(StandardizedRecord result, String ruleName,
                                       BigDecimal unitPrice, BigDecimal amount, String formula) {
        result.setRuleCode("RENT_FEE_CALCULATION");
        result.setRuleName(ruleName);
        result.setUnitPrice(unitPrice);
        result.setAmount(amount);
        result.setCalcFormula(formula);
        result.setSuccess(true);
        result.setIssueFlag(0); // 明确标记为正常
    }

    /**
     * 仓租场景枚举
     */
    private enum RentScenario {
        SELF_OPERATED_WITH_ITEM("场景1：自营仓（有item匹配）"),
        ACCESSORY_WITHOUT_ITEM("场景2：配件（无item匹配）"),
        NON_SELF_OPERATED_AUSLAX01("场景3：非自营仓（AUSLAX01）");

        private final String description;

        RentScenario(String description) {
            this.description = description;
        }

        public String getDescription() {
            return description;
        }
    }

    // 在类销毁时关闭线程池
    @PreDestroy
    public void destroy() {
        if (!executorService.isShutdown()) {
            executorService.shutdown();
        }
    }
}
