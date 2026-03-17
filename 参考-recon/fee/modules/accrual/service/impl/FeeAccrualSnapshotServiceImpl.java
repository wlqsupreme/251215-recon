package org.bsq.tms.fee.modules.accrual.service.impl;

import java.util.Date;
import java.util.List;

import org.bsq.tms.fee.modules.accrual.domain.entity.FeeAccrualSnapshot;
import org.bsq.tms.fee.modules.accrual.service.FeeAccrualSnapshotService;
import org.bsq.tms.fee.modules.accrual.mapper.FeeAccrualSnapshotMapper;
import org.springframework.stereotype.Service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;

/**
* @author linyinghao
* @description 针对表【fee_accrual_snapshot(费用计提快照表)】的数据库操作Service实现
* @createDate 2025-11-10 10:28:48
*/
@Service
public class FeeAccrualSnapshotServiceImpl extends ServiceImpl<FeeAccrualSnapshotMapper, FeeAccrualSnapshot>
    implements FeeAccrualSnapshotService {

    @Override
    public String getLastUpdateTime() {

        return this.baseMapper.getLastUpdateTime();
    }

    @Override
    public List<FeeAccrualSnapshot> getListByBillingDate(Date startOfDay, Date endOfDay) {

        return baseMapper.selectList(new LambdaQueryWrapper<FeeAccrualSnapshot>()
            .between(FeeAccrualSnapshot::getBillingDate, startOfDay, endOfDay));
    }

    @Override
    public void updateReconciledFlag(Long snapshotId, Integer status) {
        if (snapshotId == null || status == null) {
            return;
        }
        Date now = new Date();
        LambdaUpdateWrapper<FeeAccrualSnapshot> wrapper = new LambdaUpdateWrapper<>();
        wrapper.eq(FeeAccrualSnapshot::getId, snapshotId)
                .set(FeeAccrualSnapshot::getReconciledFlag, status)
                .set(FeeAccrualSnapshot::getReconciledTime, now);
        this.update(wrapper);
    }
}




