package org.bsq.tms.fee.modules.accrual.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.fee.modules.accrual.domain.entity.FeeAccrualQualityIssue;
import org.bsq.tms.fee.modules.accrual.mapper.FeeAccrualQualityIssueMapper;
import org.bsq.tms.fee.modules.accrual.service.IFeeAccrualQualityIssueService;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 费用计提质量异常 Service实现类
 *
 * @author tms
 * @since 2025-11-25
 */
@Slf4j
@Service
public class FeeAccrualQualityIssueServiceImpl 
        extends ServiceImpl<FeeAccrualQualityIssueMapper, FeeAccrualQualityIssue>
        implements IFeeAccrualQualityIssueService {

    @Override
    public List<FeeAccrualQualityIssue> listByDetailId(Long detailId) {
        LambdaQueryWrapper<FeeAccrualQualityIssue> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(FeeAccrualQualityIssue::getDetailId, detailId)
               .orderByDesc(FeeAccrualQualityIssue::getCreatedTime);
        return this.list(wrapper);
    }

    @Override
    public List<FeeAccrualQualityIssue> listByTaskId(String taskId) {
        LambdaQueryWrapper<FeeAccrualQualityIssue> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(FeeAccrualQualityIssue::getTaskId, taskId)
               .orderByDesc(FeeAccrualQualityIssue::getCreatedTime);
        return this.list(wrapper);
    }

    @Override
    public List<FeeAccrualQualityIssue> listUnresolvedByType(String issueType) {
        LambdaQueryWrapper<FeeAccrualQualityIssue> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(FeeAccrualQualityIssue::getIssueType, issueType)
               .orderByDesc(FeeAccrualQualityIssue::getCreatedTime);
        return this.list(wrapper);
    }

    @Override
    public boolean markAsResolved(Long id, String resolvedBy) {
        LambdaUpdateWrapper<FeeAccrualQualityIssue> wrapper = new LambdaUpdateWrapper<>();
        wrapper.eq(FeeAccrualQualityIssue::getId, id)
               .set(FeeAccrualQualityIssue::getUpdatedTime, LocalDateTime.now());
        return this.update(wrapper);
    }
}

