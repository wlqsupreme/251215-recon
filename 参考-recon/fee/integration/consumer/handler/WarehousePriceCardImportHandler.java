package org.bsq.tms.fee.integration.consumer.handler;

import cn.hutool.core.collection.CollUtil;
import com.alibaba.fastjson.JSON;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.common.collect.Maps;
import jakarta.annotation.Resource;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.bsq.tms.common.constants.TaskStatusEnum;
import org.bsq.tms.common.handler.ExcelHandler;
import org.bsq.tms.common.service.ICustomerCommonService;
import org.bsq.tms.common.service.IOperationLogSaveService;
import org.bsq.tms.common.task.entity.CommonTaskInfo;
import org.bsq.tms.common.task.vo.TaskResultVO;
import org.bsq.tms.fee.common.constants.ImportErrorMessages;
import org.bsq.tms.fee.common.constants.task.FeeCommonTaskEnum;
import org.bsq.tms.fee.common.enums.PriceCardTypeEnum;
import org.bsq.tms.fee.common.util.ExcelUtils;
import org.bsq.tms.fee.common.util.MapUtils;
import org.bsq.tms.fee.modules.pricecard.builder.ExpressionBuilder;
import org.bsq.tms.fee.modules.pricecard.domain.dto.*;
import org.bsq.tms.fee.modules.pricecard.domain.entity.PriceCardItemExpression;
import org.bsq.tms.fee.modules.pricecard.domain.entity.WarehousePriceCardItem;
import org.bsq.tms.fee.modules.pricecard.service.IPriceCardItemExpressionService;
import org.bsq.tms.fee.modules.pricecard.service.IWarehousePrcConfigService;
import org.bsq.tms.fee.modules.pricecard.service.IWarehousePriceCardItemService;
import org.bsq.tms.fee.modules.pricecard.validator.RangeOverlapValidator;
import org.bsq.tms.fee.modules.pricecard.validator.WarehousePriceCardValidator;
import org.bsq.tms.fee.modules.storage.processor.StorageAgeProcessor;
import org.jeecg.bestqi.dict.DictHandler;
import org.jeecg.common.util.RedisUtil;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 仓库价卡导入 Service 实现类
 */
@Service
@Slf4j
public class WarehousePriceCardImportHandler implements ICustomerCommonService {

    @Resource
    private WarehousePriceCardValidator validator;

    @Resource
    private RuleParser ruleParser;

    @Resource
    private ExpressionBuilder expressionBuilder;

    @Resource
    private StorageAgeProcessor storageAgeProcessor;

    @Resource
    private IWarehousePriceCardItemService warehousePriceCardItemService;

    @Resource
    private IPriceCardItemExpressionService priceCardItemExpressionService;

    @Resource
    private RangeOverlapValidator rangeOverlapValidator;

    @Resource
    private IOperationLogSaveService operationLogSaveService;

    @Resource
    private IWarehousePrcConfigService warehousePrcConfigService;
    @Resource
    private ExcelHandler excelHandler;

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    /**
     * 计费条件最大数量
     */
    private static final int MAX_BILLING_CONDITION_COUNT = 3;

    /**
     * 费用项字典编码
     */
    private static final String DICT_CODE_FEE_ITEM = "price_card_fee_item";

    /**
     * 计费条件索引 - 条件1
     */
    private static final int CONDITION_INDEX_1 = 0;

    /**
     * 计费条件索引 - 条件2
     */
    private static final int CONDITION_INDEX_2 = 1;

    /**
     * 计费条件索引 - 条件3
     */
    private static final int CONDITION_INDEX_3 = 2;
    @Resource
    private DictHandler dictHandler;

    @Resource
    private RedisUtil redisUtil;

    private static final String CACHE_KEY_PREFIX_PRICE_CARD = "pricecard:";

