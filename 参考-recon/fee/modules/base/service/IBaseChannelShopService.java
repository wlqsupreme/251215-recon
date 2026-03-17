package org.bsq.tms.fee.modules.base.service;

import com.baomidou.mybatisplus.extension.service.IService;
import org.bsq.tms.fee.modules.base.domain.dto.BaseChannelShopDTO;
import org.bsq.tms.fee.modules.base.domain.entity.BaseChannelShop;

import java.util.Collection;
import java.util.List;
import java.util.Set;

public interface IBaseChannelShopService extends IService<BaseChannelShop> {

    BaseChannelShop getByStoreCode(String storeCode);

    List<BaseChannelShop> getByCodes(Collection<String> shopCode);

    List<BaseChannelShopDTO> queryShopCompanyByShopCodes(Set<String> shopCodes);
}


