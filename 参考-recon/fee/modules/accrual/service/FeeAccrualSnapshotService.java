package org.bsq.tms.fee.modules.accrual.service;

import java.util.Date;
import java.util.List;

import org.bsq.tms.fee.modules.accrual.domain.entity.FeeAccrualSnapshot;

import com.baomidou.mybatisplus.extension.service.IService;

/**
* @author linyinghao
* @description 针对表【fee_accrual_snapshot(费用计提快照表)】的数据库操作Service
* @createDate 2025-11-10 10:28:48
*/
public interface FeeAccrualSnapshotService extends IService<FeeAccrualSnapshot> {

    String getLastUpdateTime();

    /**
     * 按账期查询
     * 
     * @param startOfDay
     * @param endOfDay
     * @return
     */
    List<FeeAccrualSnapshot> getListByBillingDate(Date startOfDay, Date endOfDay);

    /**
     * 更新计提快照对账标记
     * 
     * @param snapshotId 快照ID
     * @param status 对账状态：0-未对账，1-已对账
     */
    void updateReconciledFlag(Long snapshotId, Integer status);
}