    @Override
    @Transactional(rollbackFor = Exception.class)
    public TaskResultVO invoke(CommonTaskInfo task) {
        TaskResultVO.TaskResultVOBuilder builder = TaskResultVO.builder();
        try {
            String paramJson = task.getParamJson();
            WarehousePriceCardImportParam importParam = JSON.parseObject(paramJson, WarehousePriceCardImportParam.class);
            Long priceCardId = importParam.getPriceCardId();

            // 1. 解析Excel
            ExportCompareDTO afterCompareDTO = new ExportCompareDTO();
            List<WarehousePriceCardImportDTO> dataList = ExcelUtils.parseWarehousePriceCardExcel(task);
            afterCompareDTO.setOssPath(task.getOriginPath());
            afterCompareDTO.setFileName(task.getOriginName());
            log.info("Excel解析完成，共 {} 行数据", dataList.size());

            // 2. 批量加载字典数据（在事务外执行，避免数据源切换失败）
            Map<String, Set<String>> dictValuesMap = dictHandler.queryDictCodeToItemTextsByCodeList(WarehousePriceCardValidator.DICT_CODES_FOR_VALIDATION);
            Map<String, Map<String, String>> dictCodeToValueMap = dictHandler.queryDictCodeToItemTextToValueByCodeList(WarehousePriceCardValidator.DICT_CODES_WITH_BILLING_UNIT);

            // 3. 将字典映射数据传递给校验器
            validator.setDictValuesMap(dictValuesMap);
            validator.setDictCodeToValueMap(dictCodeToValueMap);

            // 4. 重复数据校验
            checkDuplicateData(dataList);

            // 5. 逐行校验（包括字典校验、数据转换）
            int successCount = 0;
            int failCount = 0;
            List<WarehousePriceCardImportDTO> errorDataList = new ArrayList<>();
            List<WarehousePriceCardImportDTO> validDataList = new ArrayList<>();

            for (WarehousePriceCardImportDTO dto : dataList) {
                // 执行校验（校验通过后会自动转换中文为code）
                validator.validate(dto);

                if (dto.hasErrors()) {
                    failCount++;
                    errorDataList.add(dto);
                    log.warn("第 {} 行校验失败: {}", dto.getRowIndex(), dto.getErrors());
                } else {
                    successCount++;
                }
                validDataList.add(dto);
            }

            // 6. 区间交叉和断层校验（需要使用 *Code 字段，在逐行校验后*Code字段已填充）
            rangeOverlapValidator.validateRangeOverlap(dataList);

            // 7. 区间校验后重新统计错误（因为区间校验会向DTO中添加新的错误）
            int originalSuccessCount = successCount;
            int originalFailCount = failCount;
            successCount = 0;
            failCount = 0;
            errorDataList.clear();
            
            for (WarehousePriceCardImportDTO dto : validDataList) {
                if (dto.hasErrors()) {
                    failCount++;
                    errorDataList.add(dto);
                } else {
                    successCount++;
                }
            }

            // 如果错误数量有变化，记录日志
            if (failCount != originalFailCount) {
                log.info("区间校验后重新统计，成功: {} 行（原 {} 行），失败: {} 行（原 {} 行）", 
                        successCount, originalSuccessCount, failCount, originalFailCount);
            }

            List<WarehousePriceCardExcelDTO> errorList = convertErrorExcel(validDataList);
            task.setStatus(TaskStatusEnum.COMPLETED.code());
            // 8. 生成错误文件（如果有错误）
            if (CollUtil.isNotEmpty(errorDataList)) {
                String ossUrl = excelHandler.generateAndUploadFile(errorList, WarehousePriceCardExcelDTO.class, task.getOriginName(), FeeCommonTaskEnum.PRICE_CARD_IMPORT.getOssModule());
                builder.targetFileName(task.getOriginName());
                builder.targetPath(ossUrl);
                builder.taskStatusEnum(TaskStatusEnum.FAILED);
            }

            log.info("校验完成，成功: {} 行，失败: {} 行", successCount, failCount);

            // 9. 如果所有数据校验通过的数据，进行保存处理
            if (errorDataList.isEmpty()) {
                // 9.1 确保费用项字典数据存在
                ensureFeeItemDictExists(validDataList);

                // 9.2 保存数据（在事务中执行）
                processAndSaveData(priceCardId, validDataList, afterCompareDTO);
                log.info("数据保存完成，成功: {} 行", successCount);
                
                // 9.3 调用第三方接口同步价卡配置
                try {
                    warehousePrcConfigService.syncPriceCardToEccang(priceCardId);
                } catch (Exception e) {
                    log.error("同步价卡配置到易仓失败，priceCardId: {}", priceCardId, e);
                    // 不影响主流程，继续执行
                }
                
                // 9.4 设置成功状态
                builder.taskStatusEnum(TaskStatusEnum.COMPLETED);
            }
        } catch (Exception e) {
            log.error("处理导入任务失败, taskId: " + task.getId(), e);
            String message = StringUtils.isNotBlank(e.getMessage()) ? e.getMessage() : "导入失败";
            message = message.length() > 500 ? message.substring(0, 500) : message;
            builder.reason(message);
            builder.taskStatusEnum(TaskStatusEnum.FAILED);
        }

        // 清理缓存
        redisUtil.removeAll(CACHE_KEY_PREFIX_PRICE_CARD + "*");

        TaskResultVO result = builder.build();
        log.info("返回任务结果 - taskId: {}, status: {}", task.getId(), result.getTaskStatusEnum());
        return result;
    }

