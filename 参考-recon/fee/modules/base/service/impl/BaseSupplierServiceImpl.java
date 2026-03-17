package org.bsq.tms.fee.modules.base.service.impl;

import java.util.Collection;
import java.util.Collections;
import java.util.List;

import org.bsq.tms.fee.common.enums.StatusEnum;
import org.bsq.tms.fee.modules.base.domain.entity.BaseSupplier;
import org.bsq.tms.fee.modules.base.mapper.BaseSupplierMapper;
import org.bsq.tms.fee.modules.base.service.IBaseSupplierService;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;

import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;

/**
 * 易仓服务商 Service实现类
 *
 * @author tms
 * @since 2025-11-21
 */
@Slf4j
@Service
public class BaseSupplierServiceImpl extends ServiceImpl<BaseSupplierMapper, BaseSupplier>
    implements IBaseSupplierService {

    @Resource
    private BaseSupplierMapper baseSupplierMapper;

    @Override
    public List<BaseSupplier> getBySpCodes(Collection<String> spCodes) {
        if (CollectionUtils.isEmpty(spCodes)) {
            return Collections.emptyList();
        }

        LambdaQueryWrapper<BaseSupplier> wrapper = new LambdaQueryWrapper<>();
        wrapper.in(BaseSupplier::getSpCode, spCodes)
            .eq(BaseSupplier::getStatus, StatusEnum.ENABLED.getCode());
        return baseSupplierMapper.selectList(wrapper);
    }
}

