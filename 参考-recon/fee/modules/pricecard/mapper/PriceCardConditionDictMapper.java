package org.bsq.tms.fee.modules.pricecard.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.bsq.tms.fee.modules.pricecard.domain.entity.PriceCardConditionDict;

/**
 * 价卡计费条件字典表 Mapper 接口
 */
@Mapper
public interface PriceCardConditionDictMapper extends BaseMapper<PriceCardConditionDict> {

}

