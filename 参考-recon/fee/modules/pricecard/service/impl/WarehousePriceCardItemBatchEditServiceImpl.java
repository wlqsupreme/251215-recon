package org.bsq.tms.fee.modules.pricecard.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.common.collect.Lists;
import com.jeecg.weibo.exception.BusinessException;
import jakarta.annotation.Resource;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.bsq.tms.common.service.IOperationLogSaveService;
import org.bsq.tms.fee.common.constants.PriceCardConstants;
import org.bsq.tms.fee.modules.base.domain.entity.BaseWarehouse;
import org.bsq.tms.fee.modules.pricecard.builder.ExpressionBuilder;
import org.bsq.tms.fee.modules.pricecard.domain.dto.*;
import org.bsq.tms.fee.modules.pricecard.domain.entity.PriceCard;
import org.bsq.tms.fee.modules.pricecard.domain.entity.PriceCardBinding;
import org.bsq.tms.fee.modules.pricecard.domain.entity.PriceCardItemExpression;
import org.bsq.tms.fee.modules.pricecard.domain.entity.WarehousePriceCardItem;
import org.bsq.tms.fee.common.enums.ParticipateAllocationEnum;
import org.bsq.tms.fee.common.enums.PriceCardTypeEnum;
import org.bsq.tms.fee.modules.base.mapper.BaseWarehouseMapper;
import org.bsq.tms.fee.modules.pricecard.service.*;
import org.bsq.tms.fee.modules.storage.processor.StorageAgeProcessor;
import org.bsq.tms.fee.modules.pricecard.validator.RangeOverlapValidator;
import org.bsq.tms.fee.modules.pricecard.validator.WarehousePriceCardValidator;
import org.jeecg.bestqi.dict.DictHandler;
import org.jeecg.common.util.RedisUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 仓库价卡费用项批量编辑 Service 实现类
 */
@Service
@Slf4j
public class WarehousePriceCardItemBatchEditServiceImpl implements IWarehousePriceCardItemBatchEditService {

    @Resource
    private IPriceCardService priceCardService;

    @Resource
    private IPriceCardBindingService priceCardBindingService;

    @Resource
    private IWarehousePriceCardItemService warehousePriceCardItemService;

    @Resource
    private IPriceCardItemExpressionService priceCardItemExpressionService;

    @Resource
    private IWarehousePrcConfigService warehousePrcConfigService;

    @Resource
    private RuleParser ruleParser;

    @Resource
    private ExpressionBuilder expressionBuilder;

    @Resource
    private StorageAgeProcessor storageAgeProcessor;

    @Resource
    private RangeOverlapValidator rangeOverlapValidator;

    @Resource
    private WarehousePriceCardValidator warehousePriceCardValidator;

    @Resource
    private IOperationLogSaveService operationLogSaveService;

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();
    @Autowired
    private BaseWarehouseMapper baseWarehouseMapper;
    @Autowired
    private DictHandler dictHandler;

    @Resource
    private RedisUtil redisUtil;

    private static final String CACHE_KEY_PREFIX_PRICE_CARD = "pricecard:";

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void batchEditWarehousePriceCardItems(WarehousePriceCardItemBatchEditParam param) {
        Long priceCardId = param.getPriceCardId();
        log.info("开始批量编辑仓库价卡费用项，价卡ID: {}, 费用项数量: {}",
                priceCardId, param.getItems() != null ? param.getItems().size() : 0);

        PriceCard priceCard = priceCardService.lambdaQuery().eq(PriceCard::getId, priceCardId).one();
        if (Objects.isNull(priceCard)) {
            log.warn("仓库价卡不存在 - ID: {}", priceCardId);
            throw new IllegalArgumentException("价卡不存在");
        }

        WarehousePriceCardItemCompareDTO beforeDto = buildBeforeDto(priceCardId, priceCard);
        WarehousePriceCardItemCompareDTO afterDto = new WarehousePriceCardItemCompareDTO();
        // 1. 更新价卡主表
        updatePriceCardMain(param, afterDto);
        Map<String, Set<String>> dictValuesMap = dictHandler.queryDictCodeToItemTextsByCodeList(WarehousePriceCardValidator.DICT_CODES_FOR_VALIDATION);
        Map<String, Map<String, String>> dictCodeToValueMap = dictHandler.queryDictCodeToItemTextToValueByCodeList(WarehousePriceCardValidator.DICT_CODES_WITH_BILLING_UNIT);

        // 2. 批量处理费用项
        batchProcessItems(param, afterDto, dictValuesMap, dictCodeToValueMap);

        // 3. 保存操作日志
        saveOperationLog(afterDto, beforeDto, dictCodeToValueMap);


        // 4 调用第三方接口同步价卡配置
        try {
            warehousePrcConfigService.syncPriceCardToEccang(param.getPriceCardId());
        } catch (Exception e) {
            log.error("同步价卡配置到易仓失败，priceCardId: {}", param.getPriceCardId(), e);
            // 不影响主流程，继续执行
        }

        // 清理缓存
        redisUtil.removeAll(CACHE_KEY_PREFIX_PRICE_CARD + "*");

        log.info("批量编辑仓库价卡费用项完成，价卡ID: {}", priceCardId);
    }

