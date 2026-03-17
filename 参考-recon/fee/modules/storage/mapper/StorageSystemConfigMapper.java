package org.bsq.tms.fee.modules.storage.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.bsq.tms.fee.modules.storage.domain.entity.StorageSystemConfig;

/**
 * @author linyinghao
 * @description 针对表【storage_system_config(系统配置表)】的数据库操作Mapper
 * @createDate 2025-10-12 13:20:36
 * @Entity org.bsq.tms.modules.storage.domain.entity.StorageSystemConfig
 */
@Mapper
public interface StorageSystemConfigMapper extends BaseMapper<StorageSystemConfig> {

}




