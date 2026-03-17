package org.bsq.tms.fee.integration.consumer.handler;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import com.alibaba.fastjson.JSON;
import com.fasterxml.jackson.databind.ObjectMapper;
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
import org.bsq.tms.fee.common.constants.PriceCardConstants;
import org.bsq.tms.fee.common.constants.TobImportErrorMessages;
import org.bsq.tms.fee.common.constants.task.FeeCommonTaskEnum;
import org.bsq.tms.fee.common.enums.PriceCardTypeEnum;
import org.bsq.tms.fee.common.util.ExcelUtils;
import org.bsq.tms.fee.modules.base.service.IBaseWarehouseFcCodeService;
import org.bsq.tms.fee.modules.pricecard.domain.dto.*;
import org.bsq.tms.fee.modules.pricecard.domain.entity.PriceCardItemExpression;
import org.bsq.tms.fee.modules.pricecard.domain.entity.TobPriceCardItem;
import org.bsq.tms.fee.modules.pricecard.service.IPriceCardItemExpressionService;
import org.bsq.tms.fee.modules.pricecard.service.ITobPriceCardItemService;
import org.bsq.tms.fee.modules.pricecard.validator.TobPriceCardRangeValidator;
import org.bsq.tms.fee.modules.pricecard.validator.TobPriceCardValidator;
import org.jeecg.bestqi.dict.DictHandler;
import org.jeecg.common.util.SpringContextUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.File;
import java.math.BigDecimal;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.stream.Collectors;

/**
 * ToB价卡导入服务实现类
 */
@Service
@Slf4j
public class TobPriceCardImportHandler implements ICustomerCommonService {

    @Resource
    private TobPriceCardValidator validator;

    @Resource
    private TobPriceCardRangeValidator rangeValidator;

    @Resource
    private ITobPriceCardItemService tobPriceCardItemService;

    @Resource
    private IPriceCardItemExpressionService priceCardItemExpressionService;

    @Resource
    private RuleParser ruleParser;

    @Resource
    private IBaseWarehouseFcCodeService baseWarehouseFcCodeService;

    @Resource
    private IOperationLogSaveService operationLogSaveService;
    @Resource
    private ExcelHandler excelHandler;

    /**
     * JSON对象映射器
     */
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    /**
     * 错误信息分隔符
     */
    private static final String ERROR_SEPARATOR = "； ";

    /**
     * 唯一key分隔符
     */
    private static final String KEY_SEPARATOR = "|";

    /**
     * 日期格式
     */
    private static final String DATE_FORMAT = "yyyy-MM-dd";
    @Resource
    private DictHandler dictHandler;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public TaskResultVO invoke(CommonTaskInfo task) {
        TaskResultVO.TaskResultVOBuilder builder = TaskResultVO.builder();
        try {
            log.info("开始处理ToB价卡导入任务, taskId: {}", task.getId());

            // 1. 解析参数
            TobPriceCardImportParam importParam = parseImportParam(task.getParamJson());
            Long priceCardId = importParam.getPriceCardId();

            // 2. 解析Excel
            List<TobPriceCardImportDTO> dataList = parseExcelData(task);

            // 3. 批量加载字典数据（在事务外执行，避免数据源切换失败）
            Map<String, Set<String>> dictValuesMap = dictHandler.queryDictCodeToItemTextsByCodeList(TobPriceCardValidator.DICT_CODES);
            Map<String, Set<String>> dictCodesMap = dictHandler.queryDictCodeToItemValuesByCodeList(Collections.singletonList(TobPriceCardValidator.DICT_CURRENT));
            Map<String, Map<String, String>> dictCodeToValueMap = dictHandler.queryDictCodeToItemTextToValueByCodeList(TobPriceCardValidator.DICT_CODES);

            // 4. 数据校验
            ValidationResult validationResult = validateAllData(dataList, dictValuesMap, dictCodesMap, dictCodeToValueMap);

            // 4. 处理校验结果
            handleValidationResult(builder, task, validationResult);

            // 5. 保存有效数据（在事务中执行）
            if (validationResult.isAllValid()) {
                // 构建导出对比DTO（用于操作日志）
                ExportCompareDTO compareDTO = new ExportCompareDTO();
                compareDTO.setOssPath(task.getOriginPath());
                compareDTO.setFileName(task.getOriginName());
                // 保存数据
                processAndSaveData(priceCardId, validationResult.getValidDataList(), compareDTO, dictCodeToValueMap);
                log.info("ToB价卡导入成功, taskId: {}, 共保存 {} 行", task.getId(), validationResult.getValidCount());
                
                // 设置成功状态
                builder.taskStatusEnum(TaskStatusEnum.COMPLETED);
            }

        } catch (Exception e) {
            log.error("处理导入任务失败, taskId: " + task.getId(), e);
            String message = StringUtils.isNotBlank(e.getMessage()) ? e.getMessage() : "导入失败";
            message = message.length() > 500 ? message.substring(0, 500) : message;
            builder.reason(message);
            builder.taskStatusEnum(TaskStatusEnum.FAILED);
        }

        TaskResultVO result = builder.build();
        log.info("返回任务结果 - taskId: {}, status: {}", task.getId(), result.getTaskStatusEnum());
        return result;
    }

