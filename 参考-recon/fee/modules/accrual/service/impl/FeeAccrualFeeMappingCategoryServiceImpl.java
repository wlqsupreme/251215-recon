package org.bsq.tms.fee.modules.accrual.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.fee.modules.accrual.domain.entity.FeeAccrualFeeMappingCategory;
import org.bsq.tms.fee.modules.accrual.mapper.FeeAccrualFeeMappingCategoryMapper;
import org.bsq.tms.fee.modules.accrual.service.IFeeAccrualFeeMappingCategoryService;
import org.springframework.stereotype.Service;

/**
 * 费用映射分类 Service实现类
 *
 * @author tms
 * @since 2025-11-18
 */
@Service
@Slf4j
public class FeeAccrualFeeMappingCategoryServiceImpl
        extends ServiceImpl<FeeAccrualFeeMappingCategoryMapper, FeeAccrualFeeMappingCategory>
        implements IFeeAccrualFeeMappingCategoryService {
}
