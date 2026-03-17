package org.bsq.tms.fee.modules.accrual.service.impl;

import java.util.Date;
import java.util.List;

import org.bsq.tms.fee.modules.accrual.domain.dto.AccrualExportRequest;
import org.bsq.tms.fee.modules.accrual.domain.dto.AccrualSnapshotQueryRequest;
import org.bsq.tms.fee.modules.accrual.domain.entity.FeeAccrualDetail;
import org.bsq.tms.fee.modules.accrual.domain.vo.AccrualDetailListVO;
import org.bsq.tms.fee.modules.accrual.domain.vo.AccrualStatisticsVO;
import org.bsq.tms.fee.modules.accrual.mapper.FeeAccrualDetailMapper;
import org.bsq.tms.fee.modules.accrual.service.FeeAccrualDetailService;
import org.springframework.stereotype.Service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;

/**
* @author linyinghao
* @description 针对表【fee_accrual_detail(费用计提分摊明细表)】的数据库操作Service实现
* @createDate 2025-11-10 10:28:48
*/
@Service
public class FeeAccrualDetailServiceImpl extends ServiceImpl<FeeAccrualDetailMapper, FeeAccrualDetail>
    implements FeeAccrualDetailService{

    @Override
    public IPage<AccrualDetailListVO> pageDetailList(Page<AccrualDetailListVO> page,
        AccrualSnapshotQueryRequest request) {
        return baseMapper.pageDetailList(page, request);
    }

    @Override
    public List<AccrualDetailListVO> listDetailForExport(AccrualSnapshotQueryRequest request) {
        return baseMapper.listDetailForExport(request);
    }

    @Override
    public AccrualStatisticsVO getStatistics(AccrualSnapshotQueryRequest request) {
        return baseMapper.getStatistics(request);
    }

    @Override
    public List<FeeAccrualDetail> getListByOrderNos(List<String> orderNoS) {
        return baseMapper.selectList(new LambdaQueryWrapper<FeeAccrualDetail>()
            .in(FeeAccrualDetail::getPlatformOrderNo, orderNoS).or().in(FeeAccrualDetail::getSystemOutboundNo, orderNoS)
            .or().in(FeeAccrualDetail::getOverseasOrderNo, orderNoS)); // 第三个订单字段
    }

    @Override
    public void updateReconciledFlag(Long accrualDetailId, Integer status, Integer issueFlag, String issueType) {
        if (accrualDetailId == null || status == null) {
            return;
        }
        Date now = new Date();
        LambdaUpdateWrapper<FeeAccrualDetail> wrapper = new LambdaUpdateWrapper<>();
        wrapper.eq(FeeAccrualDetail::getId, accrualDetailId)
                .set(FeeAccrualDetail::getReconciledFlag, status)
                .set(FeeAccrualDetail::getReconciledTime, now);
        if (issueFlag != null) {
            wrapper.set(FeeAccrualDetail::getIssueFlag, issueFlag);
        }
        if (issueType != null) {
            wrapper.set(FeeAccrualDetail::getIssueType, issueType);
        }
        this.update(wrapper);
    }

    @Override
    public boolean isAllDetailsReconciled(Long snapshotId) {
        if (snapshotId == null) {
            return false;
        }
        
        // 查询快照下所有明细（FeeAccrualDetail表没有逻辑删除字段）
        long totalCount = this.count(new LambdaQueryWrapper<FeeAccrualDetail>()
                .eq(FeeAccrualDetail::getSnapshotId, snapshotId));
        
        if (totalCount == 0) {
            // 如果没有明细，认为已完成（避免空快照一直处于待对账状态）
            return true;
        }
        
        // 查询已对账的明细数量（reconciled_flag = 1）
        long reconciledCount = this.count(new LambdaQueryWrapper<FeeAccrualDetail>()
                .eq(FeeAccrualDetail::getSnapshotId, snapshotId)
                .eq(FeeAccrualDetail::getReconciledFlag, 1));
        
        return totalCount == reconciledCount;
    }
}




