package org.bsq.tms.fee.modules.base.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.fee.modules.base.domain.entity.BaseOverseaSkuMapping;
import org.bsq.tms.fee.modules.base.mapper.BaseOverseaSkuMappingMapper;
import org.bsq.tms.fee.modules.base.service.IBaseOverseaSkuMappingService;
import org.springframework.stereotype.Service;

/**
 * 海外仓skuMapping关系表 Service 实现类
 */
@Service
@Slf4j
public class BaseOverseaSkuMappingServiceImpl extends ServiceImpl<BaseOverseaSkuMappingMapper, BaseOverseaSkuMapping> implements IBaseOverseaSkuMappingService {

}