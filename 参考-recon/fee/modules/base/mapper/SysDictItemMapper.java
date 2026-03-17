package org.bsq.tms.fee.modules.base.mapper;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.bsq.tms.fee.modules.base.domain.entity.SysDictItem;

/**
 * 字典项表 Mapper
 */
@Mapper
@DS("jeecg-boot")
public interface SysDictItemMapper extends BaseMapper<SysDictItem> {

}

