package org.bsq.tms.fee.modules.storage.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.common.service.ICommonTaskInfoService;
import org.bsq.tms.common.service.IOperationLogSaveService;
import org.bsq.tms.common.task.vo.TaskCreateVO;
import org.bsq.tms.fee.common.constants.StorageConstants;
import org.bsq.tms.fee.common.constants.task.FeeCommonTaskEnum;
import org.bsq.tms.fee.common.enums.BusinessLogTypeEnum;
import org.bsq.tms.fee.common.enums.StorageBillImportEnums.Type;
import org.bsq.tms.fee.modules.accrual.domain.assembler.StorageBillImportAssembler;
import org.bsq.tms.fee.modules.accrual.domain.dto.*;
import org.bsq.tms.fee.modules.accrual.domain.vo.StorageBillImportConfigDetailVO;
import org.bsq.tms.fee.modules.accrual.domain.vo.StorageBillImportUserConfigVO;
import org.bsq.tms.fee.modules.accrual.service.StorageBillImportConfigAppService;
import org.bsq.tms.fee.modules.base.mapper.BaseBestqiSupplierBindEcMapper;
import org.bsq.tms.fee.modules.reconciliation.utils.LogHandlerUtils;
import org.bsq.tms.fee.modules.storage.domain.entity.StorageBillImportRecord;
import org.bsq.tms.fee.modules.storage.domain.entity.StorageBillImportUserConfig;
import org.bsq.tms.fee.modules.storage.domain.entity.StorageSystemConfig;
import org.bsq.tms.fee.modules.storage.service.StorageBillImportRecordService;
import org.bsq.tms.fee.modules.storage.service.StorageBillImportUserConfigService;
import org.bsq.tms.fee.modules.storage.service.StorageSystemConfigService;
import org.jeecg.bestqi.UserContext;
import org.jeecg.modules.online.config.exception.BusinessException;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

import static org.bsq.tms.fee.common.constants.StorageConstants.CONFIG_KEY_BILL_DEFAULT;
import static org.bsq.tms.fee.common.constants.StorageConstants.CONFIG_KEY_RENT_DEFAULT;

