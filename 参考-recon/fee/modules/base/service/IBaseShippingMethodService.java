package org.bsq.tms.fee.modules.base.service;

import java.util.List;
import java.util.Set;

import org.bsq.tms.fee.modules.base.domain.entity.BaseShippingMethod;

import com.baomidou.mybatisplus.extension.service.IService;

/**
 * 渠道-运输方式 Service接口
 *
 * @author tms
 * @since 2025-11-21
 */
public interface IBaseShippingMethodService extends IService<BaseShippingMethod> {

    /**
     * 根据渠道编码批量查询运输方式
     *
     * @param smCodes 渠道编码集合
     * @return 运输方式列表
     */
    List<BaseShippingMethod> getBySmCodes(Set<String> smCodes);
}

