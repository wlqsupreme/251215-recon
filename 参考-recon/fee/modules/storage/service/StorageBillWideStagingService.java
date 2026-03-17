package org.bsq.tms.fee.modules.storage.service;

import com.baomidou.mybatisplus.extension.service.IService;
import org.bsq.tms.fee.modules.storage.domain.entity.StorageBillWideStaging;
import org.bsq.tms.fee.modules.storage.processor.StorageBillImportLoadService;

import java.util.List;

/**
* @author linyinghao
* @description 针对表【storage_bill_wide_staging(统一账单中间表)】的数据库操作Service
* @createDate 2025-11-26 20:34:04
*/
public interface StorageBillWideStagingService extends IService<StorageBillWideStaging> {

    /**
     * 更新recordId对应记录状态（仅更新PENDING状态的记录）
     */
    void updatePendingStatusByRecordId(Long recordId, String status);

    /**
     * 批量迁移数据并更新状态（事务方法）
     * @return 新创建的账单ID列表
     */
    List<Long> migrateBatch(List<StorageBillWideStaging> stagingList);

    /**
     * 废弃旧记录：将指定recordId的PENDING和DRAFT状态记录标记为ABANDONED
     */
    void markOldRecordsAsAbandoned(Long recordId);

    /**
     * 将DRAFT状态记录更新为指定状态（原子性操作）
     */
    void updateDraftStatus(Long recordId, StorageBillImportLoadService.ProcessStatus targetStatus);

    /**
     * 获取处于PENDING状态且满足时间阈值的recordId列表
     */
    List<Long> findPendingRecordIds(int limit);

    /**
     * 在独立事务中批量插入数据，确保立即提交
     * 用于导入流程，确保每批数据立即提交，后续状态更新时可以查询到
     */
    boolean saveBatchInNewTransaction(List<StorageBillWideStaging> list);

}