    /**
     * 解析导入参数
     *
     * @param paramJson 参数JSON字符串
     * @return 导入参数对象
     */
    private TobPriceCardImportParam parseImportParam(String paramJson) {
        try {
            return JSON.parseObject(paramJson, TobPriceCardImportParam.class);
        } catch (Exception e) {
            log.error("解析导入参数失败: {}", paramJson, e);
            throw new IllegalArgumentException("导入参数格式错误", e);
        }
    }

    /**
     * 解析Excel数据
     *
     * @param task 任务信息
     * @return Excel数据列表
     */
    private List<TobPriceCardImportDTO> parseExcelData(CommonTaskInfo task) {
        List<TobPriceCardImportDTO> dataList = ExcelUtils.parseTobPriceCardExcel(task);
        log.info("ToB价卡Excel解析完成，共 {} 行数据", dataList.size());

        if (CollUtil.isEmpty(dataList)) {
            throw new IllegalArgumentException("Excel文件中没有有效数据");
        }

        return dataList;
    }

    /**
     * 校验所有数据
     *
     * @param dataList     数据列表
     * @param dictCodesMap
     * @return 校验结果
     */
    public ValidationResult validateAllData(List<TobPriceCardImportDTO> dataList, Map<String, Set<String>> dictValuesMap, Map<String, Set<String>> dictCodesMap, Map<String, Map<String, String>> dictCodeToValueMap) {
        // 1. 批量加载存在的FC Code集合（性能优化：避免在校验循环中重复查询）
        Set<String> existingFcCodes = batchLoadExistingFcCodes(dataList);

        // 3. 将数据传递给校验器
        validator.setExistingFcCodes(existingFcCodes);
        validator.setDictValuesMap(dictValuesMap);
        validator.setDictCodesMap(dictCodesMap);
        validator.setDictCodeToValueMap(dictCodeToValueMap);

        // 4. 重复数据校验
        checkDuplicateData(dataList);

        // 5. 逐行校验（包括字典校验、数据转换）
        ValidationResult validationResult = performRowValidation(dataList);

        // 6. 区间交叉和断层校验（需要使用 *Code 字段，在逐行校验后*Code字段已填充）
        rangeValidator.validateRangeOverlap(dataList);

        // 7. 区间校验后重新统计错误（因为区间校验会向DTO中添加新的错误）
        validationResult = updateValidationResultAfterRangeCheck(dataList, validationResult);

        return validationResult;
    }