    private WarehousePriceCardItemCompareDTO buildBeforeDto(Long priceCardId, PriceCard priceCard) {
        LambdaQueryWrapper<PriceCardBinding> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(PriceCardBinding::getPriceCardId, priceCardId);
        wrapper.eq(PriceCardBinding::getCardType, PriceCardTypeEnum.WAREHOUSE.getCode());

        List<Long> bingIds = priceCardBindingService.lambdaQuery().select(PriceCardBinding::getReferenceId)
                .eq(PriceCardBinding::getCardType, PriceCardTypeEnum.WAREHOUSE.getCode())
                .in(PriceCardBinding::getPriceCardId, priceCardId)
                .eq(PriceCardBinding::getIsDeleted, 0)
                .list().stream().map(PriceCardBinding::getReferenceId).collect(Collectors.toList());

        WarehousePriceCardItemCompareDTO beforeDto = new WarehousePriceCardItemCompareDTO();
        BeanUtil.copyProperties(priceCard, beforeDto);
        List<WarehousePriceCardItemCompareDTO.WarehouseItemDTO> warehouseList = new ArrayList<>();
        if (CollUtil.isNotEmpty(bingIds)) {
            QueryWrapper<BaseWarehouse> queryWrapper = new QueryWrapper<BaseWarehouse>();
            queryWrapper.in("id", bingIds);
            List<BaseWarehouse> baseWarehouses = baseWarehouseMapper.selectList(queryWrapper);
            if (CollUtil.isNotEmpty(baseWarehouses)) {
                warehouseList =  baseWarehouses.stream().map(warehouse -> {
                    WarehousePriceCardItemCompareDTO.WarehouseItemDTO warehouseDTO = new WarehousePriceCardItemCompareDTO.WarehouseItemDTO();
                    warehouseDTO.setId(warehouse.getId());
                    warehouseDTO.setName(warehouse.getWarehouseDesc());
                    warehouseDTO.setCode(warehouse.getWarehouseCode());
                    return warehouseDTO;
                }).toList();
            }
        }
        beforeDto.setReferenceIds(warehouseList);
        // 查询价卡费用项
        LambdaQueryWrapper<WarehousePriceCardItem> itemLambdaQueryWrapper = new LambdaQueryWrapper<>();
        itemLambdaQueryWrapper.eq(WarehousePriceCardItem::getPriceCardId, priceCardId);
        itemLambdaQueryWrapper.orderByAsc(WarehousePriceCardItem::getId);

        List<WarehousePriceCardItem> items = warehousePriceCardItemService.list(itemLambdaQueryWrapper);

        // 如果没有费用项，直接返回
        if (CollUtil.isEmpty(items)) {
            log.debug("价卡ID: {} 没有费用项数据", priceCardId);
            beforeDto.setItems(Lists.newArrayList());
            return beforeDto;
        }

        List<Long> itemIds = items.stream()
                .map(WarehousePriceCardItem::getId)
                .collect(Collectors.toList());

        // 查询费用项表达式
        List<PriceCardItemExpression> expressions = priceCardItemExpressionService.lambdaQuery()
                .in(CollUtil.isNotEmpty(itemIds), PriceCardItemExpression::getCardItemId, itemIds)
                .list();

        // 构建itemId -> 表达式列表的映射（处理expressions可能为null或空的情况）
        Map<Long, List<PriceCardItemExpression>> itemListMap = new HashMap<>();
        if (CollUtil.isNotEmpty(expressions)) {
            itemListMap = expressions.stream()
                    .collect(Collectors.groupingBy(PriceCardItemExpression::getCardItemId));
        }

        // 构建费用项对比DTO列表
        List<WarehousePriceCardFeeItemCompareDTO> itemParams = Lists.newArrayList();
        Map<Long, List<PriceCardItemExpression>> finalItemListMap = itemListMap;

        items.forEach(item -> {
            WarehousePriceCardFeeItemCompareDTO itemParam = new WarehousePriceCardFeeItemCompareDTO();
            buildFeeItemCompare(item, itemParam);
            if (item.getChargedAmount1() != null) {
                BigDecimal chargedAmount1 = item.getChargedAmount1().stripTrailingZeros();
                String chargedAmount1Str = chargedAmount1.toPlainString();
                itemParam.setChargedAmount1(new  BigDecimal(chargedAmount1Str));
            }
            if (item.getChargedAmount2() != null) {
                BigDecimal chargedAmount2 = item.getChargedAmount2().stripTrailingZeros();
                String chargedAmount2Str = chargedAmount2.toPlainString();
                itemParam.setChargedAmount2(new  BigDecimal(chargedAmount2Str));
            }
            if (item.getMaxCharge()!= null) {
                BigDecimal maxCharge = item.getMaxCharge().stripTrailingZeros();
                String maxChargeStr = maxCharge.toPlainString();
                itemParam.setMaxCharge(new   BigDecimal(maxChargeStr));
            }
            List<WarehousePriceCardFeeItemConditionCompareDTO> conditions = Lists.newArrayList();
            List<PriceCardItemExpression> cardItemExpressions = finalItemListMap.get(item.getId());
            String participateAllocation = (item.getParticipateAllocation() !=null && item.getParticipateAllocation()==1) ? PriceCardConstants.YES : PriceCardConstants.NO;
            itemParam.setParticipateAllocationStr(participateAllocation);
            // 检查cardItemExpressions是否为null或空，避免空指针异常
            if (CollUtil.isNotEmpty(cardItemExpressions)) {
                for (PriceCardItemExpression cardItemExpression : cardItemExpressions) {
                    WarehousePriceCardFeeItemConditionCompareDTO conditionParam = new WarehousePriceCardFeeItemConditionCompareDTO();
                    buildConditionCompare(cardItemExpression, conditionParam);
                    conditions.add(conditionParam);
                }
            }
            itemParam.setConditions(conditions);
            itemParams.add(itemParam);
        });

        beforeDto.setItems(itemParams);
        return beforeDto;
    }

    private void buildConditionCompare(PriceCardItemExpression cardItemExpression, WarehousePriceCardFeeItemConditionCompareDTO conditionParam) {
        conditionParam.setConditionCode(cardItemExpression.getConditionCode());
        conditionParam.setConditionNameCn(cardItemExpression.getConditionNameCn());
        String expressionName = cardItemExpression.getConditionExpressionName();
        if (StringUtils.isNotEmpty(expressionName)) {
            expressionName = expressionName.replace(" ", "");
        }
        conditionParam.setConditionExpressionName(expressionName);
    }

    /**
     * 保存操作日志
     */
    private void saveOperationLog(WarehousePriceCardItemCompareDTO afterDto, WarehousePriceCardItemCompareDTO beforeDto,Map<String, Map<String, String>> dictCodeToValueMap) {

        if (CollUtil.isNotEmpty(afterDto.getItems())) {
            afterDto.getItems().forEach(item -> {
                if (Objects.nonNull(item.getChargedAmount1())) {
                    item.getChargedAmount1().setScale(10, RoundingMode.HALF_UP);
                }
                if (Objects.nonNull(item.getChargedAmount2())) {
                    item.getChargedAmount2().setScale(10, RoundingMode.HALF_UP);
                }
                if (Objects.nonNull(item.getMaxCharge())) {
                    item.getMaxCharge().setScale(10, RoundingMode.HALF_UP);
                }
            });
        }
        // 保存操作日志
        operationLogSaveService.saveOperationLogWithHtmlByDict(PriceCardTypeEnum.WAREHOUSE.getCode().toUpperCase(Locale.ROOT), afterDto.getId(), "批量编辑仓库价卡费用项", beforeDto, afterDto, dictCodeToValueMap);
    }

    /**
     * 更新价卡主表
     */
    private void updatePriceCardMain(WarehousePriceCardItemBatchEditParam param, WarehousePriceCardItemCompareDTO afterDto) {
        // 校验价卡名称是否重复（排除自己）
        long count = priceCardService.lambdaQuery()
                .eq(PriceCard::getPriceCardName, param.getPriceCardName())
                .eq(PriceCard::getCardType, param.getCardType())
                .ne(PriceCard::getId, param.getPriceCardId())
                .count();
        if (count > 0) {
            log.error("价卡名称已存在: {}", param.getPriceCardName());
            throw new IllegalArgumentException("价卡名称已存在");
        }

        PriceCardSaveParam saveParam = new PriceCardSaveParam();
        saveParam.setId(param.getPriceCardId());
        saveParam.setPriceCardName(param.getPriceCardName());
        saveParam.setCardType(param.getCardType());
        saveParam.setCountryCode(param.getCountryCode());
        saveParam.setCurrency(param.getCurrency());
        saveParam.setReferenceIds(param.getReferenceIds());

        priceCardService.updatePriceCard(saveParam, false);
        log.info("价卡主表更新成功，价卡ID: {}", param.getPriceCardId());
        afterDto.setId(param.getPriceCardId());
        afterDto.setPriceCardName(param.getPriceCardName());
        afterDto.setCardType(param.getCardType());
        afterDto.setCountryCode(param.getCountryCode());
        afterDto.setCurrency(param.getCurrency());
        List<WarehousePriceCardItemCompareDTO.WarehouseItemDTO> warehouseList = new ArrayList<>();
        if (CollUtil.isNotEmpty(param.getReferenceIds())) {
            QueryWrapper<BaseWarehouse> queryWrapper = new QueryWrapper<>();
            queryWrapper.in("id", param.getReferenceIds());
            List<BaseWarehouse> baseWarehouses = baseWarehouseMapper.selectList(queryWrapper);
            if (CollUtil.isNotEmpty(baseWarehouses)) {
                warehouseList = baseWarehouses.stream().map(warehouse -> {
                    WarehousePriceCardItemCompareDTO.WarehouseItemDTO warehouseDTO = new WarehousePriceCardItemCompareDTO.WarehouseItemDTO();
                    warehouseDTO.setId(warehouse.getId());
                    warehouseDTO.setName(warehouse.getWarehouseDesc());
                    warehouseDTO.setCode(warehouse.getWarehouseCode());
                    return warehouseDTO;
                }).toList();
            }
        }
        afterDto.setReferenceIds(warehouseList);
    }

