package org.bsq.tms.fee.modules.base.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import jakarta.annotation.Resource;
import lombok.RequiredArgsConstructor;
import org.bsq.tms.common.utils.BeanUtils;
import org.bsq.tms.fee.modules.base.domain.dto.BaseChannelShopDTO;
import org.bsq.tms.fee.modules.base.domain.entity.BaseChannelShop;
import org.bsq.tms.fee.modules.base.mapper.BaseChannelShopMapper;
import org.bsq.tms.fee.modules.base.service.IBaseChannelShopService;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.List;
import java.util.Set;

@Service
public class BaseChannelShopServiceImpl extends ServiceImpl<BaseChannelShopMapper, BaseChannelShop>
        implements IBaseChannelShopService {

    @Resource
    private BaseChannelShopMapper baseChannelShopMapper;

    @Override
    public BaseChannelShop getByStoreCode(String storeCode) {
        if(StrUtil.isEmpty(storeCode)){
            return null;
        }
        return baseMapper.selectOne(new LambdaQueryWrapper<BaseChannelShop>().eq(BaseChannelShop::getShopCode, storeCode)
                //.eq(BaseChannelShop::getStatus, "1")
                .eq(BaseChannelShop::getIsDeleted, 0));
    }

    @Override
    public List<BaseChannelShop> getByCodes(Collection<String> shopCode) {

        return baseMapper.selectList(new LambdaQueryWrapper<BaseChannelShop>()
                .in(CollUtil.isNotEmpty(shopCode), BaseChannelShop::getShopCode, shopCode)
                //.eq(BaseChannelShop::getStatus, "1")
                .eq(BaseChannelShop::getIsDeleted, 0));
    }

    @Override
    public List<BaseChannelShopDTO> queryShopCompanyByShopCodes(Set<String> shopCodes) {
        return baseChannelShopMapper.queryShopCompanyByShopCodes(shopCodes);
    }
}


