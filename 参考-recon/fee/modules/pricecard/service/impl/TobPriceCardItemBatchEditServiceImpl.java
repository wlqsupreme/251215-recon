package org.bsq.tms.fee.modules.pricecard.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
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
import org.bsq.tms.fee.common.constants.TobImportErrorMessages;
import org.bsq.tms.fee.modules.base.domain.entity.BaseBestqiSupplier;
import org.bsq.tms.fee.modules.pricecard.domain.dto.*;
import org.bsq.tms.fee.modules.pricecard.domain.entity.PriceCard;
import org.bsq.tms.fee.modules.pricecard.domain.entity.PriceCardBinding;
import org.bsq.tms.fee.modules.pricecard.domain.entity.PriceCardItemExpression;
import org.bsq.tms.fee.modules.pricecard.domain.entity.TobPriceCardItem;
import org.bsq.tms.fee.common.enums.PriceCardTypeEnum;
import org.bsq.tms.fee.modules.base.mapper.BaseBestqiSupplierMapper;
import org.bsq.tms.fee.modules.base.service.IBaseWarehouseFcCodeService;
import org.bsq.tms.fee.modules.pricecard.service.*;
import org.bsq.tms.fee.modules.pricecard.validator.TobPriceCardRangeValidator;
import org.bsq.tms.fee.modules.pricecard.validator.TobPriceCardValidator;
import org.jeecg.bestqi.dict.DictHandler;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.stream.Collectors;

/**
 * ToB价卡费用项批量编辑 Service 实现类
 */
@Service
@Slf4j
public class TobPriceCardItemBatchEditServiceImpl implements ITobPriceCardItemBatchEditService {

    @Resource
    private IPriceCardService priceCardService;

    @Resource
    private IPriceCardBindingService priceCardBindingService;

    @Resource
    private ITobPriceCardItemService tobPriceCardItemService;

    @Resource
    private IPriceCardItemExpressionService priceCardItemExpressionService;

    @Resource
    private TobPriceCardRangeValidator rangeValidator;

    @Resource
    private IOperationLogSaveService operationLogSaveService;

    @Resource
    private RuleParser ruleParser;

    @Resource
    private TobPriceCardValidator tobPriceCardValidator;

    @Resource
    private IBaseWarehouseFcCodeService baseWarehouseFcCodeService;

    @Resource
    private BaseBestqiSupplierMapper baseBestqiSupplierMapper;

    private static final String DATE_FORMAT = "yyyy-MM-dd";

    /**
     * ObjectMapper实例（用于序列化条件参数）
     */
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();
    @Autowired
    private DictHandler dictHandler;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void batchEditTobPriceCardItems(TobPriceCardItemBatchEditParam param) {
        Long priceCardId = param.getPriceCardId();
        log.info("开始批量编辑ToB价卡费用项，价卡ID: {}, 费用项数量: {}",
                priceCardId, param.getItems() != null ? param.getItems().size() : 0);

        // 0. 验证价卡是否存在
        PriceCard priceCard = priceCardService.lambdaQuery().eq(PriceCard::getId, priceCardId).one();
        if (Objects.isNull(priceCard)) {
            log.warn("ToB价卡不存在 - ID: {}", priceCardId);
            throw new IllegalArgumentException("价卡不存在");
        }

        // 保存编辑前的数据用于操作日志
        TobPriceCardItemCompareDTO beforeDto = buildBeforeDto(priceCardId, priceCard);
        TobPriceCardItemCompareDTO afterDto = new TobPriceCardItemCompareDTO();
        Map<String, Map<String, String>> dictCodeToValueMap = dictHandler.queryDictCodeToItemTextToValueByCodeList(TobPriceCardValidator.DICT_CODES);

        // 1. 更新价卡主表
        updatePriceCardMain(param, afterDto);

        // 2. 数据校验（必填项、字段有效性、重复数据等）
        validateBatchEditData(param, dictCodeToValueMap);

        // 3. 区间交叉和断层校验
        validateRangeOverlap(param);

        // 4. 批量处理费用项
        batchProcessItems(param, afterDto);

        // 5. 保存操作日志
        saveOperationLog(afterDto, beforeDto, dictCodeToValueMap);

        log.info("批量编辑ToB价卡费用项完成，价卡ID: {}", priceCardId);
    }