/**
 * 仓租/账单导入配置应用服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class StorageBillImportConfigAppServiceImpl implements StorageBillImportConfigAppService {


    private static final String DUPLICATE_CONFIG_MESSAGE_PATTERN = "【{}】的Sheet【{}】配置已存在，请确认后再试";
    private static final String REASON_EMPTY_VENDOR = "vendor_code为空";
    private static final String REASON_ALREADY_BESTQI = "已是倍思奇编码";
    private static final String REASON_MAPPING_NOT_FOUND = "未找到映射";

    private final StorageBillImportUserConfigService userConfigService;
    private final StorageBillImportRecordService recordService;
    private final ICommonTaskInfoService commonTaskInfoService;
    private final StorageSystemConfigService storageSystemConfigService;
    private final IOperationLogSaveService operationLogSaveService;
    private final BaseBestqiSupplierBindEcMapper bestqiSupplierBindEcMapper;
    private final LogHandlerUtils logHandlerUtils;

    @Override
    public List<StorageBillImportUserConfigItemSaveRequest> loadDefaultConfig(Type configType) {
        StorageSystemConfig config = getDefaultConfig(configType);
        if (config == null || config.getConfigValue() == null) {
            return Collections.emptyList();
        }
        List<StorageBillImportUserConfigItemSaveRequest> items = StorageBillImportAssembler.parseConfigItems(config.getConfigValue());
        if (CollUtil.isEmpty(items)) {
            return Collections.emptyList();
        }
        // 为默认配置项设置默认值，并按sort排序（sort越低排名越前）
        return items.stream()
                .map(this::setDefaultConfigItemValues)
                .filter(Objects::nonNull)
                .sorted((a, b) -> {
                    Integer sortA = a.getSort() != null ? a.getSort() : Integer.MAX_VALUE;
                    Integer sortB = b.getSort() != null ? b.getSort() : Integer.MAX_VALUE;
                    return sortA.compareTo(sortB);
                })
                .collect(Collectors.toList());
    }

    @Override
    public StorageBillImportUserConfigVO loadDefaultConfigDetail(Type configType) {
        if (configType == null) {
            throw new IllegalArgumentException("配置类型不能为空");
        }
        List<StorageBillImportUserConfigItemSaveRequest> defaultItems = loadDefaultConfig(configType);
        StorageBillImportUserConfigVO defaultConfig = buildDefaultUserConfigVO(configType, defaultItems);
        return defaultConfig;
    }

    @Override
    public StorageBillImportConfigDetailVO loadUserConfigDetailList(Type configType, List<String> vendorCodes, List<String> sheetNames) {
        if (configType == null) {
            throw new IllegalArgumentException("配置类型不能为空");
        }
        List<StorageBillImportUserConfigItemSaveRequest> defaultItems = loadDefaultConfig(configType);
        StorageBillImportUserConfigVO defaultConfig = buildDefaultUserConfigVO(configType, defaultItems);
        List<StorageBillImportUserConfigVO> userConfigs = queryUserConfigs(configType, vendorCodes, sheetNames);
        return StorageBillImportConfigDetailVO.builder()
                .defaultConfig(defaultConfig)
                .userConfigs(userConfigs)
                .build();
    }

    @Override
    public StorageBillImportConfigDetailVO loadUserConfigDetail(Long configId) {
        if (configId == null) {
            throw new IllegalArgumentException("配置ID不能为空");
        }
        StorageBillImportUserConfig config = userConfigService.getById(configId);
        if (config == null || Objects.equals(config.getIsDeleted(), 1)) {
            throw new IllegalArgumentException("配置记录不存在");
        }
        Type type = Type.fromCode(config.getConfigType());
        if (type == null) {
            throw new IllegalArgumentException("配置类型缺失");
        }
        StorageBillImportUserConfigVO defaultConfig = buildDefaultUserConfigVO(type, null);
        StorageBillImportUserConfigVO userConfig = StorageBillImportAssembler.toUserConfigVO(config);
        return StorageBillImportConfigDetailVO.builder()
                .defaultConfig(defaultConfig)
                .userConfigs(Collections.singletonList(userConfig))
                .build();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long saveUserConfig(StorageBillImportUserConfigSaveRequest request) throws BusinessException {
        if (request == null || CollUtil.isEmpty(request.getConfigItems())) {
            throw new BusinessException("配置内容不能为空");
        }
        Type configType = request.getConfigType();
        if (configType == null) {
            throw new BusinessException("配置类型不能为空");
        }
        log.info("保存账单配置信息， {}", JSON.toJSONString(request));
        validateUserConfigItems(request.getConfigItems());
        JSONArray payload = JSONArray.parseArray(JSON.toJSONString(request.getConfigItems()));

        LambdaQueryWrapper<StorageBillImportUserConfig> uniqueWrapper = Wrappers.<StorageBillImportUserConfig>lambdaQuery()
                .eq(StorageBillImportUserConfig::getConfigType, configType.getCode())
                .eq(StorageBillImportUserConfig::getVendorCode, request.getVendorCode())
                .eq(StorageBillImportUserConfig::getSheetName, request.getSheetName())
                .eq(StorageBillImportUserConfig::getIsDeleted, 0);
        List<StorageBillImportUserConfig> matchedConfigs = userConfigService.list(uniqueWrapper);
        boolean isInsert = request.getId() == null;
        boolean duplicated = false;
        if (isInsert) {
            duplicated = CollUtil.isNotEmpty(matchedConfigs);
        } else {
            Long currentId = request.getId();
            duplicated = matchedConfigs.stream()
                    .map(StorageBillImportUserConfig::getId)
                    .anyMatch(id -> !Objects.equals(id, currentId));
        }
        if (duplicated) {
            String vendorName = StrUtil.blankToDefault(request.getVendorName(), "-");
            String sheet = StrUtil.blankToDefault(request.getSheetName(), "-");
            throw new BusinessException(StrUtil.format(DUPLICATE_CONFIG_MESSAGE_PATTERN, vendorName, sheet));
        }

        StorageBillImportUserConfig exist = null;
        if (request.getId() != null) {
            exist = userConfigService.getById(request.getId());
            if (exist == null || Objects.equals(exist.getIsDeleted(), 1)) {
                throw new BusinessException("更新操作，配置记录不存在");
            }
        }

        // 更新操作前获取旧值用于日志记录
        StorageBillImportUserConfigCompareDTO beforeDto = null;
        if (exist != null && exist.getId() != null) {
            beforeDto = logHandlerUtils.buildConfigCompareDTO(exist, true);
        }

        if (exist == null) {
            // 新增
            exist = buildUserConfigEntity(request, payload.toJSONString());
            userConfigService.save(exist);
            log.info("【仓租账单导入】用户配置已新增，type={}, vendor={}, sheet={}, id={}", request.getConfigType(), request.getVendorCode(),
                    request.getSheetName(), exist.getId());
            // 记录新增操作日志
            // insert 后 MyBatis-Plus 会自动将生成的主键回填到 exist.getId() 中
            StorageBillImportUserConfigCompareDTO afterDto = logHandlerUtils.buildConfigCompareDTO(exist, false);
            operationLogSaveService.saveOperationLogWithHtml(
                    request.getConfigType().getCode().equals(Type.RENT.getCode()) ? BusinessLogTypeEnum.RECONCILIATION_RENT_STORAGE_CONFIG_THRESHOLD.getCode() : BusinessLogTypeEnum.RECONCILIATION_BILL_STORAGE_CONFIG_THRESHOLD.getCode()
                    , exist.getId(),
                    "账单配置-新增配置",
                    null,
                    afterDto);
        } else {
            // 更新
            exist.setConfigType(request.getConfigType().getCode());
            exist.setVendorCode(request.getVendorCode());
            exist.setSheetName(request.getSheetName());
            exist.setVendorName(request.getVendorName());
            exist.setConfigPayload(payload.toJSONString());
            userConfigService.updateById(exist);
            log.info("【仓租账单导入】用户配置已更新，type={}, vendor={}, sheet={}, id={}",
                    request.getConfigType(), request.getVendorCode(), request.getSheetName(), exist.getId());
            // 记录更新操作日志
            StorageBillImportUserConfigCompareDTO afterDto = logHandlerUtils.buildConfigCompareDTO(exist, true);
            operationLogSaveService.saveOperationLog(
                    request.getConfigType().getCode().equals(Type.RENT.getCode()) ? BusinessLogTypeEnum.RECONCILIATION_RENT_STORAGE_CONFIG_THRESHOLD.getCode() : BusinessLogTypeEnum.RECONCILIATION_BILL_STORAGE_CONFIG_THRESHOLD.getCode(),
                    exist.getId(),
                    "账单配置-更新配置",
                    beforeDto,
                    afterDto);
        }
        return exist.getId();
    }

    @Override
    public Long export(StorageBillImportConfigExportParam request) {
        // 构建TaskCreateVO
        TaskCreateVO taskCreateVO = new TaskCreateVO();
        taskCreateVO.setTaskDefinition(FeeCommonTaskEnum.STORAGE_BILL_IMPORT_CONFIG_EXPORT.build());
        // 导出任务不需要源文件
        taskCreateVO.setOriginPath("");
        taskCreateVO.setOriginName("");
        taskCreateVO.setParamJson(JSON.toJSONString(request));

        // 调用tms-common的createTask服务
        Long taskId = commonTaskInfoService.createTask(taskCreateVO);
        return taskId;
    }

    @Override
    public List<String> listAllSheetNames(Type configType) {
        if (configType == null) {
            throw new IllegalArgumentException("配置类型不能为空");
        }
        QueryWrapper<StorageBillImportUserConfig> wrapper = new QueryWrapper<StorageBillImportUserConfig>()
                .select("DISTINCT sheet_name")
                .eq("config_type", configType.getCode())
                .eq("is_deleted", 0);

        List<StorageBillImportUserConfig> configs = userConfigService.list(wrapper);
        return Optional.ofNullable(configs).orElse(new ArrayList<>()).stream()
                .map(StorageBillImportUserConfig::getSheetName)
                .filter(StrUtil::isNotBlank)
                .filter(v -> !StorageConstants.SYSTEM_DEFAULT_SHEET_NAME.equals(v))
                .distinct()
                .sorted()
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public StorageVendorConvertResult convertVendor(StorageVendorConvertRequest request) {
        StorageVendorConvertResult result = new StorageVendorConvertResult();
        boolean dryRun = Boolean.TRUE.equals(request.getDryRun());
        List<String> vendorFilters = Optional.ofNullable(request.getVendorCodes()).orElse(Collections.emptyList())
                .stream().filter(StrUtil::isNotBlank).distinct().collect(Collectors.toList());

        List<VendorMappingDTO> mappings = bestqiSupplierBindEcMapper.selectVendorMappings(vendorFilters);
        if (CollUtil.isEmpty(mappings)) {
            log.warn("服务商数据转换未找到任何绑定关系，filters={}", vendorFilters);
            return result;
        }
        Map<String, VendorMappingDTO> ecToBestqiMap = mappings.stream()
                .filter(m -> StrUtil.isNotBlank(m.getEcVendorCode()) && StrUtil.isNotBlank(m.getBestqiVendorCode()))
                .collect(Collectors.toMap(VendorMappingDTO::getEcVendorCode, Function.identity(), (a, b) -> a));
        Set<String> bestqiCodes = mappings.stream()
                .map(VendorMappingDTO::getBestqiVendorCode)
                .filter(StrUtil::isNotBlank)
                .collect(Collectors.toSet());

        // 处理导入记录
        convertImportRecords(request, result, dryRun, vendorFilters, ecToBestqiMap, bestqiCodes);
        // 处理用户配置
        convertUserConfigs(request, result, dryRun, vendorFilters, ecToBestqiMap, bestqiCodes);
        return result;
    }

    private List<StorageBillImportUserConfigVO> queryUserConfigs(Type configType, List<String> vendorCodes, List<String> sheetNames) {
        String userId = currentUserId();
        List<String> filteredVendors = CollUtil.isEmpty(vendorCodes) ? Collections.emptyList()
                : vendorCodes.stream().filter(StrUtil::isNotBlank).distinct().collect(Collectors.toList());
        List<String> filteredSheets = CollUtil.isEmpty(sheetNames) ? Collections.emptyList()
                : sheetNames.stream().filter(StrUtil::isNotBlank).distinct().collect(Collectors.toList());
        LambdaQueryWrapper<StorageBillImportUserConfig> wrapper = Wrappers.<StorageBillImportUserConfig>lambdaQuery()
                .eq(StorageBillImportUserConfig::getConfigType, configType.getCode())
                .eq(StorageBillImportUserConfig::getIsDeleted, 0);
        if (CollUtil.isNotEmpty(filteredVendors)) {
            wrapper.in(StorageBillImportUserConfig::getVendorCode, filteredVendors);
        }
        if (CollUtil.isNotEmpty(filteredSheets)) {
            wrapper.in(StorageBillImportUserConfig::getSheetName, filteredSheets);
        }
        List<StorageBillImportUserConfig> configs = userConfigService.list(wrapper);
        if (CollUtil.isEmpty(configs)) {
            return Collections.emptyList();
        }
        return configs.stream()
                .map(config -> StorageBillImportAssembler.toUserConfigVO(config))
                .collect(Collectors.toList());
    }

    private StorageBillImportUserConfigVO buildDefaultUserConfigVO(Type configType, List<StorageBillImportUserConfigItemSaveRequest> defaults) {
        List<StorageBillImportUserConfigItemSaveRequest> items = defaults;
        if (items == null) {
            items = loadDefaultConfig(configType);
        }
        return StorageBillImportUserConfigVO.builder()
                .configType(configType)
                .configItems(items)
                .build();
    }

    private StorageBillImportUserConfigItemSaveRequest setDefaultConfigItemValues(StorageBillImportUserConfigItemSaveRequest item) {
        if (item == null) {
            return null;
        }
        // 确保默认配置项的额外字段有默认值
        if (item.getVendorHeaderList() == null) {
            item.setVendorHeaderList(new ArrayList<>());
        }
        return item;
    }

    private void validateUserConfigItems(List<StorageBillImportUserConfigItemSaveRequest> configItems) {
    }

    private StorageSystemConfig getDefaultConfig(Type type) {
        String configKey = resolveDefaultConfigKey(type);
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

    private String resolveDefaultConfigKey(Type type) {
        return Type.RENT.equals(type) ? CONFIG_KEY_RENT_DEFAULT : CONFIG_KEY_BILL_DEFAULT;
    }

    private String currentUserId() {
        return Optional.ofNullable(UserContext.getCurrentFeiShuUserId()).orElse("SYSTEM");
    }

    private StorageBillImportUserConfig buildUserConfigEntity(StorageBillImportUserConfigSaveRequest request,
                                                              String configPayload) {
        StorageBillImportUserConfig entity = new StorageBillImportUserConfig();
        BeanUtils.copyProperties(request, entity, "configItems");
        entity.setConfigType(request.getConfigType().getCode());
        entity.setConfigPayload(configPayload);
        entity.setIsDeleted(0);
        return entity;
    }

    private void convertImportRecords(StorageVendorConvertRequest request, StorageVendorConvertResult result, boolean dryRun,
                                      List<String> vendorFilters,
                                      Map<String, VendorMappingDTO> ecToBestqiMap, Set<String> bestqiCodes) {
        LambdaQueryWrapper<StorageBillImportRecord> wrapper = Wrappers.<StorageBillImportRecord>lambdaQuery()
                .eq(StorageBillImportRecord::getIsDeleted, 0);
        if (request.getImportType() != null) {
            wrapper.eq(StorageBillImportRecord::getImportType, request.getImportType().getCode());
        }
        if (CollUtil.isNotEmpty(vendorFilters)) {
            wrapper.in(StorageBillImportRecord::getVendorCode, vendorFilters);
        }
        List<StorageBillImportRecord> records = recordService.list(wrapper);
        if (CollUtil.isEmpty(records)) {
            return;
        }
        List<StorageBillImportRecord> toUpdate = new ArrayList<>();
        for (StorageBillImportRecord record : records) {
            String vendorCode = record.getVendorCode();
            if (StrUtil.isBlank(vendorCode)) {
                result.getSkippedRecords().add(buildSkippedRecord(record, REASON_EMPTY_VENDOR));
                continue;
            }
            if (bestqiCodes.contains(vendorCode)) {
                result.getSkippedRecords().add(buildSkippedRecord(record, REASON_ALREADY_BESTQI));
                continue;
            }
            VendorMappingDTO mapping = ecToBestqiMap.get(vendorCode);
            if (mapping == null) {
                result.getSkippedRecords().add(buildSkippedRecord(record, REASON_MAPPING_NOT_FOUND));
                continue;
            }
            record.setVendorCode(mapping.getBestqiVendorCode());
            record.setVendorName(mapping.getBestqiVendorName());
            toUpdate.add(record);
        }
        if (!dryRun && CollUtil.isNotEmpty(toUpdate)) {
            recordService.updateBatchById(toUpdate);
        }
        result.setConvertedRecordCount(toUpdate.size());
    }

    private StorageVendorConvertSkippedRecord buildSkippedRecord(StorageBillImportRecord record, String reason) {
        StorageVendorConvertSkippedRecord skipped = new StorageVendorConvertSkippedRecord();
        skipped.setRecordId(record.getId());
        skipped.setVendorCode(record.getVendorCode());
        skipped.setVendorName(record.getVendorName());
        skipped.setReason(reason);
        return skipped;
    }

    private void convertUserConfigs(StorageVendorConvertRequest request, StorageVendorConvertResult result, boolean dryRun,
                                    List<String> vendorFilters,
                                    Map<String, VendorMappingDTO> ecToBestqiMap, Set<String> bestqiCodes) {
        LambdaQueryWrapper<StorageBillImportUserConfig> wrapper = Wrappers.<StorageBillImportUserConfig>lambdaQuery()
                .eq(StorageBillImportUserConfig::getIsDeleted, 0);
        if (request.getImportType() != null) {
            wrapper.eq(StorageBillImportUserConfig::getConfigType, request.getImportType().getCode());
        }
        if (CollUtil.isNotEmpty(vendorFilters)) {
            wrapper.in(StorageBillImportUserConfig::getVendorCode, vendorFilters);
        }
        List<StorageBillImportUserConfig> configs = userConfigService.list(wrapper);
        if (CollUtil.isEmpty(configs)) {
            return;
        }
        List<StorageBillImportUserConfig> toUpdate = new ArrayList<>();
        for (StorageBillImportUserConfig config : configs) {
            boolean updated = false;
            StorageVendorConvertSkippedConfig skippedConfig = new StorageVendorConvertSkippedConfig();
            skippedConfig.setConfigId(config.getId());
            skippedConfig.setConfigType(config.getConfigType());
            skippedConfig.setSheetName(config.getSheetName());
            skippedConfig.setVendorCode(config.getVendorCode());
            skippedConfig.setVendorName(config.getVendorName());

            String vendorCode = config.getVendorCode();
            if (StrUtil.isNotBlank(vendorCode)) {
                if (bestqiCodes.contains(vendorCode)) {
                    skippedConfig.setReason(REASON_ALREADY_BESTQI);
                } else {
                    VendorMappingDTO mapping = ecToBestqiMap.get(vendorCode);
                    if (mapping == null) {
                        skippedConfig.setReason(REASON_MAPPING_NOT_FOUND);
                    } else {
                        config.setVendorCode(mapping.getBestqiVendorCode());
                        config.setVendorName(mapping.getBestqiVendorName());
                        updated = true;
                    }
                }
            } else {
                skippedConfig.setReason(REASON_EMPTY_VENDOR);
            }

            // 处理 configPayload 中 vendorHeaderList
            String payloadStr = String.valueOf(config.getConfigPayload());
            List<StorageBillImportUserConfigItemSaveRequest> items = new ArrayList<>();
            if (StrUtil.isNotBlank(payloadStr) && !"null".equalsIgnoreCase(payloadStr)) {
                items = JSONArray.parseArray(payloadStr, StorageBillImportUserConfigItemSaveRequest.class);
            }
            boolean payloadChanged = false;
            if (CollUtil.isNotEmpty(items)) {
                for (StorageBillImportUserConfigItemSaveRequest item : items) {
                    if (!"vendor".equalsIgnoreCase(item.getDbField())) {
                        continue;
                    }
                    List<String> headers = Optional.ofNullable(item.getVendorHeaderList()).orElse(new ArrayList<>());
                    List<String> newHeaders = new ArrayList<>();
                    for (String header : headers) {
                        if (StrUtil.isBlank(header)) {
                            newHeaders.add(header);
                            continue;
                        }
                        if (bestqiCodes.contains(header)) {
                            newHeaders.add(header);
                            continue;
                        }
                        VendorMappingDTO mapping = ecToBestqiMap.get(header);
                        if (mapping == null) {
                            StorageVendorConvertSkippedHeader skippedHeader = new StorageVendorConvertSkippedHeader();
                            skippedHeader.setHeaderCode(header);
                            skippedHeader.setReason(REASON_MAPPING_NOT_FOUND);
                            skippedConfig.getUnmatchedHeaders().add(skippedHeader);
                            newHeaders.add(header);
                        } else {
                            newHeaders.add(mapping.getBestqiVendorCode());
                            payloadChanged = true;
                        }
                    }
                    if (!newHeaders.equals(headers)) {
                        item.setVendorHeaderList(newHeaders);
                        payloadChanged = true;
                    }
                }
            }
            if (payloadChanged) {
                config.setConfigPayload(JSON.toJSONString(items));
                updated = true;
            }

            if (updated) {
                toUpdate.add(config);
            }
            if (StrUtil.isNotBlank(skippedConfig.getReason()) || CollUtil.isNotEmpty(skippedConfig.getUnmatchedHeaders())) {
                result.getSkippedConfigs().add(skippedConfig);
            }
        }
        if (!dryRun && CollUtil.isNotEmpty(toUpdate)) {
            userConfigService.updateBatchById(toUpdate);
        }
        result.setConvertedConfigCount(toUpdate.size());
    }
}