    public List<WarehousePriceCardExcelDTO> convertErrorExcel(List<WarehousePriceCardImportDTO> errorDataList) {
        // 转换为ExcelDTO格式
        List<WarehousePriceCardExcelDTO> excelDataList = new ArrayList<>();

        for (WarehousePriceCardImportDTO dto : errorDataList) {
            WarehousePriceCardExcelDTO excelDTO = new WarehousePriceCardExcelDTO();

            excelDTO.setRowIndex(dto.getRowIndex());
            excelDTO.setFeeCategory(dto.getFeeCategory());
            excelDTO.setFeeItem(dto.getFeeItem());
            excelDTO.setInboundAttr(dto.getInboundAttr());
            excelDTO.setTransportMode(dto.getTransportMode());
            excelDTO.setInboundMode(dto.getInboundMode());
            excelDTO.setInventoryType(dto.getInventoryType());
            excelDTO.setDeliveryMode(dto.getDeliveryMode());
            excelDTO.setOrderAttr(dto.getOrderAttr());

            // 计费条件和规则（固定3个）
            excelDTO.setBillingCondition1(dto.getBillingCondition1());
            excelDTO.setConditionRule1(dto.getConditionRule1());
            excelDTO.setBillingCondition2(dto.getBillingCondition2());
            excelDTO.setConditionRule2(dto.getConditionRule2());
            excelDTO.setBillingCondition3(dto.getBillingCondition3());
            excelDTO.setConditionRule3(dto.getConditionRule3());

            excelDTO.setChargedAmount1(dto.getChargedAmount1());
            excelDTO.setBillingUnit1(dto.getBillingUnit1());
            excelDTO.setChargedAmount2(dto.getChargedAmount2());
            excelDTO.setBillingUnit2(dto.getBillingUnit2());
            excelDTO.setMaxCharge(dto.getMaxCharge() != null ? dto.getMaxCharge() : "");
            excelDTO.setParticipateAllocation(dto.getParticipateAllocation());

            // 异常信息（用逗号拼接）
            String errorMessage = StringUtils.join(dto.getErrors(), "； ");
            excelDTO.setErrorMessage(errorMessage);
            excelDataList.add(excelDTO);
        }

        return excelDataList;
    }

    /**
     * 检查重复数据
     * 重复判断标准：费项分类+费用项+入库属性+国际运输方式+入库方式+库存类型+派送方式+订单属性+计费条件和规则
     */
    private void checkDuplicateData(List<WarehousePriceCardImportDTO> dataList) {
        // 使用Map来分组，key是唯一标识，value是行号列表
        Map<String, List<Integer>> dataMap = new HashMap<>();

        for (WarehousePriceCardImportDTO dto : dataList) {
            // 构建唯一标识key
            String uniqueKey = buildUniqueKey(dto);

            // 添加到map中
            dataMap.computeIfAbsent(uniqueKey, k -> new ArrayList<>()).add(dto.getRowIndex());
        }

        // 找出重复的数据
        for (Map.Entry<String, List<Integer>> entry : dataMap.entrySet()) {
            List<Integer> rowIndexes = entry.getValue();
            if (rowIndexes.size() > 1) {
                // 有重复数据，给所有重复行添加错误信息
                String rowNumbers = rowIndexes.stream()
                        .map(String::valueOf)
                        .collect(Collectors.joining(","));

                String errorMsg = String.format(ImportErrorMessages.DATA_DUPLICATE, rowNumbers);

                // 给每一行都添加错误信息
                for (Integer rowIndex : rowIndexes) {
                    dataList.stream().filter(d -> d.getRowIndex().equals(rowIndex))
                            .findFirst().ifPresent(dto -> dto.addError(errorMsg));
                }

                log.warn("发现重复数据：{}", errorMsg);
            }
        }
    }

