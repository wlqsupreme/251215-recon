package org.bsq.tms.fee.modules.base.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.bsq.tms.fee.modules.base.domain.entity.BaseOverseasSku;
import org.bsq.tms.fee.modules.base.domain.vo.WarehouseOverseasSkuPair;

import java.util.List;

/**
 * 海外仓sku基础数据 Mapper 接口
 */
@Mapper
public interface BaseOverseaSkuMapper extends BaseMapper<BaseOverseasSku> {

    /**
     * 根据仓库代码和海外仓SKU列表批量查询
     * 
     * @param warehouseCode 仓库代码
     * @param overseasSkus 海外仓SKU列表
     * @return 海外仓SKU列表
     */
    List<BaseOverseasSku> selectByWarehouseCodeAndOverseasSkus(@Param("overseasSkus") List<String> overseasSkus);

    /**
     * 根据多个仓库代码和海外仓SKU组合批量查询
     * 
     * @param warehouseOverseasSkuPairs 仓库代码和海外仓SKU的组合列表
     * @return 海外仓SKU列表
     */
    List<BaseOverseasSku> selectByWarehouseOverseasSkuPairs(@Param("pairs") List<WarehouseOverseasSkuPair> warehouseOverseasSkuPairs);

    /**
     * 通过 warehouse_code 和 item 批量查询（用于计提对账：item -> sku）
     * 
     * @param pairs warehouse_code 和 item 的组合列表（pair.warehouseCode 为 warehouse_code，pair.overseasSku 为 item）
     * @return 海外仓SKU列表
     */
    List<BaseOverseasSku> selectByWarehouseCodeAndItems(@Param("pairs") List<WarehouseOverseasSkuPair> pairs);

}
