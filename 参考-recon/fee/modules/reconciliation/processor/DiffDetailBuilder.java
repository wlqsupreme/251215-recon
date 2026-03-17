package org.bsq.tms.fee.modules.reconciliation.processor;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.fee.modules.accrual.domain.entity.FeeAccrualDetail;
import org.bsq.tms.fee.modules.reconciliation.domain.entity.ReconDiffDetail;
import org.bsq.tms.fee.modules.reconciliation.domain.enums.DiffType;
import org.bsq.tms.fee.modules.reconciliation.domain.vo.DiffResult;
import org.bsq.tms.fee.modules.reconciliation.domain.vo.DiffValue;
import org.bsq.tms.fee.modules.storage.domain.entity.StorageBillWide;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 差异明细构建器
 * <p>
 * 根据DiffCalculator计算的详细差异值构建差异明细对象
 * 只负责数据转换，不负责保存
 */
@Slf4j
@Component
public class DiffDetailBuilder {


    /**
     * 构建差异明细对象列表
     *
     * @param reconViewId 对账视图ID
     * @param perspective 视角：bill|accrual
     * @param bill        账单对象
     * @param accrual     计提对象
     * @param diffResult  差异计算结果（包含详细差异值）
     * @param errorReason 错误原因（当diffType为ERROR时使用）
     * @return 差异明细对象列表（未保存）
     */
    public List<ReconDiffDetail> build(Long reconViewId, String perspective,
                                       StorageBillWide bill, FeeAccrualDetail accrual,
                                       DiffResult diffResult, String errorReason) {
        // 如果 reconViewId 为 null，无法保存，返回空列表
        if (reconViewId == null) {
            return Collections.emptyList();
        }
        
        // 如果 diffResult 为 null 或 diffFlag 为空，创建 NORMAL 标签（确保对账至少有一个标签）
        if (diffResult == null || StrUtil.isBlank(diffResult.getDiffFlag())) {
            log.warn("构建差异明细：diffResult为null或diffFlag为空，创建NORMAL标签 | reconViewId={}", reconViewId);
            return createNormalDetail(reconViewId, perspective, bill, accrual);
        }

        List<DiffValue> diffValues = diffResult.getDiffValues();
        DiffType diffType = diffResult.getDiffType();

        // 如果diffType是NORMAL，需要创建一条NORMAL类型的打标记录（确保每条对账记录至少有一个打标）
        if (diffType == DiffType.NORMAL) {
            return createNormalDetail(reconViewId, perspective, bill, accrual);
        }
        
        // 如果diffValues为空，但diffType不是NORMAL，需要创建差异明细（互斥打标：ERROR、PENDING_BILL、NO_BILL、NO_ACCRUAL）
        if (CollUtil.isEmpty(diffValues) && diffType != null) {
            ReconDiffDetail detail = new ReconDiffDetail();
            detail.setReconViewId(reconViewId);
            detail.setPerspective(perspective);
            detail.setDiffType(diffType.getCode());
            detail.setBillValue(BigDecimal.ZERO);
            detail.setAccrualValue(BigDecimal.ZERO);
            detail.setDiffAmount(BigDecimal.ZERO);
            
            // 设置账单ID
            if (bill != null && bill.getId() != null) {
                detail.setStorageBillWideId(bill.getId());
            }
            
            // 设置计提快照ID和计提明细ID
            if (accrual != null) {
                if (accrual.getSnapshotId() != null) {
                    detail.setFeeAccrualSnapshotId(accrual.getSnapshotId());
                }
                if (accrual.getId() != null) {
                    detail.setFeeAccrualDetailId(accrual.getId());
                }
            }
            
            // 设置差异原因说明
            String remark;
            if (diffType == DiffType.ERROR) {
                remark = buildErrorRemark(errorReason);
            } else {
                remark = buildDiffRemark(diffType, BigDecimal.ZERO, BigDecimal.ZERO, "", null, null);
            }
            detail.setRemark(remark);
            detail.setIsDeleted(0);
            detail.setTagSource(0);
            return List.of(detail);
        }
        
        // 如果有差异值，创建差异打标记录（允许多条并存）
        if (CollUtil.isEmpty(diffValues)) {
            return new ArrayList<>();
        }

        String billCurrency = bill != null ? bill.getCurrency() : null;
        String accrualCurrency = accrual != null ? accrual.getCurrency() : null;

        List<ReconDiffDetail> details = new ArrayList<>();
        
        for (DiffValue diffValue : diffValues) {
            ReconDiffDetail detail = new ReconDiffDetail();
            detail.setReconViewId(reconViewId);
            detail.setPerspective(perspective);
            // 直接使用DiffValue中的DiffType（枚举中的大写值）
            DiffType valueDiffType = diffValue.getDiffType() != null ? diffValue.getDiffType() : DiffType.ERROR;
            detail.setDiffType(valueDiffType.getCode());
            
            // 设置账单ID
            if (bill != null && bill.getId() != null) {
                detail.setStorageBillWideId(bill.getId());
            }
            
            // 设置计提快照ID和计提明细ID
            if (accrual != null) {
                if (accrual.getSnapshotId() != null) {
                    detail.setFeeAccrualSnapshotId(accrual.getSnapshotId());
                }
                if (accrual.getId() != null) {
                    detail.setFeeAccrualDetailId(accrual.getId());
                }
            }
            
            detail.setBillValue(diffValue.getBillValue());
            detail.setAccrualValue(diffValue.getAccrualValue());
            detail.setUnit(diffValue.getUnit());
            detail.setBillCurrency(billCurrency);
            detail.setAccrualCurrency(accrualCurrency);
            BigDecimal billVal = diffValue.getBillValue() != null ? diffValue.getBillValue() : BigDecimal.ZERO;
            BigDecimal accrualVal = diffValue.getAccrualValue() != null ? diffValue.getAccrualValue() : BigDecimal.ZERO;
            detail.setDiffAmount(billVal.subtract(accrualVal));
            
            // 设置阈值信息（确保正确写入）
            detail.setThresholdRatio(diffValue.getThresholdRatio());
            detail.setThresholdAbs(diffValue.getThresholdAbs());
            detail.setHitFlag(diffValue.isHitThreshold() ? 1 : 0);
            
            // 设置差异原因说明（包含阈值配置信息）
            String remark = buildDiffRemark(valueDiffType, billVal, accrualVal, detail.getUnit(), 
                    diffValue.getThresholdRatio(), diffValue.getThresholdAbs());
            detail.setRemark(remark);
            
            detail.setIsDeleted(0);
            detail.setTagSource(0); // 默认系统打标
            details.add(detail);
        }
        return details;
    }

