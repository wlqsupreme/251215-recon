package org.bsq.tms.fee.modules.accrual.service;

import com.baomidou.mybatisplus.extension.service.IService;
import org.bsq.tms.fee.modules.accrual.domain.entity.FeeAccrualRuleRepository;

import java.time.LocalDate;
import java.util.List;

/**
 * 费用计提规则仓库 Service接口
 *
 * @author tms
 * @since 2025-11-25
 */
public interface IFeeAccrualRuleRepositoryService extends IService<FeeAccrualRuleRepository> {

    /**
     * 根据场景查询所有有效规则
     *
     * @param scene 场景
     * @param queryDate 查询日期
     * @return 规则列表
     */
    List<FeeAccrualRuleRepository> listEffectiveRulesByScene(String scene, LocalDate queryDate);

    /**
     * 根据场景和费用细项查询有效规则
     *
     * @param scene 场景
     * @param feeItem 费用细项
     * @param queryDate 查询日期
     * @return 规则
     */
    FeeAccrualRuleRepository getEffectiveRule(String scene, String feeItem, LocalDate queryDate);

    /**
     * 根据规则编码查询最新版本规则
     *
     * @param ruleCode 规则编码
     * @return 规则
     */
    FeeAccrualRuleRepository getLatestVersionByCode(String ruleCode);
}

