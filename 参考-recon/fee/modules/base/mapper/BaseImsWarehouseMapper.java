package org.bsq.tms.fee.modules.base.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.bsq.tms.fee.modules.base.domain.entity.BaseImsWarehouse;

/**
 * IMS仓库信息表 Mapper
 */
@Mapper
public interface BaseImsWarehouseMapper extends BaseMapper<BaseImsWarehouse> {
}

