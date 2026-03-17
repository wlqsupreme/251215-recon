package org.bsq.tms.fee.modules.pricecard.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.bsq.tms.fee.modules.pricecard.domain.entity.PriceCardBinding;

/**
 * 价卡-仓库/服务商绑定表 Mapper 接口
 */
@Mapper
public interface PriceCardBindingMapper extends BaseMapper<PriceCardBinding> {
    
    /**
     * 物理删除指定价卡ID和卡片类型的绑定关系
     * @param priceCardId 价卡ID
     * @param cardType 卡片类型
     * @return 删除的记录数
     */
    int deleteByPriceCardIdAndCardType(@Param("priceCardId") Long priceCardId, @Param("cardType") String cardType);
}