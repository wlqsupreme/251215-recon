package org.bsq.tms.fee.modules.base.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.bsq.tms.fee.modules.base.domain.dto.BaseChannelShopDTO;
import org.bsq.tms.fee.modules.base.domain.entity.BaseChannelShop;

import java.util.List;
import java.util.Set;

@Mapper
public interface BaseChannelShopMapper extends BaseMapper<BaseChannelShop> {

    List<BaseChannelShopDTO> queryShopCompanyByShopCodes(Set<String> shopCodes);
}


