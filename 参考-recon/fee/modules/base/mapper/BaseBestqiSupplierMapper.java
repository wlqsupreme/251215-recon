package org.bsq.tms.fee.modules.base.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.bsq.tms.fee.modules.accrual.domain.dto.CarrierInfoDTO;
import org.bsq.tms.fee.modules.base.domain.entity.BaseBestqiSupplier;

/**
 * Bestqi 供应商 Mapper 接口
 *
 * @author tms
 * @since 2024-10-14
 */
@Mapper
public interface BaseBestqiSupplierMapper extends BaseMapper<BaseBestqiSupplier> {

    CarrierInfoDTO selectBaseBestqiSupplierIdByCarrierCode(@Param("carrierCode")String carrierCode);

    CarrierInfoDTO selectBaseBestqiSupplierIdByLogisticsSupplier(@Param("logisticsSupplier")String logisticsSupplier);
}

