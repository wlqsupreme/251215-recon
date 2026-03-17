package org.bsq.tms.fee.modules.accrual.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.bsq.tms.fee.modules.accrual.domain.entity.FeeAccrualManualEntryDetail;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;

/**
* @author linyinghao
* @description 针对表【fee_accrual_manual_entry_detail(费用计提补录明细表)】的数据库操作Mapper
* @createDate 2025-11-10 10:28:48
*/
@Mapper
public interface FeeAccrualManualEntryDetailMapper extends BaseMapper<FeeAccrualManualEntryDetail> {

}




