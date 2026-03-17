package org.bsq.tms.fee.modules.base.service;

import java.util.Collection;
import java.util.List;

import org.bsq.tms.fee.modules.base.domain.entity.BaseSupplier;

import com.baomidou.mybatisplus.extension.service.IService;

/**
 * 易仓服务商 Service接口
 *
 * @author tms
 * @since 2025-11-21
 */
public interface IBaseSupplierService extends IService<BaseSupplier> {

    /**
     * 根据服务商编码批量查询
     *
     * @param spCodes 服务商编码集合
     * @return 服务商列表
     */
    List<BaseSupplier> getBySpCodes(Collection<String> spCodes);
}

