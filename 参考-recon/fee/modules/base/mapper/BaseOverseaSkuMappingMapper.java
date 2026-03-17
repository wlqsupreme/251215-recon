package org.bsq.tms.fee.modules.base.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.bsq.tms.fee.modules.base.domain.entity.BaseOverseaSkuMapping;

import java.util.List;

/**
 * 海外仓skuMapping关系表 Mapper 接口
 */
@Mapper
public interface BaseOverseaSkuMappingMapper extends BaseMapper<BaseOverseaSkuMapping> {

    /**
     * 根据海外仓SKU列表批量查询映射关系
     * 
     * @param overseasSkus 海外仓SKU列表
     * @return 映射关系列表
     */
    List<BaseOverseaSkuMapping> selectByOverseasSkus(@Param("overseasSkus") List<String> overseasSkus);

    /**
     * 根据Item列表批量查询映射关系
     * 
     * @param items Item列表
     * @return 映射关系列表
     */
    List<BaseOverseaSkuMapping> selectByItems(@Param("items") List<String> items);
}