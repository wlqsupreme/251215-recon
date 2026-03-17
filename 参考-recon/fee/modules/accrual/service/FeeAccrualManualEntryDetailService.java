package org.bsq.tms.fee.modules.accrual.service;

import com.baomidou.mybatisplus.extension.service.IService;
import org.bsq.tms.fee.modules.accrual.domain.entity.FeeAccrualManualEntryDetail;

import java.util.List;

/**
* @author linyinghao
* @description 针对表【fee_accrual_manual_entry_detail(费用计提补录明细表)】的数据库操作Service
* @createDate 2025-11-10 10:28:48
*/
public interface FeeAccrualManualEntryDetailService extends IService<FeeAccrualManualEntryDetail> {

    List<FeeAccrualManualEntryDetail> getDetailListByEntryId(Long entryId);
}
