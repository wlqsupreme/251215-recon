package org.bsq.tms.fee.modules.accrual.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.bsq.tms.fee.modules.accrual.domain.entity.FeeAccrualRuleRepository;

/**
 * 费用计提规则仓库 Mapper接口
 *
 * @author tms
 * @since 2025-11-25
 */
@Mapper
public interface FeeAccrualRuleRepositoryMapper extends BaseMapper<FeeAccrualRuleRepository> {

}

