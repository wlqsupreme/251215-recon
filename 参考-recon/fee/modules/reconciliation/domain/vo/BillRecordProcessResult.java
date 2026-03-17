package org.bsq.tms.fee.modules.reconciliation.domain.vo;

import org.bsq.tms.fee.modules.reconciliation.processor.BillNoResolver;
import org.bsq.tms.fee.modules.storage.domain.entity.StorageBillWide;

import java.util.Map;

/**
 * 账单记录处理结果
 */
public class BillRecordProcessResult {
    private final boolean success;
    private final BillNoResolver.BillNoResult billNoResult;
    private final Map<Long, String> accrualFieldMap;
    private final StorageBillWide bill;
    private final boolean needFailureRecord; // 是否需要记录失败（true-需要业务检查的失败，false-正常跳过）
    private final String errorReason; // 错误原因（失败时使用）


    public BillRecordProcessResult(boolean success, BillNoResolver.BillNoResult billNoResult,
                                  Map<Long, String> accrualFieldMap, StorageBillWide bill, boolean needFailureRecord) {
        this(success, billNoResult, accrualFieldMap, bill, needFailureRecord, null);
    }

    public BillRecordProcessResult(boolean success, BillNoResolver.BillNoResult billNoResult,
                                  Map<Long, String> accrualFieldMap, StorageBillWide bill, boolean needFailureRecord, String errorReason) {
        this.success = success;
        this.billNoResult = billNoResult;
        this.accrualFieldMap = accrualFieldMap;
        this.bill = bill;
        this.needFailureRecord = needFailureRecord;
        this.errorReason = errorReason;
    }

    public boolean isSuccess() {
        return success;
    }

    public BillNoResolver.BillNoResult getBillNoResult() {
        return billNoResult;
    }

    public Map<Long, String> getAccrualFieldMap() {
        return accrualFieldMap;
    }

    public StorageBillWide getBill() {
        return bill;
    }

    public boolean isNeedFailureRecord() {
        return needFailureRecord;
    }

    public String getErrorReason() {
        return errorReason;
    }

}

