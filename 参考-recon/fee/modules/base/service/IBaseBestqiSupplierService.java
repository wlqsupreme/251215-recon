package org.bsq.tms.fee.modules.base.service;

import java.util.Collection;
import java.util.List;

import org.bsq.tms.fee.modules.base.domain.entity.BaseBestqiSupplier;

import com.baomidou.mybatisplus.extension.service.IService;

public interface IBaseBestqiSupplierService extends IService<BaseBestqiSupplier> {

    /**
     * 根据供应商业务ID查询供应商信息
     *
     * @param supplierCode 供应商业务ID
     * @return 供应商信息
     */
    List<BaseBestqiSupplier> getBySupplierListCode(Collection<String> supplierCode);
}
