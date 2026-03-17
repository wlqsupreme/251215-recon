package org.bsq.tms.fee.modules.base.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.bsq.tms.fee.modules.base.domain.entity.BaseWarehouse;

import java.util.List;

/**
 * TMS仓库表 Mapper接口
 *
 * @author tms
 * @since 2024-10-09
 */
@Mapper
public interface BaseWarehouseMapper extends BaseMapper<BaseWarehouse> {


    /**
     * 仓库信息列表查询（自定义SQL + MyBatis-Plus分页）
     *
     * @return 分页结果（返回DTO，包含实体字段+关联表字段）
     */
    List<BaseWarehouse> queryWarehouseList(@Param("warehouseCode") String warehouseCode);
}

