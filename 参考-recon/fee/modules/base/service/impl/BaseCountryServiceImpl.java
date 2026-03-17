package org.bsq.tms.fee.modules.base.service.impl;

import java.util.List;
import java.util.Set;

import org.bsq.tms.fee.common.enums.YesNoEnum;
import org.bsq.tms.fee.modules.base.domain.entity.BaseCountry;
import org.bsq.tms.fee.modules.base.mapper.BaseCountryMapper;
import org.bsq.tms.fee.modules.base.service.IBaseCountryService;
import org.springframework.stereotype.Service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;

import lombok.RequiredArgsConstructor;

/**
 * 国家对应二字码的映射关系表 Service 实现类
 *
 * @author tms
 * @since 2025-11-19
 */
@Service
@RequiredArgsConstructor
public class BaseCountryServiceImpl extends ServiceImpl<BaseCountryMapper, BaseCountry>
    implements IBaseCountryService {

    @Override
    public BaseCountry getByCountryIso2(String countryIso2) {
        LambdaQueryWrapper<BaseCountry> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(BaseCountry::getCountryIso2, countryIso2)
            .eq(BaseCountry::getIsActive, YesNoEnum.YES.getCode());
        return baseMapper.selectOne(queryWrapper);
    }

    @Override
    public BaseCountry getByCountryCn(String countryCn) {
        LambdaQueryWrapper<BaseCountry> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(BaseCountry::getCountryCn, countryCn)
            .eq(BaseCountry::getIsActive, YesNoEnum.YES.getCode());
        return baseMapper.selectOne(queryWrapper);
    }

    @Override
    public List<BaseCountry> listActiveCountries() {
        LambdaQueryWrapper<BaseCountry> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(BaseCountry::getIsActive, YesNoEnum.YES.getCode())
            .orderByAsc(BaseCountry::getCountryEn);
        return baseMapper.selectList(queryWrapper);
    }

    @Override
    public List<BaseCountry> getByCountries(Set<String> countryCodes) {
        return baseMapper.selectList(new LambdaQueryWrapper<BaseCountry>().in(BaseCountry::getCountryIso2, countryCodes)
            .eq(BaseCountry::getIsActive, YesNoEnum.YES.getCode()).orderByDesc(BaseCountry::getId));
    }
}
