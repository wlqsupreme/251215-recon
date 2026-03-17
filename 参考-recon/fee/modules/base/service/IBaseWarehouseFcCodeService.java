package org.bsq.tms.fee.modules.base.service;

import com.baomidou.mybatisplus.extension.service.IService;
import org.bsq.tms.fee.modules.base.domain.entity.BaseWarehouseFcCode;

import java.util.Map;
import java.util.Set;

/**
 * 仓库FC Code服务接口
 */
public interface IBaseWarehouseFcCodeService extends IService<BaseWarehouseFcCode> {

    /**
     * 根据FC Code查询仓库代码
     *
     * @param fcCode FC编码
     * @return 仓库代码，未找到返回null
     */
    String getWarehouseCodeByFcCode(String fcCode);

    /**
     * 批量查询FC Code对应的仓库代码
     *
     * @param fcCodes FC编码集合
     * @return FC Code -> 仓库代码的映射Map
     */
    Map<String, String> batchGetWarehouseCodeByFcCodes(Set<String> fcCodes);

    /**
     * 批量查询FC Code是否存在
     * 用于ToB价卡场景，只需要验证FC Code是否存在，不需要Warehouse Code
     *
     * @param fcCodes FC编码集合
     * @return 存在的FC Code集合
     */
    Set<String> batchCheckFcCodesExist(Set<String> fcCodes);

    /**
     * 根据仓库代码查询FC Code
     * 用于TOB尾程费计算场景，获取起始仓的FC Code
     *
     * @param warehouseCode 仓库代码
     * @return FC Code，未找到返回null
     */
    String getFcCodeByWarehouseCode(String warehouseCode);

    /**
     * 批量查询仓库代码对应的FC Code
     *
     * @param warehouseCodes 仓库代码集合
     * @return 仓库代码 -> FC Code的映射Map
     */
    Map<String, String> batchGetFcCodeByWarehouseCodes(Set<String> warehouseCodes);

    /**
     * 根据仓库代码查询完整地址信息
     *
     * @param warehouseCode 仓库代码
     * @return 地址实体，未找到返回null
     */
    BaseWarehouseFcCode getAddressByWarehouseCode(String warehouseCode);

    /**
     * 根据FC Code查询完整地址信息
     *
     * @param fcCode FC编码
     * @return 地址实体，未找到返回null
     */
    BaseWarehouseFcCode getAddressByFcCode(String fcCode);
}

