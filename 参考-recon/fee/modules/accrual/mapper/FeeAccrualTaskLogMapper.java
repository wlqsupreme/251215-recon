package org.bsq.tms.fee.modules.accrual.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.bsq.tms.fee.modules.accrual.domain.entity.FeeAccrualTaskLog;

/**
 * 费用计提任务日志 Mapper接口
 *
 * @author tms
 * @since 2025-11-25
 */
@Mapper
public interface FeeAccrualTaskLogMapper extends BaseMapper<FeeAccrualTaskLog> {

}

