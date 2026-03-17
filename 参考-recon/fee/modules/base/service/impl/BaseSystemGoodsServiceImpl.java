package org.bsq.tms.fee.modules.base.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.RequiredArgsConstructor;
import org.bsq.tms.fee.modules.base.domain.entity.BaseSystemGoods;
import org.bsq.tms.fee.modules.base.mapper.BaseSystemGoodsMapper;
import org.bsq.tms.fee.modules.base.service.IBaseSystemGoodsService;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class BaseSystemGoodsServiceImpl extends ServiceImpl<BaseSystemGoodsMapper, BaseSystemGoods>
        implements IBaseSystemGoodsService {
}


