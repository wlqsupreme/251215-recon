package org.bsq.tms.fee.modules.storage.service;

import org.bsq.tms.fee.modules.storage.domain.entity.StorageBillRentWide;
import org.bsq.tms.fee.modules.storage.domain.entity.StorageBillWide;

import java.util.Date;
import java.util.List;

/**
 * 账单/仓租归档业务服务
 * 
 * @author linyinghao
 */
public interface StorageBillArchiveService {

    /**
     * 批量归档账单数据
     * 
     * @param pendingRecords 待归档的账单记录
     * @param archiveBatchId 归档批次ID
     * @param archiveTime 归档时间
     * @return 归档的记录数
     */
    Integer archiveBillWideBatch(List<StorageBillWide> pendingRecords, String archiveBatchId, Date archiveTime);

    /**
     * 批量归档仓租数据
     * 
     * @param pendingRecords 待归档的仓租记录
     * @param archiveBatchId 归档批次ID
     * @param archiveTime 归档时间
     * @return 归档的记录数
     */
    Integer archiveRentWideBatch(List<StorageBillRentWide> pendingRecords, String archiveBatchId, Date archiveTime);
}

