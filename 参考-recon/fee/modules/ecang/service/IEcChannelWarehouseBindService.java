package org.bsq.tms.fee.modules.ecang.service;

import com.baomidou.mybatisplus.extension.service.IService;
import org.bsq.tms.fee.modules.ecang.domain.entity.EcChannelWarehouseBind;

import java.util.List;

/**
 * 易仓仓库渠道映射 服务接口
 */
public interface IEcChannelWarehouseBindService extends IService<EcChannelWarehouseBind> {

    /**
     * 根据仓库代码查询易仓渠道列表
     *
     * @param warehouseCode 仓库代码
     * @return 易仓渠道列表（productCode列表）
     */
    List<String> getEcChannelsByWarehouseCode(String warehouseCode, String carrier);

    /**
     * 根据仓库代码查询渠道绑定列表
     *
     * @param warehouseCode 仓库代码
     * @return 渠道绑定列表
     */
    List<EcChannelWarehouseBind> getBindsByWarehouseCode(String warehouseCode);
}

