package org.bsq.tms.fee.modules.accrual.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.fee.modules.accrual.domain.entity.FeeAccrualPriceParamTemplate;
import org.bsq.tms.fee.modules.accrual.mapper.FeeAccrualPriceParamTemplateMapper;
import org.bsq.tms.fee.modules.accrual.service.IFeeAccrualPriceParamTemplateService;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 价卡参数模板 Service实现类
 *
 * @author tms
 * @since 2025-11-25
 */
@Slf4j
@Service
public class FeeAccrualPriceParamTemplateServiceImpl 
        extends ServiceImpl<FeeAccrualPriceParamTemplateMapper, FeeAccrualPriceParamTemplate>
        implements IFeeAccrualPriceParamTemplateService {

    @Override
    public List<FeeAccrualPriceParamTemplate> listBySceneAndFeeItem(String scene, String feeItem) {
        LambdaQueryWrapper<FeeAccrualPriceParamTemplate> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(FeeAccrualPriceParamTemplate::getScene, scene)
               .eq(FeeAccrualPriceParamTemplate::getFeeItem, feeItem)
               .eq(FeeAccrualPriceParamTemplate::getStatus, "ENABLED")
               .orderByAsc(FeeAccrualPriceParamTemplate::getId);
        return this.list(wrapper);
    }

    @Override
    public List<FeeAccrualPriceParamTemplate> listEnabledByScene(String scene) {
        LambdaQueryWrapper<FeeAccrualPriceParamTemplate> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(FeeAccrualPriceParamTemplate::getScene, scene)
               .eq(FeeAccrualPriceParamTemplate::getStatus, "ENABLED")
               .orderByAsc(FeeAccrualPriceParamTemplate::getFeeItem)
               .orderByAsc(FeeAccrualPriceParamTemplate::getId);
        return this.list(wrapper);
    }
}

