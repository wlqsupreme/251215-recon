package org.bsq.tms.fee.modules.accrual.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.fee.modules.accrual.domain.entity.FeeAccrualRuleRepository;
import org.bsq.tms.fee.modules.accrual.mapper.FeeAccrualRuleRepositoryMapper;
import org.bsq.tms.fee.modules.accrual.service.IFeeAccrualRuleRepositoryService;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;

/**
 * 费用计提规则仓库 Service实现类
 *
 * @author tms
 * @since 2025-11-25
 */
@Slf4j
@Service
public class FeeAccrualRuleRepositoryServiceImpl 
        extends ServiceImpl<FeeAccrualRuleRepositoryMapper, FeeAccrualRuleRepository>
        implements IFeeAccrualRuleRepositoryService {

    @Override
    public List<FeeAccrualRuleRepository> listEffectiveRulesByScene(String scene, LocalDate queryDate) {
        LambdaQueryWrapper<FeeAccrualRuleRepository> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(FeeAccrualRuleRepository::getScene, scene)
               .eq(FeeAccrualRuleRepository::getStatus, "ENABLED")
               .le(FeeAccrualRuleRepository::getEffectiveFrom, queryDate)
               .and(w -> w.isNull(FeeAccrualRuleRepository::getEffectiveTo)
                          .or()
                          .ge(FeeAccrualRuleRepository::getEffectiveTo, queryDate))
               .orderByAsc(FeeAccrualRuleRepository::getFeeItem)
               .orderByDesc(FeeAccrualRuleRepository::getRuleVersion);
        return this.list(wrapper);
    }

    @Override
    public FeeAccrualRuleRepository getEffectiveRule(String scene, String feeItem, LocalDate queryDate) {
        LambdaQueryWrapper<FeeAccrualRuleRepository> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(FeeAccrualRuleRepository::getScene, scene)
               .eq(FeeAccrualRuleRepository::getFeeItem, feeItem)
               .eq(FeeAccrualRuleRepository::getStatus, "ENABLED")
               .le(FeeAccrualRuleRepository::getEffectiveFrom, queryDate)
               .and(w -> w.isNull(FeeAccrualRuleRepository::getEffectiveTo)
                          .or()
                          .ge(FeeAccrualRuleRepository::getEffectiveTo, queryDate))
               .orderByDesc(FeeAccrualRuleRepository::getRuleVersion)
               .last("LIMIT 1");
        return this.getOne(wrapper);
    }

    @Override
    public FeeAccrualRuleRepository getLatestVersionByCode(String ruleCode) {
        LambdaQueryWrapper<FeeAccrualRuleRepository> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(FeeAccrualRuleRepository::getRuleCode, ruleCode)
               .orderByDesc(FeeAccrualRuleRepository::getRuleVersion)
               .last("LIMIT 1");
        return this.getOne(wrapper);
    }
}

