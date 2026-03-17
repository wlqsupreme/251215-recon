package org.bsq.tms.fee.modules.accrual.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.bsq.tms.fee.modules.accrual.domain.entity.FeeAccrualRecord;

/**
 * 费用计提记录表 Mapper
 */
@Mapper
public interface FeeAccrualRecordMapper extends BaseMapper<FeeAccrualRecord> {
}

