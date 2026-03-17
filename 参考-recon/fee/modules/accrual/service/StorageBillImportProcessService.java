package org.bsq.tms.fee.modules.accrual.service;

import org.bsq.tms.fee.common.enums.StorageBillImportEnums;

/**
 * 账单/仓租导入处理业务服务
 * 
 * @author linyinghao
 */
public interface StorageBillImportProcessService {

    /**
     * 原子性更新状态为处理中（实现分布式锁）
     * 通过 WHERE process_status = 'PENDING' 条件，确保只有PENDING状态的记录才能被更新
     * 
     * @param recordId 记录ID
     * @return 是否更新成功
     */
    boolean updateStatusToProcessing(Long recordId);

    /**
     * 更新处理状态
     * 
     * @param recordId 记录ID
     * @param status 新状态
     */
    void updateProcessStatus(Long recordId, StorageBillImportEnums.ProcessStatus status);

    /**
     * 更新记录状态和异常摘要
     * 
     * @param recordId 记录ID
     * @param processStatus 处理状态
     * @param exceptionSummary 异常摘要
     */
    void updateRecordStatus(Long recordId, String processStatus, String exceptionSummary);
}

