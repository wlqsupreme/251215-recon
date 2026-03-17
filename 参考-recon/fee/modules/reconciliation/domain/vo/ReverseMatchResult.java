package org.bsq.tms.fee.modules.reconciliation.domain.vo;

import org.bsq.tms.fee.modules.accrual.domain.entity.FeeAccrualDetail;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 反向匹配结果
 */
public class ReverseMatchResult {
    private final Set<Long> billIds;
    private final List<FeeAccrualDetail> errorAccruals;
    // 计提明细ID到账单ID列表的映射（匹配到的）
    private final Map<Long, List<Long>> accrualDetailIdToBillIdsMap;

    public ReverseMatchResult(Set<Long> billIds, List<FeeAccrualDetail> errorAccruals, Map<Long, List<Long>> accrualDetailIdToBillIdsMap) {
        this.billIds = billIds;
        this.errorAccruals = errorAccruals;
        this.accrualDetailIdToBillIdsMap = accrualDetailIdToBillIdsMap;
    }

    public Set<Long> getBillIds() {
        return billIds;
    }

    public List<FeeAccrualDetail> getErrorAccruals() {
        return errorAccruals;
    }

    public Map<Long, List<Long>> getAccrualDetailIdToBillIdsMap() {
        return accrualDetailIdToBillIdsMap;
    }
}

