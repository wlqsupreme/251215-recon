package org.bsq.tms.fee.modules.reconciliation.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.bsq.tms.common.service.IOperationLogSaveService;
import org.bsq.tms.fee.common.constants.StorageConstants;
import org.bsq.tms.fee.common.enums.BusinessLogTypeEnum;
import org.bsq.tms.fee.common.enums.StorageBillImportEnums;
import org.bsq.tms.fee.modules.reconciliation.domain.dto.*;
import org.bsq.tms.fee.modules.reconciliation.domain.vo.ReconBillNoConfigVO;
import org.bsq.tms.fee.modules.reconciliation.domain.vo.ReconConfigDetailVO;
import org.bsq.tms.fee.modules.reconciliation.domain.vo.ReconDiffThresholdVO;
import org.bsq.tms.fee.modules.reconciliation.service.ReconConfigAppService;
import org.bsq.tms.fee.modules.reconciliation.utils.LogHandlerUtils;
import org.bsq.tms.fee.modules.storage.domain.entity.StorageBillImportUserConfig;
import org.bsq.tms.fee.modules.storage.domain.entity.StorageSystemConfig;
import org.bsq.tms.fee.modules.storage.mapper.StorageBillImportUserConfigMapper;
import org.bsq.tms.fee.modules.storage.service.StorageSystemConfigService;
import org.jeecg.modules.online.config.exception.BusinessException;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;
/**
 * 对账配置应用服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ReconConfigAppServiceImpl implements ReconConfigAppService {

    private static final String DUPLICATE_BILL_NO_CONFIG_PATTERN = "服务商【{}】的对账单号配置已存在";
    private static final String DUPLICATE_DIFF_THRESHOLD_CONFIG_PATTERN = "服务商【{}】Sheet【{}】的差异阈值配置已存在";

    private final StorageBillImportUserConfigMapper userConfigMapper;
    private final StorageSystemConfigService storageSystemConfigService;
    private final IOperationLogSaveService operationLogSaveService;
    private final LogHandlerUtils logHandlerUtils;

    @Override
    public ReconBillNoConfigVO loadDefaultBillNoConfig() {
        StorageSystemConfig config = getDefaultConfig(StorageConstants.CONFIG_KEY_RECON_BILL_NO_DEFAULT);
        if (config == null || config.getConfigValue() == null) {
            return ReconBillNoConfigVO.builder()
                    .configType(StorageBillImportEnums.Type.RECON_BILL_NO)
                    .rules(Collections.emptyList())
                    .build();
        }
        String configValue = String.valueOf(config.getConfigValue());
        List<ReconBillNoRuleDTO> rules = JSON.parseArray(configValue, ReconBillNoRuleDTO.class);
        if (CollUtil.isEmpty(rules)) {
            rules = Collections.emptyList();
        }
        return ReconBillNoConfigVO.builder()
                .configType(StorageBillImportEnums.Type.RECON_BILL_NO)
                .rules(rules)
                .build();
    }

    @Override
    public ReconConfigDetailVO loadBillNoConfigDetail(Long id) {
        ReconBillNoConfigVO defaultConfig = loadDefaultBillNoConfig();
        StorageBillImportUserConfig tempConfig = null;
        StorageBillImportUserConfig config = null;
        if (id != null) {
            tempConfig = userConfigMapper.selectById(id);
        }
        String vendorCode = tempConfig != null ? tempConfig.getVendorCode() : null;
        String sheetName = tempConfig != null ? tempConfig.getSheetName() : null;
        if (StringUtils.isNotBlank(vendorCode) && StringUtils.isNotBlank(sheetName)) {
            config = loadOne(
                    StorageBillImportEnums.Type.RECON_BILL_NO,
                    vendorCode,
                    sheetName);
        }

        ReconBillNoConfigVO userConfigVO = null;
        if (config != null) {
            List<ReconBillNoRuleDTO> rules = JSON.parseArray(toPayloadString(config), ReconBillNoRuleDTO.class);
            userConfigVO = ReconBillNoConfigVO.builder()
                    .id(config.getId())
                    .configType(StorageBillImportEnums.Type.RECON_BILL_NO)
                    .vendorCode(config.getVendorCode())
                    .vendorName(config.getVendorName())
                    .sheetName(config.getSheetName())
                    .rules(rules)
                    .build();
        }

        List<ReconBillNoConfigVO> userConfigs = userConfigVO != null
                ? Collections.singletonList(userConfigVO)
                : Collections.emptyList();
        return ReconConfigDetailVO.builder()
                .defaultBillNoConfig(defaultConfig)
                .userBillNoConfigs(userConfigs)
                .build();
    }


    @Override
    public ReconConfigDetailVO listBillNoConfig(String vendorCode, List<String> sheetNames) {
        ReconBillNoConfigVO defaultConfig = loadDefaultBillNoConfig();
        
        LambdaQueryWrapper<StorageBillImportUserConfig> wrapper = Wrappers.<StorageBillImportUserConfig>lambdaQuery()
                .eq(StorageBillImportUserConfig::getConfigType, StorageBillImportEnums.Type.RECON_BILL_NO.getCode())
                .eq(StorageBillImportUserConfig::getIsDeleted, 0);
        if (StrUtil.isNotBlank(vendorCode)) {
            wrapper.eq(StorageBillImportUserConfig::getVendorCode, vendorCode);
        }
        if (CollUtil.isNotEmpty(sheetNames)) {
            wrapper.in(StorageBillImportUserConfig::getSheetName, sheetNames);
        }
        wrapper.orderByDesc(StorageBillImportUserConfig::getUpdatedTime)
                .orderByDesc(StorageBillImportUserConfig::getId);
        
        List<StorageBillImportUserConfig> configs = userConfigMapper.selectList(wrapper);
        List<ReconBillNoConfigVO> userConfigs = Collections.emptyList();
        if (CollUtil.isNotEmpty(configs)) {
            // 对账单号配置每个vendorCode只取最新的一条
            Map<String, StorageBillImportUserConfig> latestConfigMap = configs.stream()
                    .collect(Collectors.toMap(
                            StorageBillImportUserConfig::getVendorCode,
                            config -> config,
                            (existing, replacement) -> existing, // 保留第一个（已按时间排序）
                            LinkedHashMap::new
                    ));
            
            userConfigs = latestConfigMap.values().stream()
                    .map(item -> {
                        List<ReconBillNoRuleDTO> rules = JSON.parseArray(toPayloadString(item), ReconBillNoRuleDTO.class);
                        return ReconBillNoConfigVO.builder()
                                .id(item.getId())
                                .configType(StorageBillImportEnums.Type.RECON_BILL_NO)
                                .vendorCode(item.getVendorCode())
                                .vendorName(item.getVendorName())
                                .sheetName(item.getSheetName())
                                .rules(rules)
                                .build();
                    })
                    .collect(Collectors.toList());
        }

        return ReconConfigDetailVO.builder()
                .defaultBillNoConfig(defaultConfig)
                .userBillNoConfigs(userConfigs)
                .build();
    }

    @Override
    public List<ReconBillNoRuleDTO> getReconBillNoRuleList(String vendorCode, String sheetName, String configType) {
        LambdaQueryWrapper<StorageBillImportUserConfig> wrapper = Wrappers.<StorageBillImportUserConfig>lambdaQuery()
                .eq(StorageBillImportUserConfig::getConfigType, configType)
                .eq(StorageBillImportUserConfig::getVendorCode, vendorCode)
                .eq(StorageBillImportUserConfig::getSheetName, sheetName)
                .eq(StorageBillImportUserConfig::getIsDeleted, 0)
                .orderByDesc(StorageBillImportUserConfig::getId)
                .last("LIMIT 1");
        List<StorageBillImportUserConfig> configs = userConfigMapper.selectList(wrapper);
        StorageBillImportUserConfig userConfig = CollectionUtils.isNotEmpty(configs) ? configs.get(0) : null;
        if (userConfig != null) {
            List<ReconBillNoRuleDTO> rules = JSON.parseArray(toPayloadString(userConfig), ReconBillNoRuleDTO.class);
            return rules;
        }
        return null;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long saveBillNoConfig(ReconBillNoConfigSaveRequest request) throws BusinessException {
        validateBillNoRules(request.getRules());
        JSONArray payload = JSONArray.parseArray(JSON.toJSONString(request.getRules()));

        // 根据 vendorCode 和 sheetName 查找现有记录
        StorageBillImportUserConfig existingConfig = loadOne(
                StorageBillImportEnums.Type.RECON_BILL_NO, 
                request.getVendorCode(),
                request.getSheetName());
        
        // 更新操作前获取旧值用于日志记录
        ReconBillNoConfigCompareDTO beforeDto = null;
        if (existingConfig != null && existingConfig.getId() != null) {
            beforeDto = logHandlerUtils.buildBillNoCompareDTO(existingConfig, true);
        }
        
        StorageBillImportUserConfig entity;
        if (existingConfig != null) {
            // 找到记录，更新
            entity = existingConfig;
            BeanUtils.copyProperties(request, entity, "id", "rules", "configType", "configPayload");
            entity.setConfigType(StorageBillImportEnums.Type.RECON_BILL_NO.getCode());
            entity.setConfigPayload(payload.toJSONString());
            entity.setIsDeleted(0);
            userConfigMapper.updateById(entity);
            log.info("对账单号配置已更新，vendorCode={}, sheetName={}, id={}", entity.getVendorCode(), entity.getSheetName(), entity.getId());
            //保存更新日志
            ReconBillNoConfigCompareDTO afterDto = logHandlerUtils.buildBillNoCompareDTO(entity, true);
            operationLogSaveService.saveOperationLog(BusinessLogTypeEnum.RECONCILIATION_BILL_NO.getCode(),
                    entity.getId(),
                    "对账单号配置-更新配置",
                    beforeDto,
                    afterDto);
        } else {
            // 没有找到记录，新增
            entity = new StorageBillImportUserConfig();
            BeanUtils.copyProperties(request, entity, "rules", "configType", "configPayload");
            entity.setConfigType(StorageBillImportEnums.Type.RECON_BILL_NO.getCode());
            entity.setConfigPayload(payload.toJSONString());
            entity.setIsDeleted(0);
            userConfigMapper.insert(entity);
            log.info("对账单号配置已新增，vendorCode={}, sheetName={}, id={}", entity.getVendorCode(), entity.getSheetName(), entity.getId());
            //保存插入日志
            // insert 后 MyBatis-Plus 会自动将生成的主键回填到 entity.getId() 中
            ReconBillNoConfigCompareDTO afterDto = logHandlerUtils.buildBillNoCompareDTO(entity, false);
            operationLogSaveService.saveOperationLogWithHtml(BusinessLogTypeEnum.RECONCILIATION_BILL_NO.getCode(),
                    entity.getId(),
                    "对账单号配置-新增配置",
                    null,
                    afterDto);
        }
        return entity.getId();
    }

    @Override
    public ReconDiffThresholdVO loadDefaultDiffThresholdConfig() {
        StorageSystemConfig config = getDefaultConfig(StorageConstants.CONFIG_KEY_RECON_DIFF_THRESHOLD_DEFAULT);
        if (config == null || config.getConfigValue() == null) {
            return ReconDiffThresholdVO.builder()
                    .configType(StorageBillImportEnums.Type.RECON_DIFF_THRESHOLD)
                    .metrics(Collections.emptyList())
                    .build();
        }
        String configValue = String.valueOf(config.getConfigValue());
        ReconDiffThresholdConfigPayload payload = JSON.parseObject(configValue, ReconDiffThresholdConfigPayload.class);
        List<ReconDiffThresholdMetricDTO> metrics = Optional.ofNullable(payload)
                .map(ReconDiffThresholdConfigPayload::getMetrics)
                .orElse(Collections.emptyList());
        return ReconDiffThresholdVO.builder()
                .configType(StorageBillImportEnums.Type.RECON_DIFF_THRESHOLD)
                .metrics(metrics)
                .build();
    }

    @Override
    public ReconConfigDetailVO loadDiffThresholdConfigDetail(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("配置ID不能为空");
        }
        StorageBillImportUserConfig config = userConfigMapper.selectById(id);
        if (config == null || Objects.equals(config.getIsDeleted(), 1)) {
            throw new IllegalArgumentException("配置记录不存在");
        }
        
        ReconDiffThresholdVO defaultConfig = loadDefaultDiffThresholdConfig();
        String payloadStr = Optional.ofNullable(config.getConfigPayload())
                .map(String::valueOf)
                .filter(StrUtil::isNotBlank)
                .orElse("{}");
        ReconDiffThresholdConfigPayload payload = JSON.parseObject(payloadStr, ReconDiffThresholdConfigPayload.class);
        ReconDiffThresholdVO userConfigVO = ReconDiffThresholdVO.builder()
                .id(config.getId())
                .configType(StorageBillImportEnums.Type.RECON_DIFF_THRESHOLD)
                .vendorCode(config.getVendorCode())
                .vendorName(config.getVendorName())
                .sheetName(config.getSheetName())
                .metrics(Optional.ofNullable(payload).map(ReconDiffThresholdConfigPayload::getMetrics).orElse(null))
                .build();

        return ReconConfigDetailVO.builder()
                .defaultDiffThresholdConfig(defaultConfig)
                .userDiffThresholdConfigs(Collections.singletonList(userConfigVO))
                .build();
    }

    @Override
    public ReconConfigDetailVO listDiffThresholdConfig(String vendorCode, List<String> sheetNames) {
        ReconDiffThresholdVO defaultConfig = loadDefaultDiffThresholdConfig();
        
        LambdaQueryWrapper<StorageBillImportUserConfig> wrapper = Wrappers.<StorageBillImportUserConfig>lambdaQuery()
                .eq(StorageBillImportUserConfig::getConfigType, StorageBillImportEnums.Type.RECON_DIFF_THRESHOLD.getCode())
                .eq(StorageBillImportUserConfig::getIsDeleted, 0);
        if (StrUtil.isNotBlank(vendorCode)) {
            wrapper.eq(StorageBillImportUserConfig::getVendorCode, vendorCode);
        }
        if (CollUtil.isNotEmpty(sheetNames)) {
            wrapper.in(StorageBillImportUserConfig::getSheetName, sheetNames);
        }
        
        List<StorageBillImportUserConfig> configs = userConfigMapper.selectList(wrapper);
        List<ReconDiffThresholdVO> userConfigs = Collections.emptyList();
        if (CollUtil.isNotEmpty(configs)) {
            userConfigs = configs.stream()
                    .map(item -> {
                        String payloadStr = Optional.ofNullable(item.getConfigPayload())
                                .map(String::valueOf)
                                .filter(StrUtil::isNotBlank)
                                .orElse("{}");
                        ReconDiffThresholdConfigPayload payload = JSON.parseObject(payloadStr, ReconDiffThresholdConfigPayload.class);
                        return ReconDiffThresholdVO.builder()
                                .id(item.getId())
                                .configType(StorageBillImportEnums.Type.RECON_DIFF_THRESHOLD)
                                .vendorCode(item.getVendorCode())
                                .vendorName(item.getVendorName())
                                .sheetName(item.getSheetName())
                                .metrics(Optional.ofNullable(payload).map(ReconDiffThresholdConfigPayload::getMetrics).orElse(null))
                                .build();
                    })
                    .collect(Collectors.toList());
        }

        return ReconConfigDetailVO.builder()
                .defaultDiffThresholdConfig(defaultConfig)
                .userDiffThresholdConfigs(userConfigs)
                .build();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long saveDiffThresholdConfig(ReconDiffThresholdSaveRequest request) throws BusinessException {
        validateDiffMetrics(request.getMetrics());
        ReconDiffThresholdConfigPayload payload = new ReconDiffThresholdConfigPayload();
        payload.setMetrics(request.getMetrics());
        String payloadStr = JSON.toJSONString(payload);

        // 差异阈值配置：支持多个sheetName，如果没有提供sheetName则使用默认值
        String sheetName = StrUtil.isNotBlank(request.getSheetName()) 
                ? request.getSheetName() 
                : StorageConstants.SYSTEM_DEFAULT_SHEET_NAME;
        ensureNoDuplicateDiffThreshold(request.getVendorCode(), sheetName, request.getId());

        StorageBillImportUserConfig entity = prepareEntity(request.getId());

        // 更新操作前获取旧值用于日志记录
        ReconDiffThresholdConfigCompareDTO beforeDto = null;
        if (entity.getId() != null) {
            beforeDto = logHandlerUtils.buildDiffThresholdCompareDTO(entity, true);
        }

        BeanUtils.copyProperties(request, entity, "metrics", "configType", "configPayload");
        entity.setConfigType(StorageBillImportEnums.Type.RECON_DIFF_THRESHOLD.getCode());
        entity.setSheetName(sheetName);
        entity.setConfigPayload(payloadStr);
        entity.setIsDeleted(0);

        if (entity.getId() == null) {
            userConfigMapper.insert(entity);
            log.info("差异阈值配置已新增，vendorCode={}, sheetName={}, id={}", entity.getVendorCode(), entity.getSheetName(), entity.getId());
            //记录操作日志
            // insert 后 MyBatis-Plus 会自动将生成的主键回填到 entity.getId() 中
            ReconDiffThresholdConfigCompareDTO afterDto = logHandlerUtils.buildDiffThresholdCompareDTO(entity, false);
            operationLogSaveService.saveOperationLogWithHtml(BusinessLogTypeEnum.RECONCILIATION_DIFF_THRESHOLD.getCode(),
                    entity.getId(),
                    "差异阈值配置-新增差异系数",
                    null,
                    afterDto);

        } else {
            userConfigMapper.updateById(entity);
            log.info("差异阈值配置已更新，vendorCode={}, sheetName={}, id={}", entity.getVendorCode(), entity.getSheetName(), entity.getId());
            //记录更新操作日志
            ReconDiffThresholdConfigCompareDTO afterDto = logHandlerUtils.buildDiffThresholdCompareDTO(entity, true);
            operationLogSaveService.saveOperationLog(BusinessLogTypeEnum.RECONCILIATION_DIFF_THRESHOLD.getCode(),
                    entity.getId(),
                    "差异阈值配置-更新差异系数",
                    beforeDto,
                    afterDto);
        }
        return entity.getId();
    }

    private void validateBillNoRules(List<ReconBillNoRuleDTO> rules) throws BusinessException {
        if (CollUtil.isEmpty(rules)) {
            throw new BusinessException("配置规则不能为空");
        }
        for (ReconBillNoRuleDTO rule : rules) {
            if (rule == null) {
                throw new BusinessException("配置规则不能为空");
            }
            if (StrUtil.isBlank(rule.getField())) {
                throw new BusinessException("账单字段不能为空");
            }
            if (rule.getEnabled() == null) {
                rule.setEnabled(Boolean.FALSE);
            }
            // mappingFields 允许为空，无需校验
        }
    }

    private void validateDiffMetrics(List<ReconDiffThresholdMetricDTO> metrics) throws BusinessException {
        if (CollUtil.isEmpty(metrics)) {
            throw new BusinessException("指标配置不能为空");
        }
        for (ReconDiffThresholdMetricDTO metric : metrics) {
            if (metric == null || StrUtil.isBlank(metric.getMetricType())) {
                throw new BusinessException("指标类型不能为空");
            }
            boolean hasRatio = metric.getRatioThreshold() != null;
            boolean hasAbs = metric.getAbsThreshold() != null;
            if (hasRatio == hasAbs) {
                throw new BusinessException(StrUtil.format("指标【{}】需填写比例阈值或绝对值阈值（二选一）", metric.getMetricType()));
            }
//            if (hasRatio && metric.getRatioThreshold().compareTo(BigDecimal.ZERO) < 0) {
//                throw new BusinessException(StrUtil.format("指标【{}】的比例阈值不能为负", metric.getMetricType()));
//            }
//            if (hasAbs && metric.getAbsThreshold().compareTo(BigDecimal.ZERO) < 0) {
//                throw new BusinessException(StrUtil.format("指标【{}】的绝对值阈值不能为负", metric.getMetricType()));
//            }
        }
    }

    private void ensureNoDuplicateBillNo(String vendorCode, String sheetName, Long currentId) throws BusinessException {
        LambdaQueryWrapper<StorageBillImportUserConfig> wrapper = Wrappers.<StorageBillImportUserConfig>lambdaQuery()
                .eq(StorageBillImportUserConfig::getConfigType, StorageBillImportEnums.Type.RECON_BILL_NO.getCode())
                .eq(StorageBillImportUserConfig::getVendorCode, vendorCode)
                .eq(StorageBillImportUserConfig::getSheetName, sheetName)
                .eq(StorageBillImportUserConfig::getIsDeleted, 0);
        List<StorageBillImportUserConfig> configs = userConfigMapper.selectList(wrapper);
        if (CollUtil.isEmpty(configs)) {
            return;
        }
        boolean isInsert = currentId == null;
        if (isInsert) {
            throw new BusinessException(StrUtil.format(DUPLICATE_BILL_NO_CONFIG_PATTERN, vendorCode));
        } else {
            boolean duplicated = configs.stream()
                    .map(StorageBillImportUserConfig::getId)
                    .anyMatch(id -> !Objects.equals(id, currentId));
            if (duplicated) {
                throw new BusinessException(StrUtil.format(DUPLICATE_BILL_NO_CONFIG_PATTERN, vendorCode));
            }
        }
    }

    private void ensureNoDuplicateDiffThreshold(String vendorCode, String sheetName, Long currentId) throws BusinessException {
        LambdaQueryWrapper<StorageBillImportUserConfig> wrapper = Wrappers.<StorageBillImportUserConfig>lambdaQuery()
                .eq(StorageBillImportUserConfig::getConfigType, StorageBillImportEnums.Type.RECON_DIFF_THRESHOLD.getCode())
                .eq(StorageBillImportUserConfig::getVendorCode, vendorCode)
                .eq(StorageBillImportUserConfig::getSheetName, sheetName)
                .eq(StorageBillImportUserConfig::getIsDeleted, 0);
        List<StorageBillImportUserConfig> configs = userConfigMapper.selectList(wrapper);
        if (CollUtil.isEmpty(configs)) {
            return;
        }
        boolean isInsert = currentId == null;
        if (isInsert) {
            throw new BusinessException(StrUtil.format(DUPLICATE_DIFF_THRESHOLD_CONFIG_PATTERN, vendorCode, sheetName));
        } else {
            boolean duplicated = configs.stream()
                    .map(StorageBillImportUserConfig::getId)
                    .anyMatch(id -> !Objects.equals(id, currentId));
            if (duplicated) {
                throw new BusinessException(StrUtil.format(DUPLICATE_DIFF_THRESHOLD_CONFIG_PATTERN, vendorCode, sheetName));
            }
        }
    }

    private StorageBillImportUserConfig prepareEntity(Long id) throws BusinessException {
        if (id == null) {
            return new StorageBillImportUserConfig();
        }
        StorageBillImportUserConfig exist = userConfigMapper.selectById(id);
        if (exist == null || Objects.equals(exist.getIsDeleted(), 1)) {
            throw new BusinessException("配置记录不存在或已删除");
        }
        return exist;
    }

    private StorageBillImportUserConfig loadOne(StorageBillImportEnums.Type configType, String vendorCode, String sheetName) {
        if (StrUtil.isBlank(vendorCode)) {
            return null;
        }
        LambdaQueryWrapper<StorageBillImportUserConfig> wrapper = Wrappers.<StorageBillImportUserConfig>lambdaQuery()
                .eq(StorageBillImportUserConfig::getConfigType, configType.getCode())
                .eq(StorageBillImportUserConfig::getVendorCode, vendorCode)
                .eq(StorageBillImportUserConfig::getIsDeleted, 0)
                .orderByDesc(StorageBillImportUserConfig::getUpdatedTime)
                .orderByDesc(StorageBillImportUserConfig::getId)
                .last("LIMIT 1");
        if (StrUtil.isNotBlank(sheetName)) {
            wrapper.eq(StorageBillImportUserConfig::getSheetName, sheetName);
        }
        return userConfigMapper.selectOne(wrapper);
    }

    private String toPayloadString(StorageBillImportUserConfig config) {
        if (config == null || config.getConfigPayload() == null) {
            return "[]";
        }
        return String.valueOf(config.getConfigPayload());
    }

    private StorageSystemConfig getDefaultConfig(String configKey) {
        if (StrUtil.isBlank(configKey)) {
            return null;
        }
        return storageSystemConfigService.lambdaQuery()
                .eq(StorageSystemConfig::getConfigKey, configKey)
                .eq(StorageSystemConfig::getIsEnabled, 1)
                .orderByDesc(StorageSystemConfig::getUpdatedTime)
                .last("LIMIT 1")
                .one();
    }


}
