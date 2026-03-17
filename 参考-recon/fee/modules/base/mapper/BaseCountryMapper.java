package org.bsq.tms.fee.modules.base.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.bsq.tms.fee.modules.base.domain.entity.BaseCountry;

/**
 * 国家对应二字码的映射关系表 Mapper 接口
 *
 * @author tms
 * @since 2025-11-19
 */
@Mapper
public interface BaseCountryMapper extends BaseMapper<BaseCountry> {


}
