package org.bsq.tms.fee.modules.reconciliation.service;

import org.bsq.tms.fee.modules.reconciliation.domain.entity.ReconAccrualView;
import org.bsq.tms.fee.modules.reconciliation.domain.entity.ReconAccrualViewArchive;
import com.baomidou.mybatisplus.extension.service.IService;

import java.util.List;

/**
* @author linyinghao
* @description 针对表【recon_accrual_view_archive(对账结果视图-计提视角)】的数据库操作Service
* @createDate 2025-12-11 20:12:17
*/
public interface ReconAccrualViewArchiveService extends IService<ReconAccrualViewArchive> {

    /**
     * 归档单个批次（独立事务）
     * <p>
     * 注意：此方法必须通过代理调用才能确保事务生效
     * 
     * @param pendingRecords 待归档记录
     * @return 归档的记录数
     */
    int archiveBatch(List<ReconAccrualView> pendingRecords);
}
