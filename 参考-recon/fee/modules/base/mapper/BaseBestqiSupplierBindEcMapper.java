package org.bsq.tms.fee.modules.base.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import java.util.Collection;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.bsq.tms.fee.modules.base.domain.entity.BaseBestqiSupplierBindEc;
import org.bsq.tms.fee.modules.accrual.domain.dto.VendorMappingDTO;

/**
 * 倍思奇与易仓服务商绑定关系 Mapper
 */
@Mapper
public interface BaseBestqiSupplierBindEcMapper extends BaseMapper<BaseBestqiSupplierBindEc> {

    /**
     * 根据倍思奇服务商code查询易仓服务商sp_code
     *
     * @param vendorCodes 倍思奇服务商编码列表（base_bestqi_supplier.code）
     * @return 映射列表
     */
    List<VendorMappingDTO> selectVendorMappings(@Param("vendorCodes") Collection<String> vendorCodes);

    /**
     * 根据倍思奇服务商ID列表查询易仓->倍思奇服务商映射
     *
     * @param bestqiSupplierIds 倍思奇服务商ID列表
     * @return 映射列表
     */
    List<VendorMappingDTO> selectVendorMappingsByBestqiIds(@Param("bestqiSupplierIds") Collection<Long> bestqiSupplierIds);

    /**
     * 根据short_name批量查询服务商映射（包含vendor_code和sp_code）
     *
     * @param shortNames 倍思奇服务商简称列表（base_bestqi_supplier.short_name）
     * @return 映射列表，包含short_name、vendor_code、sp_code
     */
    List<VendorMappingDTO> selectVendorMappingsByShortNames(@Param("shortNames") Collection<String> shortNames);

    /**
     * 根据易仓服务商sp_code查询倍思奇服务商
     *
     * @param spCodes 易仓服务商编码列表（base_supplier.sp_code）
     * @return 映射列表，包含sp_code、short_name、code
     */
    List<VendorMappingDTO> selectVendorMappingsBySpCodes(@Param("spCodes") Collection<String> spCodes);
}


