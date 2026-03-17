package org.bsq.tms.fee.modules.base.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.bsq.tms.fee.modules.base.domain.entity.BaseShippingMethod;

/**
 * 渠道-运输方式 Mapper 接口
 *
 * @author tms
 * @since 2025-11-21
 */
@Mapper
public interface BaseShippingMethodMapper extends BaseMapper<BaseShippingMethod> {

}

