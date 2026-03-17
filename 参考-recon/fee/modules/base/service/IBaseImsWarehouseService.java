package org.bsq.tms.fee.modules.base.service;

import com.baomidou.mybatisplus.extension.service.IService;
import org.bsq.tms.fee.modules.base.domain.dto.BaseImsWarehouseDTO;
import org.bsq.tms.fee.modules.base.domain.entity.BaseImsWarehouse;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * IMS仓库信息表 Service
 */
public interface IBaseImsWarehouseService extends IService<BaseImsWarehouse> {

    /**
     * 查询未删除的IMS仓库
     */
    List<BaseImsWarehouse> listActiveWarehouses();

    /**
     * 批量查询最新生效的IMS仓库信息（按overseasCode取最近更新）
     *
     * @param overseasCodes 海外仓编码集合
     * @return overseasCode -> BaseImsWarehouse
     */
    Map<String, BaseImsWarehouse> batchGetLatestActiveByOverseasCodes(Set<String> overseasCodes);

    List<BaseImsWarehouseDTO> queryMainByWarehouseCodes(Set<String> warehouseCodes);
}