    /**
     * 构建差异原因说明
     */
    private String buildDiffRemark(DiffType diffType, BigDecimal billValue, BigDecimal accrualValue, String unit,
                                   BigDecimal thresholdRatio, BigDecimal thresholdAbs) {
        if (diffType == null) {
            return "差异";
        }

        String unitStr = StrUtil.isNotBlank(unit) ? unit : "";
        String billStr = billValue != null ? billValue.toPlainString() : "0";
        String accrualStr = accrualValue != null ? accrualValue.toPlainString() : "0";
        
        // 构建阈值配置说明
        // 注意：如果thresholdRatio和thresholdAbs都为null，说明没有配置阈值，不应该创建差异明细
        // 如果阈值为0，也不应该创建差异明细
        // 所以能到这里，说明已经配置了有效的阈值
        String thresholdInfo = "";
        if (thresholdRatio != null) {
            // 如果配置了比例阈值，检查被除数是否为0
            BigDecimal accrualAbs = accrualValue != null ? accrualValue.abs() : BigDecimal.ZERO;
            if (accrualAbs.compareTo(BigDecimal.ZERO) == 0) {
                thresholdInfo = String.format("（阈值配置：比例%s，但被除数为0，直接判定为差异）", thresholdRatio.toPlainString());
            } else {
                thresholdInfo = String.format("（阈值配置：比例%s）", thresholdRatio.toPlainString());
            }
        } else if (thresholdAbs != null) {
            thresholdInfo = String.format("（阈值配置：绝对值%s）", thresholdAbs.toPlainString());
        }
        
        switch (diffType) {
            case QTY_DIFF:
                return String.format("数量不一致：账单%s %s，计提%s %s%s", billStr, unitStr, accrualStr, unitStr, thresholdInfo);
            case AMOUNT_DIFF:
                return String.format("金额不一致：账单%s %s，计提%s %s%s", billStr, unitStr, accrualStr, unitStr, thresholdInfo);
            case WEIGHT_DIFF:
                return String.format("重量不一致：账单%s %s，计提%s %s%s", billStr, unitStr, accrualStr, unitStr, thresholdInfo);
            case VOLUME_DIFF:
                return String.format("体积不一致：账单%s %s，计提%s %s%s", billStr, unitStr, accrualStr, unitStr, thresholdInfo);
            case BOX_DIFF:
                return String.format("箱数不一致：账单%s %s，计提%s %s%s", billStr, unitStr, accrualStr, unitStr, thresholdInfo);
            case SKU_DIFF:
                return String.format("SKU数不一致：账单%s %s，计提%s %s%s", billStr, unitStr, accrualStr, unitStr, thresholdInfo);
            case UNIT_PRICE_DIFF:
                return String.format("单价不一致：账单%s %s，计提%s %s%s", billStr, unitStr, accrualStr, unitStr, thresholdInfo);
            case DIMENSION_DIFF:
                return String.format("尺寸不一致：账单%s %s，计提%s %s%s", billStr, unitStr, accrualStr, unitStr, thresholdInfo);
            case FEE_ITEM_DIFF:
                return "费用项不一致" + thresholdInfo;
            case ZONE_DIFF:
                return "分区不一致" + thresholdInfo;
            // case NOT_ONLINE:  // TODO: 下一个迭代开发
            //     return "未上网" + thresholdInfo;
            case DUPLICATE_CHARGE:
                return "重复收" + thresholdInfo;
            case PENDING_BILL:
                return "待出账单" + thresholdInfo;
            case NO_BILL:
                return "未出账单" + thresholdInfo;
            case NO_ACCRUAL:
                return "未计提" + thresholdInfo;
            case ERROR:
                return "对账异常" + thresholdInfo;
            default:
                return diffType.getDesc() + thresholdInfo;
        }
    }

