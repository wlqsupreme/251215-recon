package org.bsq.tms.fee.modules.storage.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.bsq.tms.fee.modules.storage.domain.entity.StorageBillWide;

/**
 * @author linyinghao
 * @description 针对表【storage_bill_wide(统一账单宽表)】的数据库操作Mapper
 * @createDate 2025-10-10 17:41:44
 * @Entity org.bsq.tms.modules.storage.domain.entity.StorageBillWide
 */
@Mapper
public interface StorageBillWideMapper extends BaseMapper<StorageBillWide> {

}




