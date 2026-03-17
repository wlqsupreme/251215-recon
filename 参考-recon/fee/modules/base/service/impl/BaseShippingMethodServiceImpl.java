package org.bsq.tms.fee.modules.base.service.impl;

import java.util.List;
import java.util.Set;

import org.bsq.tms.fee.common.enums.StatusEnum;
import org.bsq.tms.fee.modules.base.domain.entity.BaseShippingMethod;
import org.bsq.tms.fee.modules.base.mapper.BaseShippingMethodMapper;
import org.bsq.tms.fee.modules.base.service.IBaseShippingMethodService;
import org.springframework.stereotype.Service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;

import lombok.extern.slf4j.Slf4j;

/**
 * 渠道-运输方式 Service实现类
 *
 * @author tms
 * @since 2025-11-21
 */
@Slf4j
@Service
public class BaseShippingMethodServiceImpl extends ServiceImpl<BaseShippingMethodMapper, BaseShippingMethod>
    implements IBaseShippingMethodService {

    @Override
    public List<BaseShippingMethod> getBySmCodes(Set<String> smCodes) {

        LambdaQueryWrapper<BaseShippingMethod> wrapper = new LambdaQueryWrapper<>();
        wrapper.in(BaseShippingMethod::getSmCode, smCodes).eq(BaseShippingMethod::getStatus,
            StatusEnum.ENABLED.getCode());
        return baseMapper.selectList(wrapper);
    }
}
