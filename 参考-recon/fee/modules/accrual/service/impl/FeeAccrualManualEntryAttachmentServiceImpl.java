package org.bsq.tms.fee.modules.accrual.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.bsq.tms.fee.modules.accrual.domain.entity.FeeAccrualManualEntryAttachment;
import org.bsq.tms.fee.modules.accrual.mapper.FeeAccrualManualEntryAttachmentMapper;
import org.bsq.tms.fee.modules.accrual.service.FeeAccrualManualEntryAttachmentService;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * @author linyinghao
 * @description 针对表【fee_accrual_manual_entry_attachment(费用计提补录附件表)】的数据库操作Service实现
 * @createDate 2025-11-10 10:28:48
 */
@Service
public class FeeAccrualManualEntryAttachmentServiceImpl extends ServiceImpl<FeeAccrualManualEntryAttachmentMapper, FeeAccrualManualEntryAttachment>
        implements FeeAccrualManualEntryAttachmentService {

    @Override
    public List<FeeAccrualManualEntryAttachment> getListByDetailId(List<Long> detailIds) {

        return baseMapper.selectList(new LambdaQueryWrapper<FeeAccrualManualEntryAttachment>().in(FeeAccrualManualEntryAttachment::getDetailId, detailIds));
    }
}




