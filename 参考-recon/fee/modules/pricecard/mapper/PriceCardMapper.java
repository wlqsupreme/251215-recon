package org.bsq.tms.fee.modules.pricecard.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.bsq.tms.fee.modules.pricecard.domain.dto.ModelInfoDTO;
import org.bsq.tms.fee.modules.pricecard.domain.dto.WarehouseConfigDTO;
import org.bsq.tms.fee.modules.pricecard.domain.entity.PriceCard;

import java.util.List;

/**
 * 价卡主表 Mapper 接口
 */
@Mapper
public interface PriceCardMapper extends BaseMapper<PriceCard> {
    
    List<ModelInfoDTO> queryModelList(@Param("model")String model);
    
    /**
     * 查询价卡绑定的仓库配置信息
     * 
     * @param priceCardId 价卡ID
     * @return 仓库配置列表
     */
    List<WarehouseConfigDTO> queryWarehouseConfigsByPriceCardId(@Param("priceCardId") Long priceCardId);

    /**
     * 查询Toc价卡
     *
     * @param warehouseCode 仓库编码
     * @return Toc价卡
     */
    PriceCard queryTocPriceCardByWarehouseCode(String warehouseCode);
}

