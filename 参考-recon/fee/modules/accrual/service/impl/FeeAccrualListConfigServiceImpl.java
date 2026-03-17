package org.bsq.tms.fee.modules.accrual.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.bsq.tms.fee.modules.accrual.domain.entity.FeeAccrualListConfig;
import org.bsq.tms.fee.modules.accrual.service.FeeAccrualListConfigService;
import org.bsq.tms.fee.modules.accrual.mapper.FeeAccrualListConfigMapper;
import org.springframework.stereotype.Service;

/**
 * 费用计提列表字段配置 Service 实现
 */
@Service
public class FeeAccrualListConfigServiceImpl extends ServiceImpl<FeeAccrualListConfigMapper, FeeAccrualListConfig>
        implements FeeAccrualListConfigService {
}

