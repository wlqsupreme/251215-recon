package org.bsq.tms.fee.modules.base.service;

import java.util.List;
import java.util.Set;

import org.bsq.tms.fee.modules.base.domain.entity.BaseCountry;

import com.baomidou.mybatisplus.extension.service.IService;

/**
 * 国家对应二字码的映射关系表 Service 接口
 *
 * @author tms
 * @since 2025-11-19
 */
public interface IBaseCountryService extends IService<BaseCountry> {

    /**
     * 根据国家二字码查询国家信息
     *
     * @param countryIso2 国家二字码
     * @return 国家信息
     */
    BaseCountry getByCountryIso2(String countryIso2);

    /**
     * 根据中文名称查询国家信息
     *
     * @param countryCn 国家中文名称
     * @return 国家信息
     */
    BaseCountry getByCountryCn(String countryCn);

    /**
     * 获取所有激活的国家列表
     *
     * @return 激活的国家列表
     */
    List<BaseCountry> listActiveCountries();

    /**
     * 根据国家列表查询国家信息
     * 
     * @param countryCodes
     * @return
     */
    List<BaseCountry> getByCountries(Set<String> countryCodes);
}
