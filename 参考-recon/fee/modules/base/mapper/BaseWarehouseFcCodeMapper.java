package org.bsq.tms.fee.modules.base.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.bsq.tms.fee.modules.base.domain.entity.BaseWarehouseFcCode;

/**
 * @author linyinghao
 * @description 针对表【base_warehouse_fc_code(仓库 FC Code 信息表)】的数据库操作Mapper
 * @createDate 2025-10-16 18:27:53
 * @Entity org.bsq.tms.base.entity.BaseWarehouseFcCode
 */
@Mapper
public interface BaseWarehouseFcCodeMapper extends BaseMapper<BaseWarehouseFcCode> {

}




