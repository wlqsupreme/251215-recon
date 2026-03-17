package org.bsq.tms.fee.modules.reconciliation.service;

import org.bsq.tms.fee.modules.reconciliation.domain.dto.ReconReconcileRequest;
import org.bsq.tms.fee.modules.reconciliation.domain.dto.ReconTaskMessage;

import java.util.List;

/**
 * 对账触发服务
 */
public interface ReconTriggerAppService {

    /**
     * 触发计提对账
     * @param message 对账任务消息，包含快照ID列表等参数
     */
    void triggerAccrualReconciliation(ReconTaskMessage message);

    /**
     * 触发账单对账
     * @param message 对账任务消息，包含账单ID列表、发票号列表等参数
     */
    void triggerBillReconciliation(ReconTaskMessage message);

    /**
     * 标记计提归档
     * 在当前事务中执行，保证强一致性：对账归档失败会导致整个事务回滚
     * @param snapshotIds 计提快照ID列表
     */
    void markAccrualForArchive(List<Long> snapshotIds);

    /**
     * 标记账单归档
     * 在当前事务中执行，保证强一致性：对账归档失败会导致整个事务回滚
     * @param billIds 账单ID列表
     */
    void markBillForArchive(List<Long> billIds);

    /**
     * 根据条件重新对账
     * 将符合条件的账单记录的对账标识改为待对账，并分批发送MQ
     * @param request 重新对账请求参数，包含服务商、发票号、sheet名称列表
     */
    void reconcileByCondition(ReconReconcileRequest request);
}
