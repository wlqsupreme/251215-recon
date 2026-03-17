package org.bsq.tms.fee.modules.reconciliation.processor;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.fee.modules.accrual.domain.entity.FeeAccrualDetail;
import org.bsq.tms.fee.modules.accrual.domain.entity.FeeAccrualSnapshot;
import org.bsq.tms.fee.modules.base.domain.entity.BaseSystemGoods;
import org.bsq.tms.fee.modules.reconciliation.domain.dto.ReconDiffThresholdMetricDTO;
import org.bsq.tms.fee.modules.reconciliation.domain.enums.DiffType;
import org.bsq.tms.fee.modules.reconciliation.domain.vo.DiffCalculationContext;
import org.bsq.tms.fee.modules.reconciliation.domain.vo.DiffResult;
import org.bsq.tms.fee.modules.reconciliation.domain.vo.DiffValue;
import org.bsq.tms.fee.modules.reconciliation.domain.vo.ThresholdCheckResult;
import org.bsq.tms.fee.modules.storage.domain.entity.StorageBillWide;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Map;

import static org.bsq.tms.fee.modules.reconciliation.processor.ReconFieldMapper.*;
import static org.bsq.tms.fee.modules.reconciliation.processor.ReconFieldMapper.convertVolumeToM3;

/**
 * 差异计算器
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DiffCalculator {

    /**
     * 计算差异
     */
    public DiffResult calculate(StorageBillWide bill, FeeAccrualDetail accrual, DiffCalculationContext context) {
        // 如果上下文标记为错误，直接返回异常打标
        if (context != null && context.isHasError()) {
            return new DiffResult(DiffType.ERROR, DiffType.ERROR.getCode(), new ArrayList<>());
        }
        
        // 从上下文获取差异阈值配置
        Map<String, ReconDiffThresholdMetricDTO> thresholdConfig = context != null
                ? context.getThresholdConfig() 
                : Collections.emptyMap();
        boolean fromAccrualPerspective = context != null ? context.isFromAccrualPerspective() : false;

        // 1. 计提对账
        if (fromAccrualPerspective) {
            // 1. 优先级判断：待出账单/未出账单（仅计提维度，有计提但没有匹配到账单）- 互斥其他类型
            if (bill == null|| bill.getId() == null) {
                FeeAccrualSnapshot accrualSnapshot = context != null ? context.getAccrualSnapshot() : null;
                Date calcTime = accrualSnapshot != null ? accrualSnapshot.getCalcTime() : null;
                if (calcTime != null) {
                    Date now = new Date();
                    long daysDiff = (now.getTime() - calcTime.getTime()) / (1000 * 60 * 60 * 24);
                    if (daysDiff > 60) {
                        // 返回未出账单
                        return new DiffResult(DiffType.NO_BILL, DiffType.NO_BILL.getCode(), new ArrayList<>());
                    }
                }
                // 默认待出账单
                return new DiffResult(DiffType.PENDING_BILL, DiffType.PENDING_BILL.getCode(), new ArrayList<>());
            }
        }
        // 2. 账单对账
        if (!fromAccrualPerspective) {
            // 2. 优先级判断：未计提（账单维度，有账单但没有匹配到计提）- 互斥其他类型
            if (accrual == null || accrual.getId() == null) {
                return new DiffResult(DiffType.NO_ACCRUAL, DiffType.NO_ACCRUAL.getCode(), new ArrayList<>());
            }
        }
        

        List<DiffType> diffTypes = new ArrayList<>();
        List<DiffValue> diffValues = new ArrayList<>();

        // 6. 分区异常判断（两边有值才对比）
        String billZone = bill.getRecipientZone();
        String accrualZone = accrual.getZoneCode();
        if (billZone != null && accrualZone != null && !billZone.equals(accrualZone)) {
            diffTypes.add(DiffType.ZONE_DIFF);
            // 分区差异是字符串比较，使用null作为数值，在unit字段中记录分区信息
            String zoneInfo = String.format("billZone:%s,accrualZone:%s", billZone, accrualZone);
            diffValues.add(new DiffValue(DiffType.ZONE_DIFF, null, null, zoneInfo, null, null, true));
        }

        // 数量差异（不使用配置，始终检查差异）
        BigDecimal qtyBill = bill.getPieceCount() != null ? BigDecimal.valueOf(bill.getPieceCount()) : BigDecimal.ZERO;
        BigDecimal qtyAccrual = accrual.getQuantity() != null ? BigDecimal.valueOf(accrual.getQuantity()) : BigDecimal.ZERO;
        ThresholdCheckResult qtyCheck = checkThreshold(qtyBill, qtyAccrual, "qty", thresholdConfig, false);
        if (qtyCheck.isHitThreshold()) {
            diffTypes.add(DiffType.QTY_DIFF);
            diffValues.add(new DiffValue(DiffType.QTY_DIFF, qtyBill, qtyAccrual, "件",
                    qtyCheck.getThresholdRatio(), qtyCheck.getThresholdAbs(), true));
        }

        // 箱数差异（不使用配置，始终检查差异）
        BigDecimal boxBill = bill.getBoxCount() != null ? BigDecimal.valueOf(bill.getBoxCount()) : BigDecimal.ZERO;
        BigDecimal boxAccrual = accrual.getBoxCount() != null ? BigDecimal.valueOf(accrual.getBoxCount()) : BigDecimal.ZERO;
        ThresholdCheckResult boxCheck = checkThreshold(boxBill, boxAccrual, "box", thresholdConfig, false);
        if (boxCheck.isHitThreshold()) {
            diffTypes.add(DiffType.BOX_DIFF);
            diffValues.add(new DiffValue(DiffType.BOX_DIFF, boxBill, boxAccrual, "箱",
                    boxCheck.getThresholdRatio(), boxCheck.getThresholdAbs(), true));
        }

        // SKU数差异（不使用配置，始终检查差异）
        BigDecimal skuBill = bill.getSkuQuantity() != null ? BigDecimal.valueOf(bill.getSkuQuantity()) : BigDecimal.ZERO;
        Long productLabel = safeToLong(accrual.getProductLabel());
        BigDecimal skuAccrual = productLabel != null ? BigDecimal.valueOf(productLabel) : BigDecimal.ZERO;
        ThresholdCheckResult skuCheck = checkThreshold(skuBill, skuAccrual, "sku", thresholdConfig, false);
        if (skuCheck.isHitThreshold()) {
            diffTypes.add(DiffType.SKU_DIFF);
            diffValues.add(new DiffValue(DiffType.SKU_DIFF, skuBill, skuAccrual, "SKU",
                    skuCheck.getThresholdRatio(), skuCheck.getThresholdAbs(), true));
        }

        // 金额差异
        BigDecimal amountBill = bill.getAmount() != null ? bill.getAmount() : BigDecimal.ZERO;
        BigDecimal amountAccrual = accrual.getAmount() != null ? accrual.getAmount() : BigDecimal.ZERO;
        ThresholdCheckResult amountCheck = checkThreshold(amountBill, amountAccrual, "amount", thresholdConfig, true);
        if (amountCheck.isHitThreshold()) {
            diffTypes.add(DiffType.AMOUNT_DIFF);
            diffValues.add(new DiffValue(DiffType.AMOUNT_DIFF, amountBill, amountAccrual,
                    bill.getCurrency() != null ? bill.getCurrency() : "NULL",
                    amountCheck.getThresholdRatio(), amountCheck.getThresholdAbs(), true));
        }

        // 重量差异（根据账单单位选择，优先kg，否则lbs）
        // 从上下文获取商品主数据
        BaseSystemGoods baseSystemGoods = context != null ? context.getBaseSystemGoods() : null;
        baseSystemGoods = baseSystemGoods == null ? new BaseSystemGoods() : baseSystemGoods;
        String weightUnit = getWeightUnit(bill);
        BigDecimal weightBill = getWeightBill(bill);
        BigDecimal weightAccrual = null;
        if (UnitType.KG.equals(weightUnit)) {
            weightAccrual = baseSystemGoods.getWeight() != null ? baseSystemGoods.getWeight() : null;
        } else if (UnitType.LBS.equals(weightUnit)) {
            weightAccrual = baseSystemGoods.getInnerBoxGrossWeightLbs() != null ? baseSystemGoods.getInnerBoxGrossWeightLbs() : null;
        }
        ThresholdCheckResult weightCheck = checkThreshold(weightBill, weightAccrual, "weight", thresholdConfig, true);
        if (weightCheck.isHitThreshold()) {
            diffTypes.add(DiffType.WEIGHT_DIFF);
            diffValues.add(new DiffValue(DiffType.WEIGHT_DIFF, weightBill, weightAccrual, weightUnit,
                    weightCheck.getThresholdRatio(), weightCheck.getThresholdAbs(), true));
        }

        // 体积差异（根据账单单位选择，优先cm3，否则inch3，统一到m³计算）
        String volumeUnitType = getVolumeUnit(bill);
        BigDecimal volumeBill = getVolumeBill(bill);
        BigDecimal volumeAccrual = accrual.getVolumeCbm() != null ? accrual.getVolumeCbm() : null;
        if (volumeUnitType != null && UnitType.INCH3.equals(volumeUnitType)) {
            volumeAccrual = convertVolumeToM3(volumeAccrual, volumeUnitType);
        }
        ThresholdCheckResult volumeCheck = checkThreshold(volumeBill, volumeAccrual, "volume", thresholdConfig, true);
        if (volumeCheck.isHitThreshold()) {
            diffTypes.add(DiffType.VOLUME_DIFF);
            diffValues.add(new DiffValue(DiffType.VOLUME_DIFF, volumeBill, volumeAccrual, volumeUnitType,
                    volumeCheck.getThresholdRatio(), volumeCheck.getThresholdAbs(), true));
        }

        // 单价差异（不使用配置，始终检查差异）
        BigDecimal unitPriceBill = bill.getUnitPrice() != null ? bill.getUnitPrice() : null;
        BigDecimal unitPriceAccrual = accrual.getUnitPrice() != null ? accrual.getUnitPrice() : null;
        ThresholdCheckResult unitPriceCheck = checkThreshold(unitPriceBill, unitPriceAccrual, "unit_price", thresholdConfig, false);
        if (unitPriceCheck.isHitThreshold()) {
            diffTypes.add(DiffType.UNIT_PRICE_DIFF);
            diffValues.add(new DiffValue(DiffType.UNIT_PRICE_DIFF, unitPriceBill, unitPriceAccrual,
                    bill.getCurrency() != null ? bill.getCurrency() : "USD",
                    unitPriceCheck.getThresholdRatio(), unitPriceCheck.getThresholdAbs(), true));
        }

        // 尺寸差异（长宽高任意一个不一致）
        // 对齐BillViewBuilder：根据账单单位从baseSystemGoods获取对应单位的尺寸值
        boolean hasDimensionDiff = false;
        BigDecimal lengthBill = null;
        BigDecimal widthBill = null;
        BigDecimal heightBill = null;
        BigDecimal lengthAccrual = null;
        BigDecimal widthAccrual = null;
        BigDecimal heightAccrual = null;
        String lengthUnit = null;
        String widthUnit = null;
        String heightUnit = null;
        
        // 判断账单使用的单位：优先cm，否则inch
        if (bill.getLengthCm() != null || bill.getWidthCm() != null || bill.getHeightCm() != null) {
            // 使用cm单位
            lengthUnit = UnitType.CM;
            widthUnit = UnitType.CM;
            heightUnit = UnitType.CM;
            lengthBill = bill.getLengthCm();
            widthBill = bill.getWidthCm();
            heightBill = bill.getHeightCm();
            // 从商品主数据获取cm单位的尺寸
            lengthAccrual = baseSystemGoods != null ? baseSystemGoods.getInnerBoxLong() : null;
            widthAccrual = baseSystemGoods != null ? baseSystemGoods.getInnerBoxWide() : null;
            heightAccrual = baseSystemGoods != null ? baseSystemGoods.getInnerBoxHeight() : null;
        } else {
            // 使用inch单位
            lengthUnit = UnitType.INCH;
            widthUnit = UnitType.INCH;
            heightUnit = UnitType.INCH;
            lengthBill = bill.getLengthIn();
            widthBill = bill.getWidthIn();
            heightBill = bill.getHeightIn();
            // 从商品主数据获取inch单位的尺寸
            lengthAccrual = baseSystemGoods != null ? baseSystemGoods.getInnerBoxLongInch() : null;
            widthAccrual = baseSystemGoods != null ? baseSystemGoods.getInnerBoxWideInch() : null;
            heightAccrual = baseSystemGoods != null ? baseSystemGoods.getInnerBoxHeightInch() : null;
        }
        
        ThresholdCheckResult lengthCheck = checkThreshold(lengthBill, lengthAccrual, "length", thresholdConfig, true);
        if (lengthCheck.isHitThreshold()) {
            hasDimensionDiff = true;
            diffValues.add(new DiffValue(DiffType.DIMENSION_DIFF, lengthBill, lengthAccrual != null ? lengthAccrual : BigDecimal.ZERO,
                    lengthUnit != null ? lengthUnit : UnitType.CM,
                    lengthCheck.getThresholdRatio(), lengthCheck.getThresholdAbs(), true));
        }

        ThresholdCheckResult widthCheck = checkThreshold(widthBill, widthAccrual, "width", thresholdConfig, true);
        if (widthCheck.isHitThreshold()) {
            hasDimensionDiff = true;
            diffValues.add(new DiffValue(DiffType.DIMENSION_DIFF, widthBill, widthAccrual != null ? widthAccrual : BigDecimal.ZERO,
                    widthUnit != null ? widthUnit : UnitType.CM,
                    widthCheck.getThresholdRatio(), widthCheck.getThresholdAbs(), true));
        }

        ThresholdCheckResult heightCheck = checkThreshold(heightBill, heightAccrual, "height", thresholdConfig, true);
        if (heightCheck.isHitThreshold()) {
            hasDimensionDiff = true;
            diffValues.add(new DiffValue(DiffType.DIMENSION_DIFF, heightBill, heightAccrual != null ? heightAccrual : BigDecimal.ZERO,
                    heightUnit != null ? heightUnit : UnitType.CM,
                    heightCheck.getThresholdRatio(), heightCheck.getThresholdAbs(), true));
        }

        if (hasDimensionDiff) {
            diffTypes.add(DiffType.DIMENSION_DIFF);
        }

        // 7. 构建差异结果
        // 如果已经标记了费用项差异或分区异常，这些标记会和其他差异标记一起返回（允许多项重叠）
        // 但如果标记了待出账单、未出账单、未计提，则不会执行到这里
        DiffType diffType = diffTypes.isEmpty() ? DiffType.NORMAL : diffTypes.get(0);
        String diffFlag = diffTypes.isEmpty() ? DiffType.NORMAL.getCode()
                : diffTypes.stream().map(DiffType::getCode).reduce((a, b) -> a + "," + b).orElse(DiffType.NORMAL.getCode());
        return new DiffResult(diffType, diffFlag, diffValues);
    }

    /**
     * 检查差异是否超过阈值
     * 
     * 比例计算公式：|账单值 - 计提值| / |账单值| > 阈值
     * 分母：账单值（billValue）
     * 
     * 注意：ratioThreshold 是百分比值，例如 5 表示 5%，需要转换为 0.05 进行比较
     * 
     * @param billValue 账单值（作为比例计算的分母）
     * @param accrualValue 计提值
     * @param metricType 指标类型
     * @param thresholdConfig 阈值配置
     * @param useConfig 是否使用配置。
     *                  - 如果为false，则只要两个值不相等就判定为差异（不考虑阈值配置）
     *                  - 如果为true，优先使用阈值配置判断；如果没有配置（配置为空、metricConfig为null、阈值都为null/0/负数），则直接比较是否相等，不相等也会判定为差异
     * @return 阈值检查结果
     */
    private ThresholdCheckResult checkThreshold(BigDecimal billValue, BigDecimal accrualValue, String metricType,
                                                Map<String, ReconDiffThresholdMetricDTO> thresholdConfig, boolean useConfig) {
        // 处理空值：转换为0
        BigDecimal billVal = billValue != null ? billValue : BigDecimal.ZERO;
        BigDecimal accrualVal = accrualValue != null ? accrualValue : BigDecimal.ZERO;
        
        // 如果两个值都为0，不判定为差异
        if (billVal.compareTo(BigDecimal.ZERO) == 0 && accrualVal.compareTo(BigDecimal.ZERO) == 0) {
            return new ThresholdCheckResult(false, null, null);
        }
        
        // 如果不使用配置，只要两个值不相等就判定为差异
        if (!useConfig) {
            boolean hasDiff = billVal.compareTo(accrualVal) != 0;
            return new ThresholdCheckResult(hasDiff, null, null);
        }
        
        // 使用配置的逻辑
        // 1. 如果配置为空或null，直接比较是否相等
        if (thresholdConfig == null || thresholdConfig.isEmpty()) {
            boolean hasDiff = billVal.compareTo(accrualVal) != 0;
            return new ThresholdCheckResult(hasDiff, null, null);
        }
        
        ReconDiffThresholdMetricDTO metricConfig = thresholdConfig.get(metricType);
        if (metricConfig == null) {
            // 如果没有该指标类型的配置，直接比较是否相等
            boolean hasDiff = billVal.compareTo(accrualVal) != 0;
            return new ThresholdCheckResult(hasDiff, null, null);
        }

        BigDecimal ratioThreshold = metricConfig.getRatioThreshold();
        BigDecimal absThreshold = metricConfig.getAbsThreshold();
        
        // 2. 如果阈值配置为0或负数，视为不启用，忽略该配置
        if (ratioThreshold != null && ratioThreshold.compareTo(BigDecimal.ZERO) <= 0) {
            ratioThreshold = null; // 忽略该配置
        }
        if (absThreshold != null && absThreshold.compareTo(BigDecimal.ZERO) <= 0) {
            absThreshold = null; // 忽略该配置
        }
        
        // 3. 如果阈值都没配置或都为null（包括处理后都为null的情况），直接比较是否相等
        if (ratioThreshold == null && absThreshold == null) {
            boolean hasDiff = billVal.compareTo(accrualVal) != 0;
            return new ThresholdCheckResult(hasDiff, null, null);
        }
        
        BigDecimal diff = billVal.subtract(accrualVal).abs();
        boolean hitThreshold = false;

        // 5. 优先检查比例阈值（如果配置了）
        if (ratioThreshold != null) {
            // 处理账单值为0的特殊情况
            if (billVal.compareTo(BigDecimal.ZERO) == 0) {
                // 账单值为0，计提值不为0，判定为差异
                hitThreshold = accrualVal.compareTo(BigDecimal.ZERO) != 0;
            } else {
                // 正常计算比例：|账单值 - 计提值| / |账单值|
                BigDecimal ratio = diff.divide(billVal.abs(), 6, RoundingMode.HALF_UP);
                // ratioThreshold 是百分比值（如5表示5%），需要转换为小数（0.05）进行比较
                BigDecimal ratioThresholdDecimal = ratioThreshold.divide(BigDecimal.valueOf(100), 6, RoundingMode.HALF_UP);
                hitThreshold = ratio.compareTo(ratioThresholdDecimal) > 0;
            }
        }
        // 6. 否则检查绝对值阈值
        else if (absThreshold != null) {
            hitThreshold = diff.compareTo(absThreshold) > 0;
        }

        return new ThresholdCheckResult(hitThreshold, ratioThreshold, absThreshold);
    }
}
