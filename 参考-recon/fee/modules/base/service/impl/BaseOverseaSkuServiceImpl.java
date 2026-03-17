package org.bsq.tms.fee.modules.base.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.bsq.tms.fee.modules.base.domain.entity.BaseOverseasSku;
import org.bsq.tms.fee.modules.base.mapper.BaseOverseaSkuMapper;
import org.bsq.tms.fee.modules.base.service.IBaseOverseaSkuService;
import org.springframework.stereotype.Service;

/**
 * 海外仓sku基础数据 服务实现类
 */
@Service
public class BaseOverseaSkuServiceImpl extends ServiceImpl<BaseOverseaSkuMapper, BaseOverseasSku> implements IBaseOverseaSkuService {

}