    /**
     * 数据校验（必填项、字段有效性、重复数据等）
     */
    private void validateBatchEditData(TobPriceCardItemBatchEditParam param, Map<String, Map<String, String>> dictCodeToValueMap) {
        List<TobPriceCardItemBatchEditParam.TobPriceCardItemParam> items = param.getItems();

        if (CollUtil.isEmpty(items)) {
            return;
        }

        log.info("开始批量编辑数据校验，费用项数量: {}", items.size());

        // 1. 批量加载字典数据（用于后续校验）
        log.info("开始批量加载字典数据...");
        tobPriceCardValidator.setDictCodeToValueMap(dictCodeToValueMap);
        log.info("字典数据加载完成");

        // 2. 批量加载存在的FC Code集合（优化性能）
        Set<String> existingFcCodes = batchLoadExistingFcCodes(items);
        tobPriceCardValidator.setExistingFcCodes(existingFcCodes);

        // 3. 逐行校验
        List<String> allErrors = new ArrayList<>();
        for (int i = 0; i < items.size(); i++) {
            TobPriceCardItemBatchEditParam.TobPriceCardItemParam item = items.get(i);
            List<String> itemErrors = validateSingleItem(item);
            
            if (!itemErrors.isEmpty()) {
                allErrors.add(String.format("第%d条数据: %s", i + 1, String.join("; ", itemErrors)));
            }
        }

        // 4. 重复数据校验
        checkDuplicateDataForBatchEdit(items, allErrors);

        // 5. 如果有错误，抛出异常
        if (!allErrors.isEmpty()) {
            String errorMsg = "批量编辑数据校验失败:\n" + String.join("\n", allErrors);
            log.error(errorMsg);
            throw new BusinessException(errorMsg);
        }

        log.info("批量编辑数据校验通过");
    }

