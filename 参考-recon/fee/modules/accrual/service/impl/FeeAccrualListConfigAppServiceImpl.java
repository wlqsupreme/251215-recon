package org.bsq.tms.fee.modules.accrual.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;

import java.util.Date;
import java.util.Objects;
import java.util.Optional;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.common.service.IOperationLogSaveService;
import org.bsq.tms.fee.modules.accrual.domain.dto.AccrualListConfigSaveRequest;
import org.bsq.tms.fee.modules.accrual.domain.entity.FeeAccrualListConfig;
import org.bsq.tms.fee.modules.accrual.domain.vo.AccrualListConfigVO;
import org.bsq.tms.fee.modules.accrual.service.FeeAccrualListConfigService;
import org.bsq.tms.fee.modules.accrual.service.FeeAccrualListConfigAppService;
import org.jeecg.bestqi.UserContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 费用计提列表配置应用服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FeeAccrualListConfigAppServiceImpl implements FeeAccrualListConfigAppService {

    private static final String LOG_MODULE = "FEE_ACCRUAL_LIST_CONFIG";

    private final FeeAccrualListConfigService feeAccrualListConfigService;
    private final IOperationLogSaveService operationLogSaveService;

    @Override
    public AccrualListConfigVO queryListConfig(String templateName) {
        String userId = getCurrentUserId();
        LambdaQueryWrapper<FeeAccrualListConfig> wrapper = new LambdaQueryWrapper<FeeAccrualListConfig>()
                .eq(FeeAccrualListConfig::getUserId, userId)
                .eq(FeeAccrualListConfig::getActiveFlag, 1);
        if (StrUtil.isNotBlank(templateName)) {
            wrapper.eq(FeeAccrualListConfig::getTemplateName, templateName);
        }
        wrapper.orderByDesc(FeeAccrualListConfig::getDefaultFlag)
                .orderByDesc(FeeAccrualListConfig::getUpdatedTime)
                .last("LIMIT 1");
        FeeAccrualListConfig config = feeAccrualListConfigService.getOne(wrapper);

        if (Objects.isNull(config)) {
            return null;
        }
        return AccrualListConfigVO.builder()
                .configId(config.getConfigId())
                .templateName(config.getTemplateName())
                .columnsJson(config.getColumnsJson())
                .defaultFlag(config.getDefaultFlag())
                .build();
    }

    @Override
    @Transactional(rollbackFor = Exception.class, timeout = 30)
    public Long saveListConfig(AccrualListConfigSaveRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("请求参数不能为空");
        }
        if (StrUtil.isEmpty(request.getColumnsJson())) {
            throw new IllegalArgumentException("字段配置不能为空");
        }
        String userId = getCurrentUserId();
        Date now = new Date();
        FeeAccrualListConfig entity;
        if (request.getConfigId() != null) {
            entity = feeAccrualListConfigService.getById(request.getConfigId());
            if (entity == null || !Objects.equals(userId, entity.getUserId())) {
                throw new IllegalArgumentException("配置不存在或无权修改");
            }
        } else {
            entity = new FeeAccrualListConfig();
            entity.setUserId(userId);
            entity.setCreatedTime(now);
            entity.setActiveFlag(1);
        }
        entity.setTemplateName(request.getTemplateName());
        entity.setColumnsJson(request.getColumnsJson());
        entity.setDefaultFlag(1);
        entity.setUpdatedTime(now);
        boolean success;
        if (request.getConfigId() != null) {
            success = feeAccrualListConfigService.updateById(entity);
        } else {
            success = feeAccrualListConfigService.save(entity);
        }
        if (!success) {
            throw new IllegalStateException("保存列表字段配置失败");
        }
        operationLogSaveService.saveOperationLog(LOG_MODULE, entity.getConfigId(), "保存费用计提列表字段配置",
                null, request);
        return entity.getConfigId();
    }


    private String getCurrentUserId() {
        return Optional.ofNullable(UserContext.getCurrentFeiShuUserId()).orElse("SYSTEM");
    }

}


