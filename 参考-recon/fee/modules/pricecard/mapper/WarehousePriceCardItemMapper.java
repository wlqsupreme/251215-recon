package org.bsq.tms.fee.modules.pricecard.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.bsq.tms.fee.modules.pricecard.domain.entity.WarehousePriceCardItem;

/**
 * 仓库价卡费用项明细表 Mapper 接口
 */
@Mapper
public interface WarehousePriceCardItemMapper extends BaseMapper<WarehousePriceCardItem> {

}

