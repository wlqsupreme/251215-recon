package org.bsq.tms.fee.modules.base.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.bsq.tms.fee.modules.base.domain.entity.BaseSystemGoodsModelRelation;

import java.util.List;
import java.util.Set;

/**
 * 系统商品SKU老型号关联表 Mapper接口
 *
 * @author tms
 * @since 2024-12-14
 */
@Mapper
public interface BaseSystemGoodsModelRelationMapper extends BaseMapper<BaseSystemGoodsModelRelation> {

    /**
     * 根据系统SKU和国家列表批量查询老型号映射
     *
     * @param systemSkuCountryPairs 系统SKU和国家的组合集合，格式：systemSku|country
     * @return 老型号映射关系列表
     */
    List<BaseSystemGoodsModelRelation> queryModelMappingBySkuAndCountry(@Param("skuCountryPairs") Set<String> systemSkuCountryPairs);
}
