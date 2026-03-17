package org.bsq.tms.fee.modules.ecang.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.bsq.tms.fee.modules.ecang.domain.entity.EcChannelWarehouseBind;

import java.util.List;

/**
 * 易仓仓库渠道映射 Mapper接口
 */
@Mapper
public interface EcChannelWarehouseBindMapper extends BaseMapper<EcChannelWarehouseBind> {

    /**
     * 根据仓库代码查询易仓渠道列表
     *
     * @param warehouseCode 仓库代码
     * @return 易仓渠道列表
     */
    List<String> selectEcChannelsByWarehouseCode(@Param("warehouseCode") String warehouseCode, @Param("carrier")String carrier);

    /**
     * 根据仓库代码查询渠道绑定列表
     *
     * @param warehouseCode 仓库代码
     * @return 渠道绑定列表
     */
    List<EcChannelWarehouseBind> selectByWarehouseCode(@Param("warehouseCode") String warehouseCode);
}