    /**
     * 构建ERROR类型的详细错误原因说明
     */
    private String buildErrorRemark(String errorReason) {
        if (StrUtil.isBlank(errorReason)) {
            return "对账异常";
        }

        // 根据错误原因生成详细的说明
        if (errorReason.contains("规则缺失")) {
            return "对账异常：对账单号规则缺失，请配置对账单号解析规则";
        } else if (errorReason.contains("对账单号匹配缺失")) {
            return "对账异常：对账单号匹配缺失，账单中未找到匹配的对账单号字段值";
        } else if (errorReason.contains("SKU转换失败") || errorReason.contains("无法获取item")) {
            return "对账异常：SKU转换失败，无法获取item，请检查SKU映射配置";
        } else if (errorReason.contains("服务商编码转换失败")) {
            return "对账异常：服务商编码转换失败，倍思奇服务商编码无法转换为易仓服务商编码，请检查服务商映射配置";
        } else if (errorReason.contains("根据vendorCode查询服务商失败")) {
            return "对账异常：根据vendorCode查询服务商失败，服务商不存在或已禁用，请检查服务商配置";
        } else if (errorReason.contains("费用映射查询失败")) {
            return "对账异常：费用映射查询失败，未找到对应的费用映射配置，请检查费用映射配置";
        } else if (errorReason.contains("处理异常")) {
            return "对账异常：处理过程中发生异常，请查看日志了解详细信息";
        } else if (errorReason.contains("明细数据为空")) {
            return "对账异常：计提明细数据为空";
        } else if (errorReason.contains("关键字段缺失")) {
            return "对账异常：关键字段缺失（serviceProvider、itemCode或feeDimension为空），无法进行对账匹配";
        } else if (errorReason.contains("匹配不到账单")) {
            return "对账异常：匹配不到账单，根据转换后的vendorCode、overseasSku、feeType未找到对应的账单记录";
        } else {
            return "对账异常：" + errorReason;
        }
    }

    /**
     * 创建 NORMAL 类型的差异明细
     */
    private List<ReconDiffDetail> createNormalDetail(Long reconViewId, String perspective,
                                                      StorageBillWide bill, FeeAccrualDetail accrual) {
        Long storageBillWideId = bill != null ? bill.getId() : null;
        Long feeAccrualSnapshotId = accrual != null ? accrual.getSnapshotId() : null;
        Long feeAccrualDetailId = accrual != null ? accrual.getId() : null;
        ReconDiffDetail detail = new ReconDiffDetail();
        detail.setReconViewId(reconViewId);
        detail.setPerspective(perspective);
        detail.setDiffType(DiffType.NORMAL.getCode());
        detail.setBillValue(BigDecimal.ZERO);
        detail.setAccrualValue(BigDecimal.ZERO);
        detail.setDiffAmount(BigDecimal.ZERO);
        detail.setStorageBillWideId(storageBillWideId);
        detail.setFeeAccrualSnapshotId(feeAccrualSnapshotId);
        detail.setFeeAccrualDetailId(feeAccrualDetailId);
        detail.setRemark("对账正常");
        detail.setIsDeleted(0);
        detail.setTagSource(0);
        return List.of(detail);
    }
}