    /**
     * 构建唯一标识key
     * 包含：费项分类+费用项+入库属性+国际运输方式+入库方式+库存类型+派送方式+订单属性+计费条件和规则
     */
    private String buildUniqueKey(WarehousePriceCardImportDTO dto) {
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
     * 确保费用项字典数据存在
     * 检查 validDataList 中的 feeItemCode 是否在字典项 price_card_fee_item 中
     * 如果不存在，则新增到字典项表中
     *
     * @param validDataList 校验通过的数据列表
     */
    private void ensureFeeItemDictExists(List<WarehousePriceCardImportDTO> validDataList) {
        if (CollUtil.isEmpty(validDataList)) {
            return;
        }

        log.info("开始检查并补充费用项字典数据");

        // 1. 从 validDataList 中提取所有的 feeItemCode 和 feeItem（去重）
        Map<String, String> feeItemMap = new LinkedHashMap<>();
        for (WarehousePriceCardImportDTO dto : validDataList) {
            String feeItemCode = dto.getFeeItemCode();
            String feeItem = dto.getFeeItem();
            if (StringUtils.isNotBlank(feeItemCode) && StringUtils.isNotBlank(feeItem)) {
                feeItemMap.putIfAbsent(feeItemCode, feeItem);
            }
        }

        if (feeItemMap.isEmpty()) {
            log.info("没有需要检查的费用项数据");
            return;
        }
        Map<String, Map<String, String>> dictCodeToValueMap = Maps.newHashMap();
        dictCodeToValueMap.put(DICT_CODE_FEE_ITEM, feeItemMap);
        int newCount = dictHandler.addDictItem(dictCodeToValueMap);
        if (newCount > 0) {
            log.info("成功新增 {} 个费用项字典项", newCount);
        }
    }

    /**
     * 处理并保存数据（在事务中执行）
     *
     * @param priceCardId   价卡ID
     * @param validDataList 校验通过的数据列表
     */
    private void processAndSaveData(Long priceCardId, List<WarehousePriceCardImportDTO> validDataList, ExportCompareDTO compareDTO) {
        log.info("开始处理并保存数据，价卡ID: {}, 数据量: {}", priceCardId, validDataList.size());

        // 1. 处理库龄阶梯费数据（分组和生成累加表达式）
        processStorageAgeItems(validDataList);

        // 2. 处理每条数据：解析规则、生成表达式、保存
        processAndSaveEachItem(priceCardId, validDataList, compareDTO);

        log.info("数据处理和保存完成");
    }

    /**
     * 处理库龄阶梯费数据
     *
     * @param validDataList 校验通过的数据列表
     */
    private void processStorageAgeItems(List<WarehousePriceCardImportDTO> validDataList) {
        Map<String, List<WarehousePriceCardImportDTO>> storageAgeGroups =
                storageAgeProcessor.groupAndSort(validDataList);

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
     * 处理并保存每条数据
     * 全量导入：先删除该价卡的所有费用项，然后再新增
     *
     * @param priceCardId   价卡ID
     * @param validDataList 校验通过的数据列表
     */
    private void processAndSaveEachItem(Long priceCardId, List<WarehousePriceCardImportDTO> validDataList, ExportCompareDTO compareDTO) {
        // 全量导入：先删除该价卡的所有费用项数据
        List<WarehousePriceCardItemExportCompareDTO> exportCompareDTOList = deleteExistingPriceCardItems(priceCardId);
        ExportCompareDTO beforeCompareDTO = new ExportCompareDTO();
        List<WarehousePriceCardItemExportCompareDTO> finalBeforeCompareDTOList = exportCompareDTOList.stream().distinct().toList();
        beforeCompareDTO.setItems(finalBeforeCompareDTOList);
        List<WarehousePriceCardItemExportCompareDTO> afterCompareDTOList = new ArrayList<>();
        for (WarehousePriceCardImportDTO dto : validDataList) {
            // 1. 解析条件规则
            List<ConditionRuleResult> conditionResults = parseConditionRules(dto);

            // 2. 生成收费表达式（如果不是库龄数据或库龄表达式未生成）
            generateCalculationExpression(dto, conditionResults);

            // 3. 保存主表和条件表
            saveWarehousePriceCardItem(priceCardId, dto, conditionResults);

            log.debug("保存成功，行号: {}, 费用项: {}", dto.getRowIndex(), dto.getFeeItem());
            WarehousePriceCardItemExportCompareDTO afterCompareDTO = new WarehousePriceCardItemExportCompareDTO();
            afterCompareDTO.setFeeCategory(dto.getFeeCategory());
            afterCompareDTO.setFeeItem(dto.getFeeItem());
            afterCompareDTOList.add(afterCompareDTO);
        }
        List<WarehousePriceCardItemExportCompareDTO> finalAfterCompareDTOList = afterCompareDTOList.stream().distinct().toList();
        compareDTO.setItems(finalAfterCompareDTOList);
        operationLogSaveService.saveOperationLogWithHtml(PriceCardTypeEnum.WAREHOUSE.getCode(), priceCardId, "批量导入仓库价卡", beforeCompareDTO, compareDTO);
    }

    /**
     * 删除价卡的所有费用项数据（全量导入前的清理操作）
     *
     * @param priceCardId 价卡ID
     */
    private List<WarehousePriceCardItemExportCompareDTO> deleteExistingPriceCardItems(Long priceCardId) {
        log.info("开始删除价卡ID: {} 的所有费用项数据", priceCardId);
        if (Objects.isNull(priceCardId)) {
            return new ArrayList<>();
        }
        // 1. 查询该价卡的所有费用项
        List<WarehousePriceCardItem> existingItems = warehousePriceCardItemService.lambdaQuery()
                .eq(WarehousePriceCardItem::getPriceCardId, priceCardId)
                .list();

        if (CollUtil.isEmpty(existingItems)) {
            log.info("价卡ID: {} 没有已存在的费用项数据", priceCardId);
            return new ArrayList<>();
        }
        List<String> feeItemDic = new ArrayList<String>();
        feeItemDic.add("price_card_fee_item");
        feeItemDic.add("price_card_fee_category");
        Map<String, Map<String, String>> dictCodeToValueMap = dictHandler.queryDictCodeToItemTextToValueByCodeList(feeItemDic);
        Map<String, String> priceCardFeeItemMap = dictCodeToValueMap.get("price_card_fee_item");
        Map<String, String> priceCardFeeCategoryMap = dictCodeToValueMap.get("price_card_fee_category");
        List<WarehousePriceCardItemExportCompareDTO> exportCompareDTOList = existingItems.stream().map(item -> {
            WarehousePriceCardItemExportCompareDTO exportCompareDTO = new WarehousePriceCardItemExportCompareDTO();
            exportCompareDTO.setFeeCategory(MapUtils.getKeyByValue(priceCardFeeCategoryMap, item.getFeeCategory()));
            exportCompareDTO.setFeeItem(MapUtils.getKeyByValue(priceCardFeeItemMap, item.getFeeItem()));
            return exportCompareDTO;
        }).collect(Collectors.toList());
        // 2. 获取所有费用项ID
        List<Long> itemIds = existingItems.stream()
                .map(WarehousePriceCardItem::getId)
                .collect(Collectors.toList());

        log.info("开始删除价卡ID: {} 的费用项数据，共 {} 条", priceCardId, itemIds.size());

        // 3. 删除关联的价卡费用项表达式
        boolean expressionDeleted = priceCardItemExpressionService.lambdaUpdate()
                .in(PriceCardItemExpression::getCardItemId, itemIds)
                .remove();

        log.info("删除价卡费用项表达式完成，结果: {}", expressionDeleted);

        // 4. 删除价卡费用项主表数据
        boolean itemDeleted = warehousePriceCardItemService.removeByIds(itemIds);

        log.info("删除价卡费用项主表完成，结果: {}, 删除数量: {}", itemDeleted, itemIds.size());
        return exportCompareDTOList;
    }

    /**
     * 生成计算表达式
     *
     * @param dto              导入数据对象
     * @param conditionResults 条件解析结果列表
     */
    private void generateCalculationExpression(WarehousePriceCardImportDTO dto,
                                               List<ConditionRuleResult> conditionResults) {
        if (StringUtils.isNotBlank(dto.getCalculationExpression())) {
            return;
        }

        String expression = expressionBuilder.build(dto, conditionResults);
        dto.setCalculationExpression(expression);
    }

    /**
     * 解析条件规则
     *
     * @param dto 导入数据对象
     * @return 解析结果列表，索引对应条件位置（0=条件1，1=条件2，2=条件3），值为解析结果或null
     */
    private List<ConditionRuleResult> parseConditionRules(WarehousePriceCardImportDTO dto) {
        // 创建固定大小的列表，初始值全为null
        List<ConditionRuleResult> results = new ArrayList<>(Collections.nCopies(MAX_BILLING_CONDITION_COUNT, null));

        // 解析条件1（如果存在）
        if (StringUtils.isNotBlank(dto.getBillingCondition1Code())) {
            ConditionRuleResult result1 = parseSingleConditionRule(dto.getBillingCondition1Code(), dto.getConditionRule1());
            if (result1 != null) {
                results.set(CONDITION_INDEX_1, result1);
            }
        }

        // 解析条件2（如果存在）
        if (StringUtils.isNotBlank(dto.getBillingCondition2Code())) {
            ConditionRuleResult result2 = parseSingleConditionRule(dto.getBillingCondition2Code(), dto.getConditionRule2());
            if (result2 != null) {
                results.set(CONDITION_INDEX_2, result2);
            }
        }

        // 解析条件3（如果存在）
        if (StringUtils.isNotBlank(dto.getBillingCondition3Code())) {
            ConditionRuleResult result3 = parseSingleConditionRule(dto.getBillingCondition3Code(), dto.getConditionRule3());
            if (result3 != null) {
                results.set(CONDITION_INDEX_3, result3);
            }
        }

        return results;
    }

    /**
     * 解析单个条件规则
     *
     * @param conditionCode 条件代码
     * @param conditionRule 条件规则文本
     * @return 解析结果，如果解析失败则返回null
     */
    @SneakyThrows
    private ConditionRuleResult parseSingleConditionRule(String conditionCode, String conditionRule) {
        if (StringUtils.isBlank(conditionCode)) {
            return null;
        }
        
        ConditionRuleResult result = ruleParser.parse(conditionCode, conditionRule);
        if (Objects.nonNull(result)) {
            log.debug("成功解析条件规则：conditionCode={}, conditionRule={}, result={}", 
                    conditionCode, conditionRule, result.getExpression());
            return result;
        } else {
            log.warn("解析条件规则为null：conditionCode={}, conditionRule={}",
                    conditionCode, conditionRule);
            return null;
        }
    }

    /**
     * 保存warehouse_price_card_item和price_card_item_expression
     *
     * @param priceCardId      价卡ID
     * @param dto              导入数据对象
     * @param conditionResults 条件解析结果列表
     */
    private void saveWarehousePriceCardItem(Long priceCardId, WarehousePriceCardImportDTO dto,
                                            List<ConditionRuleResult> conditionResults) {
        // 1. 构建并保存主表对象
        WarehousePriceCardItem item = buildWarehousePriceCardItem(priceCardId, dto);
        warehousePriceCardItemService.save(item);
        Long itemId = item.getId();

        log.debug("保存主表成功，ID: {}, 费用项: {}", itemId, dto.getFeeItem());

        // 2. 构建并批量保存条件表达式
        List<PriceCardItemExpression> expressions = buildPriceCardItemExpressions(itemId, dto, conditionResults);
        if (CollUtil.isNotEmpty(expressions)) {
            priceCardItemExpressionService.saveBatch(expressions);
            log.debug("保存条件表达式成功，数量: {}", expressions.size());
        }
    }

    /**
     * 构建仓库价卡项对象
     *
     * @param priceCardId 价卡ID
     * @param dto         导入数据对象
     * @return 仓库价卡项对象
     */
    private WarehousePriceCardItem buildWarehousePriceCardItem(Long priceCardId, WarehousePriceCardImportDTO dto) {
        WarehousePriceCardItem item = new WarehousePriceCardItem();
        item.setPriceCardId(priceCardId);
        item.setFeeCategory(dto.getFeeCategoryCode());
        item.setFeeItem(dto.getFeeItemCode());
        item.setInboundAttr(dto.getInboundAttrCode());
        item.setTransportMode(dto.getTransportModeCode());
        item.setInboundMode(dto.getInboundModeCode());
        item.setInventoryType(dto.getInventoryTypeCode());
        item.setDeliveryMode(dto.getDeliveryModeCode());
        item.setOrderAttr(dto.getOrderAttrCode());

        // 设置收费金额1（必填）
        item.setChargedAmount1(new BigDecimal(dto.getChargedAmount1()));
        item.setBillingUnit1(dto.getBillingUnit1Code());

        // 设置收费金额2（可选）
        if (StringUtils.isNotBlank(dto.getChargedAmount2())) {
            item.setChargedAmount2(new BigDecimal(dto.getChargedAmount2()));
        }
        if (StringUtils.isNotBlank(dto.getBillingUnit2Code())) {
            item.setBillingUnit2(dto.getBillingUnit2Code());
        }

        // 设置封顶费（可选）
        if (StringUtils.isNotBlank(dto.getMaxCharge())) {
            item.setMaxCharge(new BigDecimal(dto.getMaxCharge()));
        }

        // 设置其他字段
        item.setParticipateAllocation(Integer.valueOf(dto.getParticipateAllocationCode()));
        item.setCalculationFormula(dto.getCalculationExpression());

        return item;
    }

    /**
     * 构建价卡项表达式列表
     *
     * @param itemId           价卡项ID
     * @param dto              导入数据对象
     * @param conditionResults 条件解析结果列表
     * @return 价卡项表达式列表
     */
    private List<PriceCardItemExpression> buildPriceCardItemExpressions(Long itemId,
                                                                        WarehousePriceCardImportDTO dto,
                                                                        List<ConditionRuleResult> conditionResults) {
        List<PriceCardItemExpression> expressions = new ArrayList<>(MAX_BILLING_CONDITION_COUNT);
        int sortOrder = 1;

        // 处理条件1（如果存在）
        if (StringUtils.isNotBlank(dto.getBillingCondition1Code())) {
            PriceCardItemExpression expression = buildSingleExpression(
                    itemId, 
                    dto.getBillingCondition1Code(), 
                    dto.getBillingCondition1(),
                    dto.getConditionRule1(), 
                    conditionResults.get(CONDITION_INDEX_1), 
                    sortOrder++
            );
            expressions.add(expression);
        }

        // 处理条件2（如果存在）
        if (StringUtils.isNotBlank(dto.getBillingCondition2Code())) {
            PriceCardItemExpression expression = buildSingleExpression(
                    itemId, 
                    dto.getBillingCondition2Code(), 
                    dto.getBillingCondition2(),
                    dto.getConditionRule2(), 
                    conditionResults.get(CONDITION_INDEX_2), 
                    sortOrder++
            );
            expressions.add(expression);
        }

        // 处理条件3（如果存在）
        if (StringUtils.isNotBlank(dto.getBillingCondition3Code())) {
            PriceCardItemExpression expression = buildSingleExpression(
                    itemId, 
                    dto.getBillingCondition3Code(), 
                    dto.getBillingCondition3(),
                    dto.getConditionRule3(), 
                    conditionResults.get(CONDITION_INDEX_3), 
                    sortOrder
            );
            expressions.add(expression);
        }

        return expressions;
    }


    /**
     * 构建单个价卡项表达式对象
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
        expression.setCardType(PriceCardTypeEnum.WAREHOUSE.getCode());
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
     * 序列化条件参数为JSON字符串
     *
     * @param params 条件参数Map
     * @return JSON字符串
     */
    @SneakyThrows
    private String serializeConditionParams(Map<String, Object> params) {
        return OBJECT_MAPPER.writeValueAsString(params);
    }
}

