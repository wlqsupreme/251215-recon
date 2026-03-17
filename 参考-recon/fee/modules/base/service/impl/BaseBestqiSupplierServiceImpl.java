package org.bsq.tms.fee.modules.base.service.impl;

import java.util.Collection;
import java.util.List;

import org.bsq.tms.fee.common.enums.YesNoEnum;
import org.bsq.tms.fee.modules.base.service.IBaseBestqiSupplierService;
import org.bsq.tms.fee.modules.base.domain.entity.BaseBestqiSupplier;
import org.bsq.tms.fee.modules.base.mapper.BaseBestqiSupplierMapper;
import org.springframework.stereotype.Service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class BaseBestqiSupplierServiceImpl extends ServiceImpl<BaseBestqiSupplierMapper, BaseBestqiSupplier>
    implements IBaseBestqiSupplierService {

    @Override
    public List<BaseBestqiSupplier> getBySupplierListCode(Collection<String> supplierCode) {
        LambdaQueryWrapper<BaseBestqiSupplier> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.in(BaseBestqiSupplier::getCode, supplierCode).eq(BaseBestqiSupplier::getIsDeleted,
            YesNoEnum.NO.getCode());
        return baseMapper.selectList(queryWrapper);
    }
}
