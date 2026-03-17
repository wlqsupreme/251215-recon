package org.bsq.tms.fee.modules.storage.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.bsq.tms.fee.modules.storage.domain.entity.StorageBillImportUserConfig;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;

/**
* @author linyinghao
* @description 针对表【storage_bill_import_user_config(仓租/账单导入用户配置)】的数据库操作Mapper
* @createDate 2025-11-18 10:29:02
* @Entity org.bsq.tms.modules.accrual.domain.entity.StorageBillImportUserConfig
*/
@Mapper
public interface StorageBillImportUserConfigMapper extends BaseMapper<StorageBillImportUserConfig> {

}