    /**
     * 执行逐行校验
     *
     * @param dataList 数据列表
     * @return 校验结果
     */
    private ValidationResult performRowValidation(List<TobPriceCardImportDTO> dataList) {

        int successCount = 0;
        int failCount = 0;
        List<TobPriceCardImportDTO> validDataList = new ArrayList<>();
        List<TobPriceCardImportDTO> errorDataList = new ArrayList<>();

        for (TobPriceCardImportDTO dto : dataList) {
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

        log.info("校验完成，成功: {} 行，失败: {} 行", successCount, failCount);

        return new ValidationResult(successCount, failCount, validDataList, errorDataList);
    }

    /**
     * 区间校验后更新校验结果
     * 因为区间交叉和断层校验会向DTO中添加新的错误信息，需要重新统计
     *
     * @param dataList 数据列表
     * @param originalResult 原始校验结果
     * @return 更新后的校验结果
     */
    private ValidationResult updateValidationResultAfterRangeCheck(List<TobPriceCardImportDTO> dataList, 
                                                                    ValidationResult originalResult) {
        int validCount = 0;
        int errorCount = 0;
        List<TobPriceCardImportDTO> validDataList = new ArrayList<>();
        List<TobPriceCardImportDTO> errorDataList = new ArrayList<>();

        // 重新遍历所有数据，统计错误
        for (TobPriceCardImportDTO dto : dataList) {
            if (dto.hasErrors()) {
                errorCount++;
                errorDataList.add(dto);
                
                // 如果原本没有错误，现在有了（说明是区间校验新增的错误），记录日志
                if (!originalResult.getErrorDataList().contains(dto)) {
                    log.warn("第 {} 行在区间校验中发现新的错误: {}", dto.getRowIndex(), dto.getErrors());
                }
            } else {
                validCount++;
            }
            validDataList.add(dto);
        }

        return new ValidationResult(validCount, errorCount, validDataList, errorDataList);
    }

    /**
     * 处理校验结果
     *
     * @param task             任务信息
     * @param validationResult 校验结果
     */
    private void handleValidationResult(TaskResultVO.TaskResultVOBuilder builder, CommonTaskInfo task, ValidationResult validationResult) {
        if (validationResult.isAllValid()) {
            // 全部校验通过
            builder.taskStatusEnum(TaskStatusEnum.COMPLETED);
        } else {
            // 存在校验失败的数据，生成错误文件
            List<TobPriceCardExcelDTO> errorExcelList = convertErrorExcel(validationResult.getValidDataList());
            String ossUrl = excelHandler.generateAndUploadFile(errorExcelList, TobPriceCardExcelDTO.class, task.getOriginName(), FeeCommonTaskEnum.TOB_PRICE_CARD_IMPORT.getOssModule());
            builder.targetPath(ossUrl);
            builder.targetFileName(task.getOriginName());
            builder.taskStatusEnum(TaskStatusEnum.FAILED);
        }
    }

    /**
     * 校验结果内部类
     */
    private static class ValidationResult {
        private final int validCount;
        private final int errorCount;
        private final List<TobPriceCardImportDTO> validDataList;
        private final List<TobPriceCardImportDTO> errorDataList;

        public ValidationResult(int validCount, int errorCount,
                                List<TobPriceCardImportDTO> validDataList,
                                List<TobPriceCardImportDTO> errorDataList) {
            this.validCount = validCount;
            this.errorCount = errorCount;
            this.validDataList = validDataList;
            this.errorDataList = errorDataList;
        }

        public boolean isAllValid() {
            return errorCount == 0;
        }

        public int getValidCount() {
            return validCount;
        }

        public List<TobPriceCardImportDTO> getValidDataList() {
            return validDataList;
        }

        public List<TobPriceCardImportDTO> getErrorDataList() {
            return errorDataList;
        }
    }

    /**
     * 转换为错误Excel格式
     *
     * @param dataList 导入数据列表
     * @return Excel数据列表
     */
    private List<TobPriceCardExcelDTO> convertErrorExcel(List<TobPriceCardImportDTO> dataList) {
        List<TobPriceCardExcelDTO> excelDataList = new ArrayList<>(dataList.size());

        for (TobPriceCardImportDTO dto : dataList) {
            TobPriceCardExcelDTO excelDTO = buildExcelDTO(dto);
            excelDataList.add(excelDTO);
        }

        return excelDataList;
    }

    /**
     * 构建Excel DTO
     *
     * @param dto 导入数据DTO
     * @return Excel DTO
     */
    private TobPriceCardExcelDTO buildExcelDTO(TobPriceCardImportDTO dto) {
        TobPriceCardExcelDTO excelDTO = new TobPriceCardExcelDTO();

        // 设置基本字段
        excelDTO.setRowIndex(dto.getRowIndex());
        excelDTO.setOriginFcCode(dto.getOriginFcCode());
        excelDTO.setDestFcCode(dto.getDestFcCode());
        excelDTO.setDeliveryMode(dto.getDeliveryMode());
        excelDTO.setShippingMode(dto.getShippingMode());
        excelDTO.setPalletType(dto.getPalletType());
        excelDTO.setQuantityRange(dto.getQuantityRange());
        excelDTO.setPrice(dto.getPrice());
        excelDTO.setUnit(dto.getUnit());
        excelDTO.setCurrency(dto.getCurrency());
        excelDTO.setEffectiveDate(dto.getEffectiveDate());

        // 设置错误信息（用分隔符拼接多个错误）
        if (dto.hasErrors()) {
            String errorMessage = StringUtils.join(dto.getErrors(), ERROR_SEPARATOR);
            excelDTO.setErrorMessage(errorMessage);
        }

        return excelDTO;
    }

    /**
     * 检查重复数据
     * <p>
     * 重复判断标准：起始仓FC code + 目的仓FC code + 运输方式 + 发货模式 + 托盘类型 + 数量范围 + 生效日期
     * <p>
     * 如果发现重复数据，会给所有重复行添加错误信息
     *
     * @param dataList 数据列表
     */
    private void checkDuplicateData(List<TobPriceCardImportDTO> dataList) {
        // 使用Map分组，key是唯一标识，value是行号列表
        Map<String, List<Integer>> duplicateMap = groupDataByUniqueKey(dataList);

        // 标记重复数据
        markDuplicateRecords(dataList, duplicateMap);
    }

    /**
     * 按唯一key对数据进行分组
     *
     * @param dataList 数据列表
     * @return 分组Map（key: 唯一标识, value: 行号列表）
     */
    private Map<String, List<Integer>> groupDataByUniqueKey(List<TobPriceCardImportDTO> dataList) {
        Map<String, List<Integer>> dataMap = new HashMap<>(dataList.size());

        for (TobPriceCardImportDTO dto : dataList) {
            String uniqueKey = buildUniqueKey(dto);
            dataMap.computeIfAbsent(uniqueKey, k -> new ArrayList<>()).add(dto.getRowIndex());
        }

        return dataMap;
    }

    /**
     * 标记重复记录
     *
     * @param dataList     数据列表
     * @param duplicateMap 重复数据分组Map
     */
    private void markDuplicateRecords(List<TobPriceCardImportDTO> dataList,
                                      Map<String, List<Integer>> duplicateMap) {
        for (Map.Entry<String, List<Integer>> entry : duplicateMap.entrySet()) {
            List<Integer> rowIndexes = entry.getValue();

            // 只处理重复的数据（行数 > 1）
            if (rowIndexes.size() <= 1) {
                continue;
            }

            String rowNumbers = rowIndexes.stream()
                    .map(String::valueOf)
                    .collect(Collectors.joining(","));

            String errorMsg = String.format("第%s行" + TobImportErrorMessages.DATA_DUPLICATE, rowNumbers);

            // 给每一行都添加错误信息
            addErrorToRows(dataList, rowIndexes, errorMsg);

            log.warn("发现重复数据：第 {} 行", rowNumbers);
        }
    }

    /**
     * 给指定行添加错误信息
     *
     * @param dataList   数据列表
     * @param rowIndexes 行号列表
     * @param errorMsg   错误信息
     */
    private void addErrorToRows(List<TobPriceCardImportDTO> dataList,
                                List<Integer> rowIndexes,
                                String errorMsg) {
        for (Integer rowIndex : rowIndexes) {
            dataList.stream()
                    .filter(dto -> dto.getRowIndex().equals(rowIndex))
                    .findFirst()
                    .ifPresent(dto -> dto.addError(errorMsg));
        }
    }

    /**
     * 构建唯一key
     * <p>
     * 唯一key由以下字段组成（用"|"分隔）：
     * 起始仓FC code、目的仓FC code、运输方式、发货模式、托盘类型、数量范围、生效日期
     *
     * @param dto 导入数据DTO
     * @return 唯一key字符串
     */
    private String buildUniqueKey(TobPriceCardImportDTO dto) {
        return String.join(KEY_SEPARATOR,
                StringUtils.defaultString(dto.getOriginFcCode()),
                StringUtils.defaultString(dto.getDestFcCode()),
                StringUtils.defaultString(dto.getDeliveryMode()),
                StringUtils.defaultString(dto.getShippingMode()),
                StringUtils.defaultString(dto.getPalletType()),
                StringUtils.defaultString(dto.getQuantityRange()).replaceAll("\\s+", ""),
                StringUtils.defaultString(dto.getEffectiveDate())
        );
    }

    /**
     * 处理并保存数据
     *
     * @param priceCardId   价卡ID
     * @param validDataList 有效数据列表
     */
    private void processAndSaveData(Long priceCardId, List<TobPriceCardImportDTO> validDataList, ExportCompareDTO compareDTO, Map<String, Map<String, String>> dictCodeToValueMap) {
        if (CollUtil.isEmpty(validDataList)) {
            log.warn("没有有效数据需要保存");
            return;
        }

        // 1. 全量导入：先删除该价卡的所有费用项数据（并记录删除前的数据）
        List<TobPriceCardItemExportCompareDTO> exportCompareDTOList = deleteExistingPriceCardItems(priceCardId);
        ExportCompareDTO beforeCompareDTO = new ExportCompareDTO();
        beforeCompareDTO.setItems(exportCompareDTOList);


        // 2. 逐行保存数据（并记录保存后的数据）
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");
        List<TobPriceCardItemExportCompareDTO> afterCompareDTOList = new ArrayList<>();
        for (TobPriceCardImportDTO dto : validDataList) {
            // 保存ToB价卡费用项
            TobPriceCardItem item = buildTobPriceCardItem(priceCardId, dto);
            tobPriceCardItemService.save(item);

            // 保存价卡条件表达式
            savePriceCardItemExpression(item.getId(), dto);

            log.debug("第 {} 行数据保存成功，itemId: {}", dto.getRowIndex(), item.getId());

            // 构建导出对比DTO
            TobPriceCardItemExportCompareDTO afterCompareDTO = new TobPriceCardItemExportCompareDTO();
            BeanUtil.copyProperties(item, afterCompareDTO);
            afterCompareDTO.setEffectiveDate(sdf.format(item.getEffectiveDate()));
            afterCompareDTOList.add(afterCompareDTO);
        }

        log.info("ToB价卡费用项保存完成，共 {} 行", validDataList.size());

        // 3. 保存操作日志
        compareDTO.setItems(afterCompareDTOList);
        operationLogSaveService.saveOperationLogWithHtmlByDict(
                PriceCardTypeEnum.TOB.getCode().toLowerCase(Locale.ROOT),
                priceCardId,
                "批量导入ToB价卡",
                beforeCompareDTO,
                compareDTO,
                dictCodeToValueMap
        );
    }

    /**
     * 批量加载存在的FC Code集合
     * <p>
     * 性能优化：一次性查询所有需要的FC Code，避免在校验循环中重复查询数据库
     * <p>
     * 注意：ToB价卡只需要验证FC Code是否存在，不需要查询Warehouse Code
     *
     * @param dataList 数据列表
     * @return 存在的FC Code集合
     */
    private Set<String> batchLoadExistingFcCodes(List<TobPriceCardImportDTO> dataList) {
        // 收集所有唯一的FC Code（包括起始仓和目的仓）
        Set<String> allFcCodes = dataList.stream()
                .flatMap(dto -> {
                    Set<String> fcCodes = new HashSet<>();
                    if (StringUtils.isNotBlank(dto.getOriginFcCode())) {
                        fcCodes.add(dto.getOriginFcCode());
                    }
                    if (StringUtils.isNotBlank(dto.getDestFcCode())) {
                        fcCodes.add(dto.getDestFcCode());
                    }
                    return fcCodes.stream();
                })
                .collect(Collectors.toSet());

        log.info("批量查询FC Code是否存在，共 {} 个FC Code", allFcCodes.size());

        // 批量查询存在的FC Code（使用专门的方法，只查询FC Code字段，性能更好）
        Set<String> existingFcCodes = baseWarehouseFcCodeService.batchCheckFcCodesExist(allFcCodes);
        
        log.info("查询完成，存在 {} 个FC Code", existingFcCodes.size());
        
        return existingFcCodes;
    }

    /**
     * 删除已有的价卡费用项数据（全量导入前的清理操作）
     * 
     * @param priceCardId 价卡ID
     * @return 删除前的费用项列表（用于操作日志）
     */
    private List<TobPriceCardItemExportCompareDTO> deleteExistingPriceCardItems(Long priceCardId) {
        log.info("开始删除价卡ID: {} 的所有费用项数据", priceCardId);
        
        if (Objects.isNull(priceCardId)) {
            return new ArrayList<>();
        }

        // 1. 查询该价卡的所有费用项
        List<TobPriceCardItem> existingItems = tobPriceCardItemService.lambdaQuery()
                .eq(TobPriceCardItem::getPriceCardId, priceCardId)
                .list();

        if (CollUtil.isEmpty(existingItems)) {
            log.info("价卡ID: {} 没有已存在的费用项数据", priceCardId);
            return new ArrayList<>();
        }

        // 2. 构建导出对比DTO列表（记录删除前的数据）
        List<TobPriceCardItemExportCompareDTO> exportCompareDTOList = existingItems.stream().map(item -> {
            TobPriceCardItemExportCompareDTO exportCompareDTO = new TobPriceCardItemExportCompareDTO();
            exportCompareDTO.setOriginFcCode(item.getOriginFcCode());
            exportCompareDTO.setDestFcCode(item.getDestFcCode());
            exportCompareDTO.setDeliveryMode(item.getDeliveryMode());
            exportCompareDTO.setQuantityRange(item.getQuantityRange());
            return exportCompareDTO;
        }).collect(Collectors.toList());

        // 3. 获取所有费用项ID
        List<Long> itemIds = existingItems.stream()
                .map(TobPriceCardItem::getId)
                .collect(Collectors.toList());

        log.info("开始删除价卡ID: {} 的费用项数据，共 {} 条", priceCardId, itemIds.size());

        // 4. 删除关联的价卡费用项表达式
        boolean expressionDeleted = priceCardItemExpressionService.lambdaUpdate()
                .in(PriceCardItemExpression::getCardItemId, itemIds)
                .eq(PriceCardItemExpression::getCardType, PriceCardTypeEnum.TOB.getCode())
                .set(PriceCardItemExpression::getIsDeleted, 1)
                .update();

        log.info("删除价卡费用项表达式完成，结果: {}", expressionDeleted);

        // 5. 删除价卡费用项主表数据
        boolean itemDeleted = tobPriceCardItemService.lambdaUpdate()
                .in(TobPriceCardItem::getId, itemIds)
                .set(TobPriceCardItem::getIsDeleted, 1)
                .update();

        log.info("删除价卡费用项主表完成，结果: {}, 删除数量: {}", itemDeleted, itemIds.size());

        return exportCompareDTOList;
    }

    /**
     * 构建ToB价卡费用项实体
     *
     * @param priceCardId 价卡ID
     * @param dto         导入数据DTO
     * @return ToB价卡费用项实体
     */
    private TobPriceCardItem buildTobPriceCardItem(Long priceCardId, TobPriceCardImportDTO dto) {
        TobPriceCardItem item = new TobPriceCardItem();

        // 设置基本信息
        setItemBasicInfo(item, priceCardId, dto);

        // 解析生效日期
        Date effectiveDate = parseEffectiveDate(dto.getEffectiveDate());
        item.setEffectiveDate(effectiveDate);

        return item;
    }

    /**
     * 设置ToB价卡费用项基本信息
     *
     * @param item        ToB价卡费用项实体
     * @param priceCardId 价卡ID
     * @param dto         导入数据DTO
     */
    private void setItemBasicInfo(TobPriceCardItem item, Long priceCardId, TobPriceCardImportDTO dto) {
        // 设置FC Code
        item.setOriginFcCode(dto.getOriginFcCode());
        item.setDestFcCode(dto.getDestFcCode());

        // 设置其他基本信息
        item.setPriceCardId(priceCardId);
        item.setDeliveryMode(dto.getDeliveryModeCode());
        item.setShippingMode(dto.getShippingModeCode());
        item.setPalletType(dto.getPalletTypeCode());
        item.setQuantityRange(dto.getQuantityRange());
        item.setPrice(new BigDecimal(dto.getPrice()));
        item.setUnit(dto.getUnit());
        item.setCurrency(dto.getCurrency());
    }

    /**
     * 解析生效日期
     *
     * @param dateStr 日期字符串（支持yyyy-MM-dd和yyyy/MM/dd格式）
     * @return 解析后的日期对象，解析失败返回当前日期
     */
    private Date parseEffectiveDate(String dateStr) {
        try {
            SimpleDateFormat sdf = new SimpleDateFormat(DATE_FORMAT);
            // 统一转换为yyyy-MM-dd格式
            String normalizedDateStr = dateStr.replace("/", "-");
            return sdf.parse(normalizedDateStr);
        } catch (Exception e) {
            log.error("解析生效日期失败，使用当前日期：{}", dateStr, e);
            return new Date();
        }
    }

    /**
     * 保存价卡条件表达式
     *
     * @param cardItemId 价卡费用项ID
     * @param dto        导入数据DTO
     */
    @SneakyThrows
    private void savePriceCardItemExpression(Long cardItemId, TobPriceCardImportDTO dto) {
        // 解析数量范围规则
        ConditionRuleResult result = ruleParser.parse(PriceCardConstants.QUANTITY_CONDITION_CODE, dto.getQuantityRange());

        // 构建price_card_item_expression实体
        PriceCardItemExpression expression = buildPriceCardExpression(cardItemId, dto, result);

        priceCardItemExpressionService.save(expression);

        log.debug("第 {} 行价卡条件表达式保存成功", dto.getRowIndex());
    }

    /**
     * 构建价卡条件表达式实体
     *
     * @param cardItemId 价卡费用项ID
     * @param dto        导入数据DTO
     * @param result     规则解析结果
     * @return 价卡条件表达式实体
     */
    @SneakyThrows
    private PriceCardItemExpression buildPriceCardExpression(Long cardItemId,
                                                             TobPriceCardImportDTO dto,
                                                             ConditionRuleResult result) {
        PriceCardItemExpression expression = new PriceCardItemExpression();

        expression.setCardType(PriceCardTypeEnum.TOB.getCode());
        expression.setCardItemId(cardItemId);
        expression.setConditionCode(PriceCardConstants.QUANTITY_CONDITION_CODE);
        expression.setConditionNameCn(PriceCardConstants.QUANTITY_CONDITION_NAME);
        expression.setConditionExpressionName(dto.getQuantityRange());

        if (Objects.nonNull(result)) {
            expression.setConditionParam(OBJECT_MAPPER.writeValueAsString(result.getParams()));
            expression.setConditionExpressionText(result.getExpression());
        } else {
            expression.setConditionParam(StringUtils.EMPTY);
            expression.setConditionExpressionText(Boolean.TRUE.toString().toLowerCase(Locale.ROOT));
        }

        return expression;
    }
}

