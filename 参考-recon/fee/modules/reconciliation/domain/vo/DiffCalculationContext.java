package org.bsq.tms.fee.modules.reconciliation.domain.vo;

import org.bsq.tms.fee.modules.accrual.domain.entity.FeeAccrualSnapshot;
import org.bsq.tms.fee.modules.base.domain.entity.BaseSystemGoods;
import org.bsq.tms.fee.modules.reconciliation.domain.dto.ReconDiffThresholdMetricDTO;
import org.bsq.tms.fee.modules.storage.domain.entity.StorageBillWide;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * 差异计算上下文
 */
public class DiffCalculationContext {
    /**
     * 匹配到的账单列表（用于重复收判断）
     */
    private final List<StorageBillWide> matchedBills;
    /**
     * 计提快照（用于获取计提时间）
     */
    private final FeeAccrualSnapshot accrualSnapshot;
    /**
     * 对账单号（用于重复收判断）
     */
    private final String reconBillNo;
    /**
     * 服务商代码（用于重复收判断）
     */
    private final String vendorCode;
    /**
     * 是否从计提维度调用（用于待出账单/未出账单判断）
     */
    private final boolean fromAccrualPerspective;
    /**
     * 差异阈值配置Map，key为metricType（如qty、amount等）
     */
    private final Map<String, ReconDiffThresholdMetricDTO> thresholdConfig;
    /**
     * 商品主数据（用于获取尺寸、重量等信息）
     */
    private final BaseSystemGoods baseSystemGoods;
    /**
     * 错误标记（如果为true，则返回异常打标）
     */
    private final boolean hasError;

    public DiffCalculationContext(List<StorageBillWide> matchedBills, FeeAccrualSnapshot accrualSnapshot,
                                  String reconBillNo, String vendorCode, boolean fromAccrualPerspective) {
        this(matchedBills, accrualSnapshot, reconBillNo, vendorCode, fromAccrualPerspective, Collections.emptyMap(), null, false);
    }

    public DiffCalculationContext(List<StorageBillWide> matchedBills, FeeAccrualSnapshot accrualSnapshot,
                                  String reconBillNo, String vendorCode, boolean fromAccrualPerspective,
                                  Map<String, ReconDiffThresholdMetricDTO> thresholdConfig) {
        this(matchedBills, accrualSnapshot, reconBillNo, vendorCode, fromAccrualPerspective, thresholdConfig, null, false);
    }

    public DiffCalculationContext(List<StorageBillWide> matchedBills, FeeAccrualSnapshot accrualSnapshot,
                                  String reconBillNo, String vendorCode, boolean fromAccrualPerspective,
                                  Map<String, ReconDiffThresholdMetricDTO> thresholdConfig, BaseSystemGoods baseSystemGoods) {
        this(matchedBills, accrualSnapshot, reconBillNo, vendorCode, fromAccrualPerspective, thresholdConfig, baseSystemGoods, false);
    }

    public DiffCalculationContext(List<StorageBillWide> matchedBills, FeeAccrualSnapshot accrualSnapshot,
                                  String reconBillNo, String vendorCode, boolean fromAccrualPerspective,
                                  Map<String, ReconDiffThresholdMetricDTO> thresholdConfig, BaseSystemGoods baseSystemGoods,
                                  boolean hasError) {
        this.matchedBills = matchedBills != null ? matchedBills : new ArrayList<>();
        this.accrualSnapshot = accrualSnapshot;
        this.reconBillNo = reconBillNo;
        this.vendorCode = vendorCode;
        this.fromAccrualPerspective = fromAccrualPerspective;
        this.thresholdConfig = thresholdConfig != null ? thresholdConfig : Collections.emptyMap();
        this.baseSystemGoods = baseSystemGoods;
        this.hasError = hasError;
    }

    public List<StorageBillWide> getMatchedBills() {
        return matchedBills;
    }

    public FeeAccrualSnapshot getAccrualSnapshot() {
        return accrualSnapshot;
    }

    public String getReconBillNo() {
        return reconBillNo;
    }

    public String getVendorCode() {
        return vendorCode;
    }

    public boolean isFromAccrualPerspective() {
        return fromAccrualPerspective;
    }

    public Map<String, ReconDiffThresholdMetricDTO> getThresholdConfig() {
        return thresholdConfig;
    }

    public BaseSystemGoods getBaseSystemGoods() {
        return baseSystemGoods;
    }

    public boolean isHasError() {
        return hasError;
    }
}

