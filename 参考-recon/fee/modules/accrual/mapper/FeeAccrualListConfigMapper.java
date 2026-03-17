package org.bsq.tms.fee.modules.accrual.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.bsq.tms.fee.modules.accrual.domain.entity.FeeAccrualListConfig;

/**
 * 费用计提列表字段配置 Mapper
 */
@Mapper
public interface FeeAccrualListConfigMapper extends BaseMapper<FeeAccrualListConfig> {
}

