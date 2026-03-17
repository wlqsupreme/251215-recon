package org.bsq.tms.fee.modules.accrual.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.bsq.tms.fee.modules.accrual.domain.entity.FeeAccrualManualEntry;
import org.bsq.tms.fee.modules.accrual.service.FeeAccrualManualEntryService;
import org.bsq.tms.fee.modules.accrual.mapper.FeeAccrualManualEntryMapper;
import org.springframework.stereotype.Service;

/**
* @author linyinghao
* @description 针对表【fee_accrual_manual_entry(费用计提补录单头表)】的数据库操作Service实现
* @createDate 2025-11-10 10:28:48
*/
@Service
public class FeeAccrualManualEntryServiceImpl extends ServiceImpl<FeeAccrualManualEntryMapper, FeeAccrualManualEntry>
    implements FeeAccrualManualEntryService{

}




