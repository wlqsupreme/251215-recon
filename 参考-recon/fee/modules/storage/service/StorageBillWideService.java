package org.bsq.tms.fee.modules.storage.service;

import com.baomidou.mybatisplus.extension.service.IService;
import org.bsq.tms.fee.modules.storage.domain.entity.StorageBillWide;

import java.util.List;

/**
 * @author linyinghao
 * @description 针对表【storage_bill_wide(统一账单宽表)】的数据库操作Service
 * @createDate 2025-10-10 17:41:44
 */
public interface StorageBillWideService extends IService<StorageBillWide> {

    /**
     * 标记相同recordId的旧记录为待归档
     * 
     * @param recordIds 记录ID集合
     */
    void markOldRecordsAsPendingArchive(List<Long> recordIds);

    /**
     * 更新账单对账标记
     * 
     * @param billId 账单ID
     * @param status 对账状态：0-未对账，1-已对账
     */
    void updateReconciledFlag(Long billId, Integer status);

    /**
     * 根据recordId列表查询对应的账单ID列表
     * 
     * @param recordIds 记录ID列表
     * @return 账单ID列表
     */
    List<Long> queryBillIdsByRecordIds(List<Long> recordIds);
}
