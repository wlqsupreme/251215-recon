package org.bsq.tms.fee.modules.accrual.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.bsq.tms.fee.modules.accrual.domain.entity.FeeAccrualManualEntryDetail;
import org.bsq.tms.fee.modules.accrual.service.FeeAccrualManualEntryDetailService;
import org.bsq.tms.fee.modules.accrual.mapper.FeeAccrualManualEntryDetailMapper;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * @author linyinghao
 * @description 针对表【fee_accrual_manual_entry_detail(费用计提补录明细表)】的数据库操作Service实现
 * @createDate 2025-11-10 10:28:48
 */
@Service
public class FeeAccrualManualEntryDetailServiceImpl extends ServiceImpl<FeeAccrualManualEntryDetailMapper, FeeAccrualManualEntryDetail>
        implements FeeAccrualManualEntryDetailService {

    @Override
    public List<FeeAccrualManualEntryDetail> getDetailListByEntryId(Long entryId) {

        return baseMapper.selectList(new LambdaQueryWrapper<FeeAccrualManualEntryDetail>()
                .eq(FeeAccrualManualEntryDetail::getEntryId, entryId));
    }
}




