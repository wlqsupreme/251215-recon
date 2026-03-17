package org.bsq.tms.fee.modules.accrual.service;

import com.baomidou.mybatisplus.extension.service.IService;
import org.bsq.tms.fee.modules.accrual.domain.entity.FeeAccrualPriceParamTemplate;

import java.util.List;

/**
 * 价卡参数模板 Service接口
 *
 * @author tms
 * @since 2025-11-25
 */
public interface IFeeAccrualPriceParamTemplateService extends IService<FeeAccrualPriceParamTemplate> {

    /**
     * 根据场景和费用细项查询参数模板
     *
     * @param scene 场景
     * @param feeItem 费用细项
     * @return 参数模板列表
     */
    List<FeeAccrualPriceParamTemplate> listBySceneAndFeeItem(String scene, String feeItem);

    /**
     * 根据场景查询所有有效的参数模板
     *
     * @param scene 场景
     * @return 参数模板列表
     */
    List<FeeAccrualPriceParamTemplate> listEnabledByScene(String scene);
}