    /**
     * 批量加载存在的FC Code集合
     * 注意：ToB价卡只需要验证FC Code是否存在，不需要查询Warehouse Code
     */
    private Set<String> batchLoadExistingFcCodes(List<TobPriceCardItemBatchEditParam.TobPriceCardItemParam> items) {
        // 收集所有唯一的FC Code
        Set<String> allFcCodes = items.stream()
                .flatMap(item -> {
                    Set<String> fcCodes = new HashSet<>();
                    if (StringUtils.isNotBlank(item.getOriginFcCode())) {
                        fcCodes.add(item.getOriginFcCode());
                    }
                    if (StringUtils.isNotBlank(item.getDestFcCode())) {
                        fcCodes.add(item.getDestFcCode());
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
     * 单条数据校验
     */
    private List<String> validateSingleItem(TobPriceCardItemBatchEditParam.TobPriceCardItemParam item) {
        List<String> errors = new ArrayList<>();

        // 1. 必填项校验
        validateRequiredFields(item, errors);

        // 2. FC code存在性校验
        validateFcCodeExists(item, errors);

        // 3. 起始仓与目的仓不能相同
        validateFcCodeNotSame(item, errors);

        // 3. 字典值校验
        validateDictValues(item, errors);

        // 4. 价格校验
        validatePriceValue(item, errors);

        // 5. 生效日期格式校验
        validateEffectiveDateFormat(item, errors);

        return errors;
    }

    /**
     * 起始仓与目的仓不能相同
     */
    public void validateFcCodeNotSame(TobPriceCardItemBatchEditParam.TobPriceCardItemParam dto, List<String> errors) {
        if (StringUtils.isNotBlank(dto.getOriginFcCode())
                && StringUtils.isNotBlank(dto.getDestFcCode())
                && dto.getOriginFcCode().trim().equalsIgnoreCase(dto.getDestFcCode().trim())) {
            errors.add(TobImportErrorMessages.FC_CODE_CANNOT_BE_SAME);
        }
    }

    /**
     * 必填项校验
     */
    private void validateRequiredFields(TobPriceCardItemBatchEditParam.TobPriceCardItemParam item, List<String> errors) {
        List<String> requiredFields = new ArrayList<>();

        if (StringUtils.isBlank(item.getOriginFcCode())) {
            requiredFields.add("起始仓FC code");
        }
        if (StringUtils.isBlank(item.getDestFcCode())) {
            requiredFields.add("目的仓FC code");
        }
        if (StringUtils.isBlank(item.getDeliveryMode())) {
            requiredFields.add("运输方式");
        }
        if (StringUtils.isBlank(item.getShippingMode())) {
            requiredFields.add("发货模式");
        }
        if (item.getPrice() == null) {
            requiredFields.add("价格");
        }
        if (StringUtils.isBlank(item.getUnit())) {
            requiredFields.add("单位");
        }
        if (StringUtils.isBlank(item.getEffectiveDate())) {
            requiredFields.add("生效日期");
        }

        if (!requiredFields.isEmpty()) {
            errors.add(String.join("、", requiredFields) + "为必填项");
        }
    }

    /**
     * FC code存在性校验
     */
    private void validateFcCodeExists(TobPriceCardItemBatchEditParam.TobPriceCardItemParam item, List<String> errors) {

        // 校验起始仓FC code
        if (StringUtils.isNotBlank(item.getOriginFcCode())) {
            Set<String> existingFcCodes = tobPriceCardValidator.getExistingFcCodes();
            if (existingFcCodes == null || !existingFcCodes.contains(item.getOriginFcCode())) {
                errors.add("起始仓FC code不存在");
            }
        }

        // 校验目的仓FC code
        if (StringUtils.isNotBlank(item.getDestFcCode())) {
            Set<String> existingFcCodes = tobPriceCardValidator.getExistingFcCodes();
            if (existingFcCodes == null || !existingFcCodes.contains(item.getDestFcCode())) {
                errors.add("目的仓FC code不存在");
            }
        }
    }

    /**
     * 字典值校验（运输方式、发货模式、托盘类型）- 批量编辑专用
     * 与导入不同：批量编辑时校验的是code值，导入时校验的是中文值
     */
    private void validateDictValues(TobPriceCardItemBatchEditParam.TobPriceCardItemParam item, List<String> errors) {
        // 获取字典code映射
        Map<String, Map<String, String>> dictCodeToValueMap = tobPriceCardValidator.getDictCodeToValueMapFromCache();

        // 运输方式校验（必填）
        if (StringUtils.isBlank(item.getDeliveryMode())) {
            errors.add("运输方式不能为空");
        } else {
            validateDictCode(item.getDeliveryMode(), TobPriceCardValidator.DICT_DELIVERY_MODE, 
                    dictCodeToValueMap, "运输方式", errors);
        }

        // 发货模式校验（必填）
        if (StringUtils.isBlank(item.getShippingMode())) {
            errors.add("发货模式不能为空");
        } else {
            validateDictCode(item.getShippingMode(), TobPriceCardValidator.DICT_SHIPPING_MODE, 
                    dictCodeToValueMap, "发货模式", errors);
        }

        // 托盘类型校验（可选）
        if (StringUtils.isNotBlank(item.getPalletType())) {
            validateDictCode(item.getPalletType(), TobPriceCardValidator.DICT_PALLET_TYPE, 
                    dictCodeToValueMap, "托盘类型", errors);
        }
    }

    /**
     * 校验单个字典code值是否存在
     * 注意：dictCodeToValueMap的结构是 Map<dictCode, Map<中文, code>>
     * 所以需要检查code是否在values中
     */
    private void validateDictCode(String codeValue, String dictCode, 
                                    Map<String, Map<String, String>> dictCodeToValueMap, 
                                    String fieldName, List<String> errors) {
        if (StringUtils.isBlank(codeValue)) {
            return;
        }

        // 获取该字典的中文->code映射
        Map<String, String> chineseToCodeMap = dictCodeToValueMap.get(dictCode);
        if (chineseToCodeMap == null) {
            errors.add(String.format("【%s】字典数据未加载", fieldName));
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
            
            errors.add(String.format("【%s】只能填写：%s", fieldName, validOptions));
        }
    }

    /**
     * 数量范围格式校验
     */
    private void validateQuantityRangeFormat(TobPriceCardItemBatchEditParam.TobPriceCardItemParam item, List<String> errors) {
        String quantityRange = item.getQuantityRange();
        
        // 数量范围为可选项
        if (StringUtils.isBlank(quantityRange)) {
            return;
        }

        // 使用正则表达式校验格式
        String rangePattern = ".*[＞>≥>=＜<≤<=].*\\d+.*";
        if (!quantityRange.matches(rangePattern)) {
            errors.add("数量范围格式不正确，示例：0<数量≤100");
        }
    }

    /**
     * 价格校验
     */
    private void validatePriceValue(TobPriceCardItemBatchEditParam.TobPriceCardItemParam item, List<String> errors) {
        if (item.getPrice() == null) {
            return; // 必填项校验已处理
        }

        // 价格必须大于0
        if (item.getPrice().compareTo(BigDecimal.ZERO) <= 0) {
            errors.add("价格必须大于0");
        }

        // 价格最多保留2位小数
        if (item.getPrice().scale() > 2) {
            errors.add("价格最多保留2位小数");
        }
    }

    /**
     * 生效日期格式校验
     */
    private void validateEffectiveDateFormat(TobPriceCardItemBatchEditParam.TobPriceCardItemParam item, List<String> errors) {
        String effectiveDate = item.getEffectiveDate();
        
        if (StringUtils.isBlank(effectiveDate)) {
            return; // 必填项校验已处理
        }

        // 支持yyyy-MM-dd和yyyy/MM/dd两种格式
        String datePattern1 = "^\\d{4}-\\d{2}-\\d{2}$";
        String datePattern2 = "^\\d{4}/\\d{2}/\\d{2}$";
        
        if (!effectiveDate.matches(datePattern1) && !effectiveDate.matches(datePattern2)) {
            errors.add("生效日期格式不正确，支持格式：yyyy-MM-dd 或 yyyy/MM/dd");
            return;
        }

        // 尝试解析日期
        try {
            SimpleDateFormat sdf = new SimpleDateFormat(DATE_FORMAT);
            sdf.setLenient(false);
            String normalizedDateStr = effectiveDate.replace("/", "-");
            sdf.parse(normalizedDateStr);
        } catch (Exception e) {
            errors.add("生效日期无效");
        }
    }

    /**
     * 重复数据校验
     */
    private void checkDuplicateDataForBatchEdit(
            List<TobPriceCardItemBatchEditParam.TobPriceCardItemParam> items,
            List<String> allErrors) {
        
        // 使用Map分组，key是唯一标识，value是行号列表
        Map<String, List<Integer>> duplicateMap = new HashMap<>();

        for (int i = 0; i < items.size(); i++) {
            TobPriceCardItemBatchEditParam.TobPriceCardItemParam item = items.get(i);
            String uniqueKey = buildUniqueKeyForBatchEdit(item);
            
            duplicateMap.computeIfAbsent(uniqueKey, k -> new ArrayList<>()).add(i + 1);
        }

        // 标记重复数据
        for (Map.Entry<String, List<Integer>> entry : duplicateMap.entrySet()) {
            List<Integer> rowNumbers = entry.getValue();
            if (rowNumbers.size() > 1) {
                String duplicateRows = rowNumbers.stream()
                        .map(String::valueOf)
                        .collect(Collectors.joining(","));
                allErrors.add(String.format("第%s条数据重复（起始仓+目的仓+运输方式+发货模式+托盘类型+数量范围+生效日期相同）", 
                        duplicateRows));
            }
        }
    }

    /**
     * 构建唯一键（用于重复数据检查）
     */
    private String buildUniqueKeyForBatchEdit(TobPriceCardItemBatchEditParam.TobPriceCardItemParam item) {
        return String.join("|",
                StringUtils.defaultString(item.getOriginFcCode()),
                StringUtils.defaultString(item.getDestFcCode()),
                StringUtils.defaultString(item.getDeliveryMode()),
                StringUtils.defaultString(item.getShippingMode()),
                StringUtils.defaultString(item.getPalletType()),
                StringUtils.defaultString(item.getQuantityRange()).replaceAll("\\s+", ""),
                StringUtils.defaultString(item.getEffectiveDate())
        );
    }

    /**
     * 构建编辑前的数据DTO
     */
    private TobPriceCardItemCompareDTO buildBeforeDto(Long priceCardId, PriceCard priceCard) {
        // 查询价卡绑定的服务商ID列表
        List<Long> bindingIds = priceCardBindingService.lambdaQuery()
                .select(PriceCardBinding::getReferenceId)
                .eq(PriceCardBinding::getCardType, PriceCardTypeEnum.TOB.getCode())
                .eq(PriceCardBinding::getPriceCardId, priceCardId)
                .eq(PriceCardBinding::getIsDeleted, 0)
                .list()
                .stream()
                .map(PriceCardBinding::getReferenceId)
                .collect(Collectors.toList());

        TobPriceCardItemCompareDTO beforeDto = new TobPriceCardItemCompareDTO();
        BeanUtil.copyProperties(priceCard, beforeDto);
        List<TobPriceCardItemCompareDTO.SupplierItemDTO> supplierDTOs = new ArrayList<>();
        if (CollUtil.isNotEmpty(bindingIds)) {
            QueryWrapper<BaseBestqiSupplier> queryWrapper = new QueryWrapper<>();
            queryWrapper.in("id", bindingIds);
            List<BaseBestqiSupplier> supplierList = baseBestqiSupplierMapper.selectList(queryWrapper);
            if (CollUtil.isNotEmpty(supplierList)) {
                supplierDTOs = supplierList.stream().map(supplier -> {
                    TobPriceCardItemCompareDTO.SupplierItemDTO supplierItemDTO = new TobPriceCardItemCompareDTO.SupplierItemDTO();
                    supplierItemDTO.setId(supplier.getId());
                    supplierItemDTO.setCode(supplier.getCode());
                    supplierItemDTO.setName(supplier.getShortName());
                    return supplierItemDTO;
                }).collect(Collectors.toList());
            }
        }
        beforeDto.setReferenceIds(supplierDTOs);

        // 查询价卡费用项
        List<TobPriceCardItem> items = tobPriceCardItemService.lambdaQuery()
                .eq(TobPriceCardItem::getPriceCardId, priceCardId)
                .orderByAsc(TobPriceCardItem::getId)
                .list();

        List<TobPriceCardFeeItemCompareDTO> itemParams = Lists.newArrayList();
        SimpleDateFormat sdf = new SimpleDateFormat(DATE_FORMAT);
        items.forEach(item -> {
            TobPriceCardFeeItemCompareDTO itemParam = new TobPriceCardFeeItemCompareDTO();
            BeanUtil.copyProperties(item, itemParam);
            if (item.getPrice() != null) {
                BigDecimal chargedAmount1 = item.getPrice().stripTrailingZeros();
                String chargedAmount1Str = chargedAmount1.toPlainString();
                itemParam.setPrice(new  BigDecimal(chargedAmount1Str));
                if (StringUtils.isNotBlank(item.getQuantityRange())) {
                    itemParam.setQuantityRange(item.getQuantityRange().replace(" ", ""));
                }
                itemParam.setEffectiveDate(sdf.format(item.getEffectiveDate()));
            }
            itemParams.add(itemParam);
        });
        beforeDto.setItems(itemParams);

        return beforeDto;
    }

    /**
     * 更新价卡主表
     */
    private void updatePriceCardMain(TobPriceCardItemBatchEditParam param, TobPriceCardItemCompareDTO afterDto) {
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

        PriceCard priceCard = new PriceCard();
        priceCard.setId(param.getPriceCardId());
        priceCard.setPriceCardName(param.getPriceCardName());
        priceCard.setCountryCode(param.getCountryCode());
        priceCard.setCardType(PriceCardTypeEnum.TOB.getCode());

        boolean updateResult = priceCardService.updateById(priceCard);
        if (!updateResult) {
            throw new BusinessException("更新价卡主表失败");
        }

        // 更新价卡绑定关系
        updatePriceCardBindings(param, afterDto);
        afterDto.setId(param.getPriceCardId());
        afterDto.setPriceCardName(param.getPriceCardName());
        afterDto.setCountryCode(param.getCountryCode());
        log.info("更新价卡主表成功，价卡ID: {}", param.getPriceCardId());
    }

    /**
     * 更新价卡绑定关系
     */
    private void updatePriceCardBindings(TobPriceCardItemBatchEditParam param, TobPriceCardItemCompareDTO afterDto) {
        Long priceCardId = param.getPriceCardId();
        List<Long> newReferenceIds = param.getReferenceIds();

        // 如果没有提供绑定关系，则不做处理
        if (newReferenceIds == null) {
            return;
        }

        // 查询现有绑定
        List<PriceCardBinding> existingBindings = priceCardBindingService.lambdaQuery()
                .eq(PriceCardBinding::getPriceCardId, priceCardId)
                .eq(PriceCardBinding::getCardType, PriceCardTypeEnum.TOB.getCode())
                .list();
        Set<Long> existingIds = existingBindings.stream()
                .map(PriceCardBinding::getReferenceId)
                .collect(Collectors.toSet());
        List<TobPriceCardItemCompareDTO.SupplierItemDTO> supplierDTOs = new ArrayList<>();
        if (CollUtil.isNotEmpty(newReferenceIds)) {
            QueryWrapper<BaseBestqiSupplier> queryWrapper = new QueryWrapper<>();
            queryWrapper.in("id", newReferenceIds);
            List<BaseBestqiSupplier> supplierList = baseBestqiSupplierMapper.selectList(queryWrapper);
            if (CollUtil.isNotEmpty(supplierList)) {
                supplierDTOs = supplierList.stream().map(supplier -> {
                    TobPriceCardItemCompareDTO.SupplierItemDTO supplierItemDTO = new TobPriceCardItemCompareDTO.SupplierItemDTO();
                    supplierItemDTO.setId(supplier.getId());
                    supplierItemDTO.setCode(supplier.getCode());
                    supplierItemDTO.setName(supplier.getShortName());
                    return supplierItemDTO;
                }).collect(Collectors.toList());
            }
        }
        afterDto.setReferenceIds(supplierDTOs);
        Set<Long> newIds = new HashSet<>(newReferenceIds);

        // 找出需要删除的绑定
        Set<Long> toDelete = new HashSet<>(existingIds);
        toDelete.removeAll(newIds);

        // 找出需要新增的绑定
        Set<Long> toAdd = new HashSet<>(newIds);
        toAdd.removeAll(existingIds);

        // 删除不再需要的绑定
        if (!toDelete.isEmpty()) {
            priceCardBindingService.lambdaUpdate()
                    .eq(PriceCardBinding::getPriceCardId, priceCardId)
                    .eq(PriceCardBinding::getCardType, PriceCardTypeEnum.TOB.getCode())
                    .in(PriceCardBinding::getReferenceId, toDelete)
                    .remove();
            log.info("删除价卡绑定，数量: {}", toDelete.size());
        }

        // 新增绑定
        if (!toAdd.isEmpty()) {
            List<PriceCardBinding> newBindings = toAdd.stream().map(referenceId -> {
                PriceCardBinding binding = new PriceCardBinding();
                binding.setPriceCardId(priceCardId);
                binding.setCardType(PriceCardTypeEnum.TOB.getCode());
                binding.setReferenceId(referenceId);
                binding.setCreatedTime(new Date());
                return binding;
            }).collect(Collectors.toList());

            priceCardBindingService.saveBatch(newBindings);
            log.info("新增价卡绑定，数量: {}", toAdd.size());
        }
    }

    /**
     * 区间交叉和断层校验
     */
    private void validateRangeOverlap(TobPriceCardItemBatchEditParam param) {
        if (CollUtil.isEmpty(param.getItems())) {
            return;
        }

        try {
            // 构建用于校验的DTO列表
            List<TobPriceCardImportDTO> dtoList = new ArrayList<>();
            for (int i = 0; i < param.getItems().size(); i++) {
                TobPriceCardItemBatchEditParam.TobPriceCardItemParam item = param.getItems().get(i);
                TobPriceCardImportDTO dto = new TobPriceCardImportDTO();
                dto.setRowIndex(i + 1);  // 设置行号（从1开始）
                dto.setOriginFcCode(item.getOriginFcCode());
                dto.setDestFcCode(item.getDestFcCode());
                dto.setDeliveryMode(item.getDeliveryMode());
                dto.setDeliveryModeCode(item.getDeliveryMode());
                dto.setShippingMode(item.getShippingMode());
                dto.setShippingModeCode(item.getShippingMode());
                dto.setPalletType(item.getPalletType());
                dto.setPalletTypeCode(item.getPalletType());
                dto.setQuantityRange(item.getQuantityRange());
                dtoList.add(dto);
            }

            // 执行区间交叉和断层校验
            rangeValidator.validateRangeOverlap(dtoList);

            // 检查是否有错误，并分类收集交叉错误和断层警告
            List<String> overlapErrors = new ArrayList<>();
            List<String> gapWarnings = new ArrayList<>();
            
            for (int i = 0; i < dtoList.size(); i++) {
                TobPriceCardImportDTO dto = dtoList.get(i);
                if (dto.hasErrors()) {
                    String errorPrefix = "第" + (i + 1) + "条：";
                    for (String error : dto.getErrors()) {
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
            }

            // 构建详细的错误消息
            if (!overlapErrors.isEmpty() || !gapWarnings.isEmpty()) {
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
                
                String finalErrorMsg = errorMsg.toString();
                log.error("ToB价卡区间校验失败：{}", finalErrorMsg);
                throw new BusinessException(finalErrorMsg);
            }

            log.info("ToB价卡区间交叉和断层校验通过");

        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("ToB价卡区间校验失败", e);
            throw new BusinessException("数量范围校验失败: " + e.getMessage());
        }
    }

    /**
     * 批量处理费用项（增量更新：分别处理新增、修改、删除）
     */
    private void batchProcessItems(TobPriceCardItemBatchEditParam param, TobPriceCardItemCompareDTO afterDto) {
        Long priceCardId = param.getPriceCardId();
        List<TobPriceCardItemBatchEditParam.TobPriceCardItemParam> items = param.getItems();
        List<TobPriceCardFeeItemCompareDTO> logItems = new ArrayList<>();
        if (CollUtil.isEmpty(items)) {
            log.warn("费用项列表为空，跳过处理");
            afterDto.setItems(logItems);
            return;
        }

        // 1. 处理新增和更新的费用项
        List<TobPriceCardItem> itemsToSave = new ArrayList<>();
        List<TobPriceCardItem> itemsToUpdate = new ArrayList<>();
        SimpleDateFormat sdf = new SimpleDateFormat(DATE_FORMAT);

        for (TobPriceCardItemBatchEditParam.TobPriceCardItemParam itemParam : items) {
            try {
                // 构建费用项实体
                TobPriceCardItem item = buildTobPriceCardItem(priceCardId, itemParam);

                // 根据是否有ID判断新增还是更新
                if (itemParam.getId() != null) {
                    item.setId(itemParam.getId());
                    itemsToUpdate.add(item);
                    log.debug("标记为更新：费用项ID: {}, 起始仓: {}, 目的仓: {}", 
                            itemParam.getId(), itemParam.getOriginFcCode(), itemParam.getDestFcCode());
                } else {
                    itemsToSave.add(item);
                    log.debug("标记为新增：起始仓: {}, 目的仓: {}", 
                            itemParam.getOriginFcCode(), itemParam.getDestFcCode());
                }

            } catch (Exception e) {
                log.error("处理费用项失败，起始仓: {}, 目的仓: {}",
                        itemParam.getOriginFcCode(), itemParam.getDestFcCode(), e);
                throw new BusinessException("处理费用项失败: " + e.getMessage(), e);
            }
        }

        // 2. 批量保存新增的费用项
        if (CollUtil.isNotEmpty(itemsToSave)) {
            tobPriceCardItemService.saveBatch(itemsToSave);
            log.info("批量新增费用项成功，数量: {}", itemsToSave.size());

            // 保存新增费用项的条件表达式（saveBatch后，itemsToSave中的对象会自动填充ID）
            for (TobPriceCardItem savedItem : itemsToSave) {
                savePriceCardItemExpression(savedItem);
                TobPriceCardFeeItemCompareDTO logItem = new TobPriceCardFeeItemCompareDTO();
                BeanUtil.copyProperties(savedItem, logItem);
                logItem.setEffectiveDate(sdf.format(savedItem.getEffectiveDate()));
                logItems.add(logItem);
            }
        }

        // 3. 批量更新费用项
        if (CollUtil.isNotEmpty(itemsToUpdate)) {
            tobPriceCardItemService.updateBatchById(itemsToUpdate);
            log.info("批量更新费用项成功，数量: {}", itemsToUpdate.size());

            // 更新费用项的条件表达式（先逻辑删除旧的，再保存新的）
            for (TobPriceCardItem updatedItem : itemsToUpdate) {
                // 逻辑删除旧的条件表达式
                priceCardItemExpressionService.lambdaUpdate()
                        .eq(PriceCardItemExpression::getCardItemId, updatedItem.getId())
                        .eq(PriceCardItemExpression::getCardType, PriceCardTypeEnum.TOB.getCode())
                        .set(PriceCardItemExpression::getIsDeleted, 1)
                        .update();

                savePriceCardItemExpression(updatedItem);
                // 查找对应的参数并保存新的条件表达式
                TobPriceCardFeeItemCompareDTO logItem = new TobPriceCardFeeItemCompareDTO();
                BeanUtil.copyProperties(updatedItem, logItem);
                logItem.setEffectiveDate(sdf.format(updatedItem.getEffectiveDate()));

                logItems.add(logItem);
            }
        }

        log.info("批量处理费用项完成，新增: {}, 更新: {}", itemsToSave.size(), itemsToUpdate.size());
        if (CollUtil.isNotEmpty(logItems)) {
            logItems.forEach(logItem -> {
                if (StringUtils.isNotBlank(logItem.getQuantityRange())) {
                    logItem.setQuantityRange(logItem.getQuantityRange().replace(" ", ""));
                }
            });
        }
        afterDto.setItems(logItems);
    }

    /**
     * 逻辑删除费用项及其关联的条件表达式
     */
    public void deleteItemsAndExpressions(List<Long> itemIdsToDelete) {
        if (CollUtil.isEmpty(itemIdsToDelete)) {
            return;
        }

        // 逻辑删除price_card_item_expression
        priceCardItemExpressionService.lambdaUpdate()
                .in(PriceCardItemExpression::getCardItemId, itemIdsToDelete)
                .eq(PriceCardItemExpression::getCardType, PriceCardTypeEnum.TOB.getCode())
                .set(PriceCardItemExpression::getIsDeleted, true).update();

        // 逻辑删除tob_price_card_item
        tobPriceCardItemService.removeByIds(itemIdsToDelete);

        log.info("逻辑删除费用项及其表达式成功，数量: {}", itemIdsToDelete.size());
    }

    /**
     * 构建ToB价卡费用项实体
     */
    private TobPriceCardItem buildTobPriceCardItem(Long priceCardId,
                                                   TobPriceCardItemBatchEditParam.TobPriceCardItemParam itemParam) {
        TobPriceCardItem item = new TobPriceCardItem();

        // 设置基本信息
        item.setPriceCardId(priceCardId);
        item.setOriginFcCode(itemParam.getOriginFcCode());
        item.setDestFcCode(itemParam.getDestFcCode());
        item.setDeliveryMode(itemParam.getDeliveryMode());
        item.setShippingMode(itemParam.getShippingMode());
        item.setPalletType(itemParam.getPalletType());
        item.setQuantityRange(itemParam.getQuantityRange() != null ? 
                itemParam.getQuantityRange().replaceAll("\\s+", "") : "");
        item.setPrice(itemParam.getPrice());
        item.setUnit(itemParam.getUnit());
        item.setCurrency(itemParam.getCurrency());

        // 解析生效日期
        Date effectiveDate = parseEffectiveDate(itemParam.getEffectiveDate());
        item.setEffectiveDate(effectiveDate);

        return item;
    }

    /**
     * 解析生效日期
     */
    private Date parseEffectiveDate(String dateStr) {
        try {
            SimpleDateFormat sdf = new SimpleDateFormat(DATE_FORMAT);
            String normalizedDateStr = dateStr.replace("/", "-");
            return sdf.parse(normalizedDateStr);
        } catch (ParseException e) {
            log.error("解析生效日期失败，使用当前日期：{}", dateStr, e);
            return new Date();
        }
    }

    /**
     * 保存价卡条件表达式
     */
    @SneakyThrows
    private void savePriceCardItemExpression(TobPriceCardItem itemParam) {
        // 构建price_card_item_expression实体
        PriceCardItemExpression expression = new PriceCardItemExpression();
        expression.setCardType(PriceCardTypeEnum.TOB.getCode());
        expression.setCardItemId(itemParam.getId());
        expression.setConditionCode(PriceCardConstants.QUANTITY_CONDITION_CODE);
        expression.setConditionNameCn(PriceCardConstants.QUANTITY_CONDITION_NAME);
        expression.setConditionExpressionName(itemParam.getQuantityRange());

        // 解析数量范围规则
        ConditionRuleResult result = ruleParser.parse(PriceCardConstants.QUANTITY_CONDITION_CODE, itemParam.getQuantityRange());
        if (Objects.nonNull(result)) {
            // 将解析结果的参数序列化为JSON存储
            expression.setConditionParam(OBJECT_MAPPER.writeValueAsString(result.getParams()));
            expression.setConditionExpressionText(result.getExpression());
        } else {
            expression.setConditionParam(StringUtils.EMPTY);
            expression.setConditionExpressionText(Boolean.TRUE.toString().toLowerCase(Locale.ROOT));
        }
        priceCardItemExpressionService.save(expression);
        
        log.debug("保存价卡条件表达式成功，cardItemId: {}, quantityRange: {}", itemParam.getId(), itemParam.getQuantityRange());
    }

    /**
     * 保存操作日志
     */
    private void saveOperationLog(TobPriceCardItemCompareDTO afterDto, TobPriceCardItemCompareDTO beforeDto, Map<String, Map<String, String>> dictCodeToValueMap) {
        afterDto.setId(beforeDto.getId());
        operationLogSaveService.saveOperationLogWithHtmlByDict(
                PriceCardTypeEnum.TOB.getCode().toUpperCase(Locale.ROOT),
                afterDto.getId(),
                "批量编辑ToB价卡费用项",
                beforeDto,
                afterDto,
                dictCodeToValueMap
        );
    }
}