    /**
     * 批量处理费用项
     * 注意：这是全量更新，需要对比数据库已有数据，处理页面上删除的费用项
     */
        // 如果前端传来的费用项列表为空，说明用户要删除所有费用项
    private void batchProcessItems(WarehousePriceCardItemBatchEditParam param, WarehousePriceCardItemCompareDTO afterDto,Map<String, Set<String>> dictValuesMap,Map<String, Map<String, String>> dictCodeToValueMap) {
        List<WarehousePriceCardFeeItemCompareDTO> logItems = Lists.newArrayList();
        if (CollUtil.isEmpty(param.getItems())) {
            log.info("无费用项需要处理");
            log.info("费用项列表为空，删除该价卡的所有现有费用项，价卡ID: {}", param.getPriceCardId());

            // 查询数据库中该价卡的所有现有费用项
            List<WarehousePriceCardItem> existingItems = warehousePriceCardItemService.lambdaQuery()
                    .eq(WarehousePriceCardItem::getPriceCardId, param.getPriceCardId())
                    .list();

            if (CollUtil.isNotEmpty(existingItems)) {
                Set<Long> itemIdsToDelete = existingItems.stream()
                        .map(WarehousePriceCardItem::getId)
                        .collect(Collectors.toSet());

                log.info("删除所有费用项，数量: {}", itemIdsToDelete.size());
            } else {
                log.info("该价卡没有现有费用项，无需删除");
            }
            afterDto.setItems(logItems);
            return;
        }

        // 1. 批量加载字典数据（用于后续校验）
        log.info("开始批量加载字典数据...");

        // 2. 将字典映射数据传递给校验器
        warehousePriceCardValidator.setDictValuesMap(dictValuesMap);
        warehousePriceCardValidator.setDictCodeToValueMap(dictCodeToValueMap);
        log.info("字典数据加载完成");

        // 3. 将批量编辑参数转换为导入DTO格式（以便复用导入校验逻辑）
        List<WarehousePriceCardImportDTO> importDTOList = convertToImportDTOList(param.getItems());

        // 3.1 设置行号（必须在重复数据校验之前设置）
        for (int i = 0; i < importDTOList.size(); i++) {
            importDTOList.get(i).setRowIndex(i + 1);
        }

        // 4. 重复数据校验
        log.info("开始重复数据校验...");
        checkDuplicateDataForBatchEdit(importDTOList);

        // 5. 逐行校验（必填字段、字典值、数值格式、计费条件等）
        log.info("开始逐行数据校验...");
        List<String> validationErrors = new ArrayList<>();
        for (int i = 0; i < importDTOList.size(); i++) {
            WarehousePriceCardImportDTO dto = importDTOList.get(i);
            // 行号已在步骤3.1中设置

            // 执行完整的校验逻辑（但不转换中文为code，因为批量编辑时字段已经是code）
            validateBatchEditItem(dto);

            // 收集错误信息
            if (dto.hasErrors()) {
                validationErrors.add(String.format("第%d条：%s", i + 1, String.join("; ", dto.getErrors())));
            }
        }

        // 如果有校验错误，抛出异常
        if (!validationErrors.isEmpty()) {
            String errorMsg = "批量编辑数据校验失败：\n" + String.join("\n", validationErrors);
            log.error("批量编辑数据校验失败：{}", errorMsg);
            throw new IllegalArgumentException(errorMsg);
        }
        log.info("逐行数据校验通过");

        // 6. 区间交叉和断层校验
        log.info("开始区间交叉和断层校验...");
        Map<Integer, List<String>> rangeErrors = rangeOverlapValidator.validateRangeOverlapForBatchEdit(param.getItems());
        if (!rangeErrors.isEmpty()) {
            // 分类收集交叉错误和断层警告
            List<String> overlapErrors = new ArrayList<>();
            List<String> gapWarnings = new ArrayList<>();
            
            for (Map.Entry<Integer, List<String>> entry : rangeErrors.entrySet()) {
                String errorPrefix = "第" + (entry.getKey() + 1) + "条：";
                for (String error : entry.getValue()) {
                    // 根据错误信息内容判断是交叉还是断层
                    if (error.contains("重叠") || error.contains("交叉")) {
                        overlapErrors.add(errorPrefix + error);
                    } else if (error.contains("断层") || error.contains("缺少") || error.contains("未能覆盖")) {
                        gapWarnings.add(errorPrefix + error);
                    } else {
                        // 其他错误也归入交叉错误
                        overlapErrors.add(errorPrefix + error);
                    }
                }
            }
            
            // 构建详细的错误消息
            StringBuilder errorMsg = new StringBuilder("批量编辑数据校验失败：\n");
            
            if (!overlapErrors.isEmpty()) {
                errorMsg.append("\n【区间交叉错误】\n");
                errorMsg.append(String.join("\n", overlapErrors));
            }
            
            if (!gapWarnings.isEmpty()) {
                if (!overlapErrors.isEmpty()) {
                    errorMsg.append("\n");
                }
                errorMsg.append("\n【范围断层警告】\n");
                errorMsg.append(String.join("\n", gapWarnings));
            }
            
            log.error("批量编辑区间校验失败：{}", errorMsg);
            throw new IllegalArgumentException(errorMsg.toString());
        }
        log.info("区间交叉和断层校验通过");

        // 7. 库龄与计费单位匹配校验
        log.info("开始库龄与计费单位匹配校验...");
        validateStorageAgeUnitMatchForBatchEdit(importDTOList);
        log.info("库龄与计费单位匹配校验通过");

        // 8. 标签数参数冲突校验
        log.info("开始标签数参数冲突校验...");
        validateTagCountConflictForBatchEdit(importDTOList);
        log.info("标签数参数冲突校验通过");

        // 9. 查询数据库中该价卡的所有现有费用项（未删除的）
        List<WarehousePriceCardItem> existingItems = warehousePriceCardItemService.lambdaQuery()
                .eq(WarehousePriceCardItem::getPriceCardId, param.getPriceCardId())
                .list();

        Set<Long> existingItemIds = existingItems.stream()
                .map(WarehousePriceCardItem::getId)
                .collect(Collectors.toSet());

        log.info("数据库中现有费用项数量: {}", existingItemIds.size());

        // 10. 收集前端传来的所有费用项ID（有ID的才是已存在的）
        Set<Long> frontendItemIds = param.getItems().stream()
                .map(WarehousePriceCardItemBatchEditParam.WarehousePriceCardItemParam::getId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        log.info("前端传来的已存在费用项数量: {}", frontendItemIds.size());

        // 11. 找出需要删除的费用项ID（数据库中有但前端列表中没有）
        Set<Long> itemIdsToDelete = existingItemIds.stream()
                .filter(id -> !frontendItemIds.contains(id))
                .collect(Collectors.toSet());

        if (CollUtil.isNotEmpty(itemIdsToDelete)) {
            log.info("需要逻辑删除的费用项数量: {}, ID列表: {}", itemIdsToDelete.size(), itemIdsToDelete);
            deleteItemsAndExpressions(itemIdsToDelete);
        }

        // 12. 处理库龄阶梯费（分组和生成累加表达式）
        log.info("开始处理库龄阶梯费...");
        processStorageAgeItems(importDTOList);

        // 13. 处理新增和更新的费用项
        List<WarehousePriceCardItem> itemsToSave = new ArrayList<>();
        List<WarehousePriceCardItemBatchEditParam.WarehousePriceCardItemParam> itemParamsToSave = new ArrayList<>();
        List<WarehousePriceCardItem> itemsToUpdate = new ArrayList<>();

        for (int i = 0; i < param.getItems().size(); i++) {
            WarehousePriceCardItemBatchEditParam.WarehousePriceCardItemParam itemParam = param.getItems().get(i);
            WarehousePriceCardImportDTO importDTO = importDTOList.get(i);

            try {
                // 解析条件规则
                List<ConditionRuleResult> conditionResults = parseConditionRules(itemParam);
                log.debug("费用项ID: {}, 解析条件规则结果数量: {}", itemParam.getId(), conditionResults.size());

                // 生成收费表达式（使用导入逻辑）
                String calculationExpression = generateCalculationExpression(importDTO, conditionResults);
                log.debug("费用项ID: {}, 生成的计费表达式: {}", itemParam.getId(), calculationExpression);

                // 特殊处理：如果表达式为空或为"1"，记录详细信息
                if (StringUtils.isBlank(calculationExpression) || "1".equals(calculationExpression)) {
                    log.warn("费用项ID: {} 生成的表达式为空或默认值，详细信息 - 费项分类: {}, 费用项: {}, 单位1: {}, 金额1: {}, 条件数量: {}",
                            itemParam.getId(), itemParam.getFeeCategory(), itemParam.getFeeItem(),
                            itemParam.getBillingUnit1(), itemParam.getChargedAmount1(), conditionResults.size());
                }

                // 构建费用项实体
                WarehousePriceCardItem item = buildWarehousePriceCardItem(param.getPriceCardId(), itemParam, calculationExpression);

                // 根据是否有ID判断新增还是更新
                if (itemParam.getId() != null) {
                    itemsToUpdate.add(item);
                } else {
                    itemsToSave.add(item);
                    itemParamsToSave.add(itemParam);
                }

                log.debug("费用项处理完成，费项分类: {}, 费用项: {}, 操作类型: {}",
                        itemParam.getFeeCategory(), itemParam.getFeeItem(),
                        itemParam.getId() != null ? "更新" : "新增");

            } catch (Exception e) {
                log.error("处理费用项失败，费项分类: {}, 费用项: {}",
                        itemParam.getFeeCategory(), itemParam.getFeeItem(), e);
                throw new BusinessException("处理费用项失败: " + e.getMessage(), e);
            }
        }

        // 批量保存新增的费用项
        if (CollUtil.isNotEmpty(itemsToSave)) {
            warehousePriceCardItemService.saveBatch(itemsToSave);
            log.info("批量新增费用项成功，数量: {}", itemsToSave.size());

            // 保存新增费用项的条件表达式（saveBatch后，itemsToSave中的对象会自动填充ID）
            for (int i = 0; i < itemsToSave.size(); i++) {
                WarehousePriceCardItem savedItem = itemsToSave.get(i);
                WarehousePriceCardItemBatchEditParam.WarehousePriceCardItemParam itemParam = itemParamsToSave.get(i);

                List<ConditionRuleResult> conditionResults = parseConditionRules(itemParam);
                List<PriceCardItemExpression> priceCardItemExpressions = savePriceCardItemExpressions(savedItem.getId(), itemParam, conditionResults);
                WarehousePriceCardFeeItemCompareDTO itemCompare = new WarehousePriceCardFeeItemCompareDTO();
                buildFeeItemCompare(savedItem, itemCompare);
                itemCompare.setParticipateAllocationStr(savedItem.getParticipateAllocation() == 1 ? PriceCardConstants.YES : PriceCardConstants.NO);
                List<WarehousePriceCardFeeItemConditionCompareDTO> conditionCompareList = new ArrayList<>();
                if (CollUtil.isNotEmpty(priceCardItemExpressions)) {
                    // 从 itemParam 遍历 conditions，而不是从 itemCompare
                    priceCardItemExpressions.forEach(condition -> {
                        WarehousePriceCardFeeItemConditionCompareDTO conditionCompare = new WarehousePriceCardFeeItemConditionCompareDTO();
                        buildConditionCompare(condition, conditionCompare);
                        conditionCompareList.add(conditionCompare);
                    });
                }
                itemCompare.setConditions(conditionCompareList);
                logItems.add(itemCompare);
            }
        }

        // 批量更新费用项
        if (CollUtil.isNotEmpty(itemsToUpdate)) {
            warehousePriceCardItemService.updateBatchById(itemsToUpdate);
            log.info("批量更新费用项成功，数量: {}", itemsToUpdate.size());

            // 更新费用项的条件表达式（先逻辑删除旧的，再保存新的）
            for (WarehousePriceCardItem updatedItem : itemsToUpdate) {
                // 逻辑删除旧的条件表达式（MyBatis-Plus会自动设置is_deleted=1）
                priceCardItemExpressionService.lambdaUpdate()
                        .eq(PriceCardItemExpression::getCardItemId, updatedItem.getId())
                        .remove();

                // 查找对应的参数
                WarehousePriceCardItemBatchEditParam.WarehousePriceCardItemParam itemParam =
                        param.getItems().stream()
                                .filter(p -> updatedItem.getId().equals(p.getId()))
                                .findFirst()
                                .orElse(null);
                List<PriceCardItemExpression> priceCardItemExpressions = new ArrayList<>();
                if (itemParam != null) {
                    List<ConditionRuleResult> conditionResults = parseConditionRules(itemParam);
                    priceCardItemExpressions = savePriceCardItemExpressions(updatedItem.getId(), itemParam, conditionResults);
                }
                WarehousePriceCardFeeItemCompareDTO itemCompare = new WarehousePriceCardFeeItemCompareDTO();
                buildFeeItemCompare(updatedItem, itemCompare);
                itemCompare.setParticipateAllocationStr(updatedItem.getParticipateAllocation() == 1 ? PriceCardConstants.YES : PriceCardConstants.NO);
                List<WarehousePriceCardFeeItemConditionCompareDTO> conditionCompareList = new ArrayList<>();
                if (CollUtil.isNotEmpty(priceCardItemExpressions)){
                    // 从 itemParam 遍历 conditions，而不是从 itemCompare
                    priceCardItemExpressions.forEach(condition -> {
                        WarehousePriceCardFeeItemConditionCompareDTO conditionCompare = new WarehousePriceCardFeeItemConditionCompareDTO();
                        buildConditionCompare(condition, conditionCompare);
                        conditionCompareList.add(conditionCompare);
                    });
                }
                itemCompare.setConditions(conditionCompareList);
                logItems.add(itemCompare);
            }
        }
        afterDto.setItems(logItems);
    }

    private void buildFeeItemCompare(WarehousePriceCardItem itemParam, WarehousePriceCardFeeItemCompareDTO itemCompare) {
        itemCompare.setId(itemParam.getId());
        itemCompare.setFeeCategory(itemParam.getFeeCategory());
        itemCompare.setFeeItem(itemParam.getFeeItem());
        if (StringUtils.isNotBlank(itemParam.getInboundAttr())) {
            itemCompare.setInboundAttr(itemParam.getInboundAttr());
        }
        if (StringUtils.isNotBlank(itemParam.getDeliveryMode())) {
            itemCompare.setDeliveryMode(itemParam.getDeliveryMode());
        }
        if (StringUtils.isNotBlank(itemParam.getInboundMode())) {
            itemCompare.setInboundMode(itemParam.getInboundMode());
        }
        if (StringUtils.isNotBlank(itemParam.getInventoryType())) {
            itemCompare.setInventoryType(itemParam.getInventoryType());
        }
        if (StringUtils.isNotBlank(itemParam.getDeliveryMode())) {
            itemCompare.setDeliveryMode(itemParam.getDeliveryMode());
        }
        if (StringUtils.isNotBlank(itemParam.getOrderAttr())) {
            itemCompare.setOrderAttr(itemParam.getOrderAttr());
        }
        itemCompare.setChargedAmount1(itemParam.getChargedAmount1());
        itemCompare.setBillingUnit1(itemParam.getBillingUnit1());
        if (Objects.nonNull(itemParam.getChargedAmount2())) {
            itemCompare.setChargedAmount2(itemParam.getChargedAmount2());
        }
        if (Objects.nonNull(itemParam.getBillingUnit2())) {
            itemCompare.setBillingUnit2(itemParam.getBillingUnit2());
        }
        if (Objects.nonNull(itemParam.getMaxCharge())) {
            itemCompare.setMaxCharge(itemParam.getMaxCharge());
        }
        if (Objects.nonNull(itemParam.getParticipateAllocation())) {
            itemCompare.setParticipateAllocation(itemParam.getParticipateAllocation());
        }
    }


    /**
     * 库龄与计费单位匹配校验（批量编辑）
     */
    private void validateStorageAgeUnitMatchForBatchEdit(List<WarehousePriceCardImportDTO> importDTOList) {
        List<String> errors = new ArrayList<>();

        for (int i = 0; i < importDTOList.size(); i++) {
            WarehousePriceCardImportDTO dto = importDTOList.get(i);

            // 调用校验方法
            warehousePriceCardValidator.validateStorageAgeUnitMatch(dto);

            // 收集错误信息
            if (dto.hasErrors()) {
                errors.add(String.format("第%d条：%s", i + 1, String.join("; ", dto.getErrors())));
            }
        }

        // 如果有错误，抛出异常
        if (!errors.isEmpty()) {
            String errorMsg = "批量编辑数据存在库龄与计费单位不匹配：\n" + String.join("\n", errors);
            log.error("批量编辑库龄单位匹配校验失败：{}", errorMsg);
            throw new IllegalArgumentException(errorMsg);
        }
    }

    /**
     * 标签数参数冲突校验（批量编辑）
     */
    private void validateTagCountConflictForBatchEdit(List<WarehousePriceCardImportDTO> importDTOList) {
        List<String> errors = new ArrayList<>();

        for (int i = 0; i < importDTOList.size(); i++) {
            WarehousePriceCardImportDTO dto = importDTOList.get(i);

            // 调用校验方法
            warehousePriceCardValidator.validateTagCountConflict(dto);

            // 收集错误信息
            if (dto.hasErrors()) {
                errors.add(String.format("第%d条：%s", i + 1, String.join("; ", dto.getErrors())));
            }
        }

        // 如果有错误，抛出异常
        if (!errors.isEmpty()) {
            String errorMsg = "批量编辑数据存在标签数参数冲突：\n" + String.join("\n", errors);
            log.error("批量编辑标签数参数冲突校验失败：{}", errorMsg);
            throw new BusinessException(errorMsg);
        }
    }

    /**
     * 解析条件规则
     */
    @SneakyThrows
    private List<ConditionRuleResult> parseConditionRules(WarehousePriceCardItemBatchEditParam.WarehousePriceCardItemParam itemParam) {
        List<ConditionRuleResult> results = new ArrayList<>();

        if (CollUtil.isEmpty(itemParam.getConditions())) {
            return results;
        }

        for (WarehousePriceCardItemBatchEditParam.WarehousePriceCardItemConditionParam condition : itemParam.getConditions()) {
            if (StringUtils.isBlank(condition.getConditionCode())) {
                log.debug("条件代码为空，跳过");
                continue;
            }

            log.debug("解析条件 - conditionCode: {}, conditionExpressionName: {}", 
                    condition.getConditionCode(), condition.getConditionExpressionName());

            // 注意：这里与导入的差异是，conditionExpressionName已经是处理后的值（可能是规则文本或空）
            // 直接使用RuleParser解析（只传2个参数：conditionCode 和 ruleText）
            ConditionRuleResult result = ruleParser.parse(
                    condition.getConditionCode(),
                    condition.getConditionExpressionName()
            );
            
            if (result != null) {
                log.debug("条件解析成功 - expression: {}", result.getExpression());
                results.add(result);
            } else {
                log.warn("条件解析失败 - conditionCode: {}, conditionExpressionName: {}", 
                        condition.getConditionCode(), condition.getConditionExpressionName());
            }
        }

        return results;
    }

    /**
     * 生成收费表达式（复用导入逻辑）
     */
    @SneakyThrows
    private String generateCalculationExpression(
            WarehousePriceCardImportDTO importDTO,
            List<ConditionRuleResult> conditionResults) {

        log.debug("生成收费表达式 - 库龄表达式: {}, 条件数量: {}", 
                importDTO.getCalculationExpression(), conditionResults.size());

        // 如果库龄阶梯费已经生成了表达式，直接返回
        if (StringUtils.isNotBlank(importDTO.getCalculationExpression())) {
            log.debug("使用库龄阶梯费表达式: {}", importDTO.getCalculationExpression());
            return importDTO.getCalculationExpression();
        }

        // 使用ExpressionBuilder生成表达式（处理普通费用、超额费等）
        String expression = expressionBuilder.build(importDTO, conditionResults);
        String finalExpression = expression != null ? expression : "1";
        
        log.debug("ExpressionBuilder生成表达式: {} -> 最终表达式: {}", expression, finalExpression);
        return finalExpression;
    }

    /**
     * 处理库龄阶梯费数据（分组和生成累加表达式）
     */
    private void processStorageAgeItems(List<WarehousePriceCardImportDTO> importDTOList) {
        Map<String, List<WarehousePriceCardImportDTO>> storageAgeGroups =
                storageAgeProcessor.groupAndSort(importDTOList);

        if (CollUtil.isEmpty(storageAgeGroups)) {
            log.debug("未发现库龄阶梯费数据");
            return;
        }
        for (Map.Entry<String, List<WarehousePriceCardImportDTO>> entry : storageAgeGroups.entrySet()) {
            List<WarehousePriceCardImportDTO> group = entry.getValue();
            storageAgeProcessor.generateExpressions(group);
            log.info("库龄分组 {} 生成表达式完成，共 {} 个阶梯", entry.getKey(), group.size());
        }
    }

    /**
     * 将批量编辑参数转换为导入DTO列表
     */
    private List<WarehousePriceCardImportDTO> convertToImportDTOList(
            List<WarehousePriceCardItemBatchEditParam.WarehousePriceCardItemParam> items) {

        List<WarehousePriceCardImportDTO> dtoList = new ArrayList<>();

        for (WarehousePriceCardItemBatchEditParam.WarehousePriceCardItemParam item : items) {
            WarehousePriceCardImportDTO dto = new WarehousePriceCardImportDTO();

            // 基本字段（批量编辑中字段已经是code，直接使用）
            dto.setFeeCategoryCode(item.getFeeCategory());
            dto.setFeeCategory(item.getFeeCategory());
            dto.setFeeItemCode(item.getFeeItem());
            dto.setFeeItem(item.getFeeItem());
            dto.setInboundAttrCode(item.getInboundAttr());
            dto.setInboundAttr(item.getInboundAttr());
            dto.setTransportModeCode(item.getTransportMode());
            dto.setTransportMode(item.getTransportMode());
            dto.setInboundModeCode(item.getInboundMode());
            dto.setInboundMode(item.getInboundMode());
            dto.setInventoryTypeCode(item.getInventoryType());
            dto.setInventoryType(item.getInventoryType());
            dto.setDeliveryModeCode(item.getDeliveryMode());
            dto.setDeliveryMode(item.getDeliveryMode());
            dto.setOrderAttrCode(item.getOrderAttr());
            dto.setOrderAttr(item.getOrderAttr());

            // 计费相关
            dto.setChargedAmount1(item.getChargedAmount1() != null ? item.getChargedAmount1().toString() : null);
            dto.setBillingUnit1(item.getBillingUnit1());
            dto.setBillingUnit1Code(item.getBillingUnit1());  // 批量编辑中单位已经是标准格式
            dto.setChargedAmount2(item.getChargedAmount2() != null ? item.getChargedAmount2().toString() : null);
            dto.setBillingUnit2(item.getBillingUnit2());
            dto.setBillingUnit2Code(item.getBillingUnit2());  // 批量编辑中单位已经是标准格式
            dto.setMaxCharge(item.getMaxCharge() != null ? item.getMaxCharge().toString() : null);

            // 是否参与分仓分渠道（Integer转String，0/1）
            if (item.getParticipateAllocation() != null) {
                ParticipateAllocationEnum participateEnum = ParticipateAllocationEnum.fromValue(item.getParticipateAllocation());
                if (participateEnum != null) {
                    dto.setParticipateAllocationCode(String.valueOf(participateEnum.getValue()));
                    dto.setParticipateAllocation(participateEnum.getText());  // 转换为"是"/"否"
                }
            }

            // 计费条件（从conditions数组中提取）
            if (CollUtil.isNotEmpty(item.getConditions())) {
                for (int i = 0; i < item.getConditions().size() && i < 3; i++) {
                    WarehousePriceCardItemBatchEditParam.WarehousePriceCardItemConditionParam condition =
                            item.getConditions().get(i);

                    if (i == 0) {
                        dto.setBillingCondition1Code(condition.getConditionCode());
                        dto.setBillingCondition1(condition.getConditionNameCn());
                        dto.setConditionRule1(condition.getConditionExpressionName());
                    } else if (i == 1) {
                        dto.setBillingCondition2Code(condition.getConditionCode());
                        dto.setBillingCondition2(condition.getConditionNameCn());
                        dto.setConditionRule2(condition.getConditionExpressionName());
                    } else {
                        dto.setBillingCondition3Code(condition.getConditionCode());
                        dto.setBillingCondition3(condition.getConditionNameCn());
                        dto.setConditionRule3(condition.getConditionExpressionName());
                    }
                }
            }

            dtoList.add(dto);
        }

        return dtoList;
    }

    /**
     * 构建费用项实体
     */
    private WarehousePriceCardItem buildWarehousePriceCardItem(
            Long priceCardId,
            WarehousePriceCardItemBatchEditParam.WarehousePriceCardItemParam itemParam,
            String calculationExpression) {

        WarehousePriceCardItem item = new WarehousePriceCardItem();

        // ID（更新时有值）
        if (itemParam.getId() != null) {
            item.setId(itemParam.getId());
        }

        // 基本字段
        item.setPriceCardId(priceCardId);
        item.setFeeCategory(itemParam.getFeeCategory());
        item.setFeeItem(itemParam.getFeeItem());
        item.setInboundAttr(itemParam.getInboundAttr());
        item.setTransportMode(itemParam.getTransportMode());
        item.setInboundMode(itemParam.getInboundMode());
        item.setInventoryType(itemParam.getInventoryType());
        item.setDeliveryMode(itemParam.getDeliveryMode());
        item.setOrderAttr(itemParam.getOrderAttr());

        // 计算公式和金额
        item.setCalculationFormula(calculationExpression);
        item.setChargedAmount1(itemParam.getChargedAmount1());
        item.setBillingUnit1(itemParam.getBillingUnit1());
        item.setChargedAmount2(itemParam.getChargedAmount2());
        item.setBillingUnit2(itemParam.getBillingUnit2());
        item.setMaxCharge(itemParam.getMaxCharge());

        // 是否参与分仓分渠道
        if (itemParam.getParticipateAllocation() != null) {
            ParticipateAllocationEnum participateEnum = ParticipateAllocationEnum.fromValue(itemParam.getParticipateAllocation());
            if (participateEnum != null) {
                item.setParticipateAllocation(participateEnum.getValue());
            }
        }

        return item;
    }

    /**
     * 保存费用项条件表达式（复用导入逻辑）
     */
    private List<PriceCardItemExpression> savePriceCardItemExpressions(Long itemId, WarehousePriceCardItemBatchEditParam.WarehousePriceCardItemParam itemParam, List<ConditionRuleResult> conditionResults) {
        List<PriceCardItemExpression> expressions = new ArrayList<>();
        for (int i = 0; i < itemParam.getConditions().size(); i++) {
            ConditionRuleResult result = null;
            if (CollUtil.isNotEmpty(conditionResults) && conditionResults.size() > i) {
                result = conditionResults.get(i);
            }
            WarehousePriceCardItemBatchEditParam.WarehousePriceCardItemConditionParam condition =
                    itemParam.getConditions().get(i);

            // 使用公共方法构建单个表达式对象（与导入逻辑一致）
            PriceCardItemExpression expression = buildSingleExpression(
                    itemId,
                    condition.getConditionCode(),
                    condition.getConditionNameCn(),
                    condition.getConditionExpressionName(),
                    result,
                    i + 1
            );

            expressions.add(expression);
        }

        priceCardItemExpressionService.saveBatch(expressions);

        log.debug("保存费用项条件表达式成功，费用项ID: {}, 条件数量: {}", itemId, expressions.size());
        return expressions;
    }

    /**
     * 构建单个价卡项表达式对象（复用导入逻辑）
     *
     * @param itemId        价卡项ID
     * @param conditionCode 条件代码
     * @param conditionName 条件名称
     * @param originalText  原始文本
     * @param result        解析结果
     * @param sortOrder     排序顺序
     * @return 价卡项表达式对象
     */
    private PriceCardItemExpression buildSingleExpression(Long itemId, String conditionCode,
                                                          String conditionName, String originalText,
                                                          ConditionRuleResult result, int sortOrder) {
        PriceCardItemExpression expression = new PriceCardItemExpression();
        expression.setCardItemId(itemId);
        expression.setCardType(PriceCardTypeEnum.WAREHOUSE.getCode());  // 设置价卡类型
        expression.setConditionCode(conditionCode);
        expression.setConditionNameCn(conditionName);

        expression.setSortOrder(sortOrder);
        if (Objects.nonNull(result)) {
            expression.setConditionExpressionText(result.getExpression());
            // 序列化条件参数为JSON
            String paramsJson = serializeConditionParams(result.getParams());
            expression.setConditionParam(paramsJson);
            expression.setConditionExpressionName(originalText);
        } else {
            expression.setConditionExpressionText(Boolean.TRUE.toString().toLowerCase(Locale.ROOT));
            expression.setConditionParam(StringUtils.EMPTY);
            expression.setConditionExpressionName(StringUtils.EMPTY);
        }

        return expression;
    }

    /**
     * 判断是否为布尔标签类型条件（自提标签、加急标签）
     */
    private boolean isBooleanFlagCondition(String conditionCode) {
        return "selfPickupFlag".equals(conditionCode) || "urgentFlag".equals(conditionCode);
    }

    /**
     * 序列化条件参数为JSON字符串
     *
     * @param params 条件参数Map
     * @return JSON字符串
     */
    @SneakyThrows
    private String serializeConditionParams(Map<String, Object> params) {
        return OBJECT_MAPPER.writeValueAsString(params);
    }

    /**
     * 查找匹配的参数
     * 匹配规则：费项分类+费用项+入库属性+国际运输方式+入库方式+库存类型+派送方式+订单属性+计费条件
     */
    private WarehousePriceCardItemBatchEditParam.WarehousePriceCardItemParam findMatchingParam(
            List<WarehousePriceCardItemBatchEditParam.WarehousePriceCardItemParam> params,
            WarehousePriceCardItem item) {

        // 先查询该费用项的所有条件表达式
        List<PriceCardItemExpression> itemExpressions = priceCardItemExpressionService.lambdaQuery()
                .eq(PriceCardItemExpression::getCardItemId, item.getId())
                .eq(PriceCardItemExpression::getCardType, PriceCardTypeEnum.WAREHOUSE.getCode())
                .orderByAsc(PriceCardItemExpression::getSortOrder)
                .list();

        // 构建实体的唯一标识key
        String itemKey = buildItemUniqueKey(item, itemExpressions);

        // 在参数列表中查找匹配的项
        return params.stream()
                .filter(p -> p.getId() == null) // 只匹配没有ID的参数（新增的）
                .filter(p -> {
                    // 构建参数的唯一标识key
                    String paramKey = buildParamUniqueKey(p);
                    return itemKey.equals(paramKey);
                })
                .findFirst()
                .orElse(null);
    }

    /**
     * 构建费用项实体的唯一标识key
     * 包含：费项分类+费用项+入库属性+国际运输方式+入库方式+库存类型+派送方式+订单属性+计费条件和规则
     */
    private String buildItemUniqueKey(WarehousePriceCardItem item, List<PriceCardItemExpression> expressions) {
        List<String> keyParts = new ArrayList<>();
        keyParts.add(nullToEmpty(item.getFeeCategory()));
        keyParts.add(nullToEmpty(item.getFeeItem()));
        keyParts.add(nullToEmpty(item.getInboundAttr()));
        keyParts.add(nullToEmpty(item.getTransportMode()));
        keyParts.add(nullToEmpty(item.getInboundMode()));
        keyParts.add(nullToEmpty(item.getInventoryType()));
        keyParts.add(nullToEmpty(item.getDeliveryMode()));
        keyParts.add(nullToEmpty(item.getOrderAttr()));

        // 添加条件表达式信息（最多3个条件）
        for (int i = 0; i < 3; i++) {
            if (i < expressions.size()) {
                PriceCardItemExpression expr = expressions.get(i);
                keyParts.add(nullToEmpty(expr.getConditionCode()));
                keyParts.add(nullToEmpty(expr.getConditionExpressionName()));
            } else {
                keyParts.add("");
                keyParts.add("");
            }
        }

        return String.join("#|#", keyParts);
    }

    /**
     * 构建参数的唯一标识key
     * 包含：费项分类+费用项+入库属性+国际运输方式+入库方式+库存类型+派送方式+订单属性+计费条件和规则
     */
    private String buildParamUniqueKey(WarehousePriceCardItemBatchEditParam.WarehousePriceCardItemParam param) {
        List<String> keyParts = new ArrayList<>();
        keyParts.add(nullToEmpty(param.getFeeCategory()));
        keyParts.add(nullToEmpty(param.getFeeItem()));
        keyParts.add(nullToEmpty(param.getInboundAttr()));
        keyParts.add(nullToEmpty(param.getTransportMode()));
        keyParts.add(nullToEmpty(param.getInboundMode()));
        keyParts.add(nullToEmpty(param.getInventoryType()));
        keyParts.add(nullToEmpty(param.getDeliveryMode()));
        keyParts.add(nullToEmpty(param.getOrderAttr()));

        // 添加条件信息（最多3个条件）
        List<WarehousePriceCardItemBatchEditParam.WarehousePriceCardItemConditionParam> conditions =
                param.getConditions();
        for (int i = 0; i < 3; i++) {
            if (conditions != null && i < conditions.size()) {
                WarehousePriceCardItemBatchEditParam.WarehousePriceCardItemConditionParam condition =
                        conditions.get(i);
                keyParts.add(nullToEmpty(condition.getConditionCode()));
                keyParts.add(nullToEmpty(condition.getConditionExpressionName()));
            } else {
                keyParts.add("");
                keyParts.add("");
            }
        }

        return String.join("#|#", keyParts);
    }

    /**
     * 重复数据校验（批量编辑）
     * 重复判断标准：费项分类+费用项+入库属性+国际运输方式+入库方式+库存类型+派送方式+订单属性+计费条件和规则
     */
    private void checkDuplicateDataForBatchEdit(List<WarehousePriceCardImportDTO> dataList) {
        // 使用Map来分组，key是唯一标识，value是行号列表
        Map<String, List<Integer>> dataMap = new HashMap<>();

        for (WarehousePriceCardImportDTO dto : dataList) {
            // 构建唯一标识key
            String uniqueKey = buildUniqueKeyForBatchEdit(dto);

            // 添加到map中
            dataMap.computeIfAbsent(uniqueKey, k -> new ArrayList<>()).add(dto.getRowIndex());
        }

        // 找出重复的数据
        List<String> duplicateErrors = new ArrayList<>();
        for (Map.Entry<String, List<Integer>> entry : dataMap.entrySet()) {
            List<Integer> rowIndexes = entry.getValue();
            if (rowIndexes.size() > 1) {
                // 有重复数据，记录错误信息
                String rowNumbers = rowIndexes.stream()
                        .map(String::valueOf)
                        .collect(Collectors.joining(","));

                String errorMsg = String.format("第%s条数据重复", rowNumbers);
                duplicateErrors.add(errorMsg);
                log.warn("发现重复数据：{}", errorMsg);
            }
        }

        // 如果有重复数据，抛出异常
        if (!duplicateErrors.isEmpty()) {
            String errorMsg = "批量编辑数据存在重复：\n" + String.join("\n", duplicateErrors);
            log.error("批量编辑重复数据校验失败：{}", errorMsg);
            throw new IllegalArgumentException(errorMsg);
        }
    }

    /**
     * 构建唯一标识key（批量编辑）
     * 包含：费项分类+费用项+入库属性+国际运输方式+入库方式+库存类型+派送方式+订单属性+计费条件和规则
     */
    private String buildUniqueKeyForBatchEdit(WarehousePriceCardImportDTO dto) {
        return String.join("#|#",
                nullToEmpty(dto.getFeeCategory()),
                nullToEmpty(dto.getFeeItem()),
                nullToEmpty(dto.getInboundAttr()),
                nullToEmpty(dto.getTransportMode()),
                nullToEmpty(dto.getInboundMode()),
                nullToEmpty(dto.getInventoryType()),
                nullToEmpty(dto.getDeliveryMode()),
                nullToEmpty(dto.getOrderAttr()),
                nullToEmpty(dto.getBillingCondition1()),
                nullToEmpty(dto.getConditionRule1()),
                nullToEmpty(dto.getBillingCondition2()),
                nullToEmpty(dto.getConditionRule2()),
                nullToEmpty(dto.getBillingCondition3()),
                nullToEmpty(dto.getConditionRule3()),
                nullToEmpty(dto.getBillingUnit1())
        );
    }

    /**
     * null转为空字符串
     */
    private String nullToEmpty(String str) {
        return str == null ? "" : str.trim();
    }

    /**
     * 逐行校验（批量编辑）
     * 注意：批量编辑时字段已经是code，不需要转换中文为code
     */
    /**
     * 批量编辑专用校验方法
     * 与导入校验的主要区别：
     * 1. 字段值已经是code，不需要校验中文值
     * 2. 不需要中文转code
     * 3. 需要校验code是否存在于字典中
     */
    private void validateBatchEditItem(WarehousePriceCardImportDTO dto) {
        // 1. 校验必填字段
        warehousePriceCardValidator.validateRequiredFields(dto);

        // 5. 根据费项分类校验条件字段
        warehousePriceCardValidator.validateConditionalFields(dto);

        // 7. 校验库龄与计费单位的匹配关系
        warehousePriceCardValidator.validateStorageAgeUnitMatch(dto);

        // 8. 校验标签数参数是否冲突
        warehousePriceCardValidator.validateTagCountConflict(dto);

        // 9. 清理不属于当前费项分类的字段
        warehousePriceCardValidator.cleanupIrrelevantFields(dto);
    }

    /**
     * 批量编辑专用：校验字典code值是否存在
     * 与导入不同：导入时校验中文值，批量编辑时校验code值
     */
    private void validateDictCodesForBatchEdit(WarehousePriceCardImportDTO dto) {
        // 从缓存中获取字典code集合
        Map<String, Map<String, String>> dictCodeToValueMap = warehousePriceCardValidator.getDictCodeToValueMapFromCache();

        // 校验费项分类code
        validateDictCode(dto, dto.getFeeCategoryCode(), WarehousePriceCardValidator.DICT_FEE_CATEGORY,
                dictCodeToValueMap, "费项分类");

        // 校验入库属性code
        validateDictCode(dto, dto.getInboundAttrCode(), WarehousePriceCardValidator.DICT_INBOUND_ATTR,
                dictCodeToValueMap, "入库属性");

        // 校验国际运输方式code
        validateDictCode(dto, dto.getTransportModeCode(), WarehousePriceCardValidator.DICT_TRANSPORT_MODE,
                dictCodeToValueMap, "国际运输方式");

        // 校验入库方式code
        validateDictCode(dto, dto.getInboundModeCode(), WarehousePriceCardValidator.DICT_INBOUND_MODE,
                dictCodeToValueMap, "入库方式");

        // 校验库存类型code
        validateDictCode(dto, dto.getInventoryTypeCode(), WarehousePriceCardValidator.DICT_INVENTORY_TYPE,
                dictCodeToValueMap, "库存类型");

        // 校验派送方式code
        validateDictCode(dto, dto.getDeliveryModeCode(), WarehousePriceCardValidator.DICT_DELIVERY_MODE,
                dictCodeToValueMap, "派送方式");

        // 校验订单属性code
        validateDictCode(dto, dto.getOrderAttrCode(), WarehousePriceCardValidator.DICT_ORDER_ATTR,
                dictCodeToValueMap, "订单属性");
    }

    /**
     * 校验单个字典code值是否存在
     * 注意：dictCodeToValueMap的结构是 Map<dictCode, Map<中文, code>>
     * 所以需要检查code是否在values中
     */
    private void validateDictCode(WarehousePriceCardImportDTO dto, String codeValue,
                                    String dictCode, Map<String, Map<String, String>> dictCodeToValueMap,
                                    String fieldName) {
        // 如果值为空，跳过校验（由必填字段校验处理）
        if (StringUtils.isBlank(codeValue)) {
            return;
        }

        // 获取该字典的中文->code映射
        Map<String, String> chineseToCodeMap = dictCodeToValueMap.get(dictCode);
        if (chineseToCodeMap == null) {
            dto.addError(String.format("【%s】字典数据未加载", fieldName));
            return;
        }

        // 检查code是否在values中（因为Map的value是code）
        boolean codeExists = chineseToCodeMap.values().stream()
                .anyMatch(code -> code != null && code.trim().equals(codeValue.trim()));

        if (!codeExists) {
            // 获取所有有效的中文选项（keys）
            String validOptions = chineseToCodeMap.keySet().stream()
                    .filter(StringUtils::isNotBlank)
                    .sorted()
                    .collect(Collectors.joining("或"));

            dto.addError(String.format("【%s】只能填写：%s", fieldName, validOptions));
        }
    }

    /**
     * 逻辑删除费用项及其条件表达式
     *
     * @param itemIds 需要删除的费用项ID集合
     */
    public void deleteItemsAndExpressions(Set<Long> itemIds) {
        if (CollUtil.isEmpty(itemIds)) {
            return;
        }

        // 1. 逻辑删除费用项的条件表达式
        priceCardItemExpressionService.lambdaUpdate()
                .in(PriceCardItemExpression::getCardItemId, itemIds)
                .set(PriceCardItemExpression::getIsDeleted, true).update();
            log.debug("逻辑删除费用项条件表达式成功，费用项ID: {}", itemIds);

        // 2. 逻辑删除费用项本身
        warehousePriceCardItemService.removeByIds(itemIds);

        log.info("逻辑删除费用项及其条件表达式成功，数量: {}", itemIds.size());
    }
}

