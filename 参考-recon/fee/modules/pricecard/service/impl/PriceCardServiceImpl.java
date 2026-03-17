package org.bsq.tms.fee.modules.pricecard.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.lang.UUID;
import com.alibaba.fastjson.JSON;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.bsq.tms.common.service.ICommonTaskInfoService;
import org.bsq.tms.common.service.IOperationLogSaveService;
import org.bsq.tms.common.task.vo.TaskCreateVO;
import org.bsq.tms.fee.common.constants.PriceCardConstants;
import org.bsq.tms.fee.common.constants.task.FeeCommonTaskEnum;
import org.bsq.tms.fee.common.converter.LengthConverter;
import org.bsq.tms.fee.common.converter.WeightConverter;
import org.bsq.tms.fee.common.enums.CountTypeEnum;
import org.bsq.tms.fee.common.enums.FeeCategoryEnum;
import org.bsq.tms.fee.common.enums.PriceCardTypeEnum;
import org.bsq.tms.fee.common.enums.StorageAgeUnitEnum;
import org.bsq.tms.fee.common.util.MapUtils;
import org.bsq.tms.fee.common.util.QlExpressUtil;
import org.bsq.tms.fee.modules.base.domain.entity.BaseBestqiSupplier;
import org.bsq.tms.fee.modules.base.domain.entity.BaseExchangeRate;
import org.bsq.tms.fee.modules.base.domain.entity.BaseWarehouse;
import org.bsq.tms.fee.modules.base.mapper.BaseBestqiSupplierMapper;
import org.bsq.tms.fee.modules.base.mapper.BaseExchangeRateMapper;
import org.bsq.tms.fee.modules.base.mapper.BaseWarehouseMapper;
import org.bsq.tms.fee.modules.base.service.ISysDictService;
import org.bsq.tms.fee.modules.pricecard.domain.dto.*;
import org.bsq.tms.fee.modules.pricecard.domain.entity.*;
import org.bsq.tms.fee.modules.pricecard.domain.vo.*;
import org.bsq.tms.fee.modules.pricecard.domain.vo.PriceCalculateWithItemsRequest.ItemProductInfo;
import org.bsq.tms.fee.modules.pricecard.domain.vo.PriceCalculateWithItemsRequest.TotalSizeInfo;
import org.bsq.tms.fee.modules.pricecard.domain.vo.PriceCalculateWithItemsResponse.ItemFeeResult;
import org.bsq.tms.fee.modules.pricecard.mapper.PriceCardBindingMapper;
import org.bsq.tms.fee.modules.pricecard.mapper.PriceCardMapper;
import org.bsq.tms.fee.modules.pricecard.service.*;
import org.jeecg.bestqi.dict.DictHandler;
import org.jeecg.common.util.RedisUtil;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 价卡主表 Service 实现类
 */
@Service
@Slf4j
public class PriceCardServiceImpl extends ServiceImpl<PriceCardMapper, PriceCard> implements IPriceCardService {

    @Resource
    private IPriceCardBindingService priceCardBindingService;

    @Resource
    private IWarehousePriceCardItemService warehousePriceCardItemService;

    @Resource
    private ITobPriceCardItemService tobPriceCardItemService;

    @Resource
    private IPriceCardItemExpressionService priceCardItemExpressionService;

    @Resource
    private PriceCardMapper priceCardMapper;

    @Resource
    private ICommonTaskInfoService commonTaskInfoService;

    @Resource
    private BaseExchangeRateMapper baseExchangeRateMapper;


    @Resource
    private BaseBestqiSupplierMapper baseBestqiSupplierMapper;

    @Resource
    private BaseWarehouseMapper baseWarehouseMapper;

    @Resource
    private PriceCardBindingMapper bindingMapper;

    @Resource
    private IOperationLogSaveService operationLogSaveService;

    @Resource
    private DictHandler dictHandler;

    @Resource
    private ISysDictService sysDictService;

    @Resource
    private RedisUtil redisUtil;

    // 长度单位转换器（转换为厘米）
    private final LengthConverter lengthConverter = new LengthConverter();

    // 重量单位转换器（转换为千克）
    private final WeightConverter weightConverter = new WeightConverter();

    // 日期格式化器（复用，避免重复创建）
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    // Redis缓存Key前缀和过期时间
    private static final String CACHE_KEY_PREFIX_PRICE_CARD = "pricecard:card:";
    private static final String CACHE_KEY_PREFIX_PRICE_CARD_WAREHOUSE = "pricecard:warehouse:";
    private static final String CACHE_KEY_PREFIX_PRICE_CARD_ITEMS = "pricecard:items:";
    private static final String CACHE_KEY_PREFIX_PRICE_CARD_EXPRESSIONS = "pricecard:expressions:";
    private static final int CACHE_EXPIRE_SECONDS = 3600; // 1小时
    private static final int CACHE_NULL_EXPIRE_SECONDS = 300; // null值缓存5分钟，避免缓存穿透

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long addPriceCard(PriceCardSaveParam param) {
        log.info("开始新增价卡，价卡名称: {}, 国家: {}, 币种: {}",
                param.getPriceCardName(), param.getCountryCode(), param.getCurrency());

        // 1. 校验价卡名称是否重复
        long count = this.lambdaQuery()
                .eq(PriceCard::getPriceCardName, param.getPriceCardName())
                .eq(PriceCard::getCardType, param.getCardType())
                .count();
        if (count > 0) {
            log.error("价卡名称已存在: {}", param.getPriceCardName());
            throw new IllegalArgumentException("价卡名称已存在");
        }

        // 2. 保存价卡主表
        PriceCard priceCard = new PriceCard();
        BeanUtils.copyProperties(param, priceCard);

        // 添加版本号
        priceCard.setCardVersion(UUID.fastUUID().toString(true));

        this.save(priceCard);

        // 3. 保存价卡与仓库/服务商的绑定关系
        List<PriceCardSaveCompareDTO.WarehouseItemDTO> tobItemDTOList = new ArrayList<>();
        List<WarehousePriceCardSaveCompareDTO.WarehouseItemDTO> warehouseItemDTOList = new ArrayList<>();
        if (!CollectionUtils.isEmpty(param.getReferenceIds())) {
            List<PriceCardBinding> bindingList = new ArrayList<>();
            for (Long referenceId : param.getReferenceIds()) {
                PriceCardBinding binding = new PriceCardBinding();
                binding.setCardType(param.getCardType());
                binding.setPriceCardId(priceCard.getId());
                binding.setReferenceId(referenceId);
                bindingList.add(binding);
            }
            priceCardBindingService.saveBatch(bindingList);
            if (Objects.equals(PriceCardTypeEnum.WAREHOUSE.getCode(), param.getCardType())) {
                List<BaseWarehouse> baseWarehouses = baseWarehouseMapper.selectList(new LambdaQueryWrapper<BaseWarehouse>().in(BaseWarehouse::getId, param.getReferenceIds()));
                if (org.apache.commons.collections4.CollectionUtils.isNotEmpty(baseWarehouses)) {
                    warehouseItemDTOList = baseWarehouses.stream().map(baseWarehouse -> {
                        WarehousePriceCardSaveCompareDTO.WarehouseItemDTO warehouseItemDTO = new WarehousePriceCardSaveCompareDTO.WarehouseItemDTO();
                        warehouseItemDTO.setCode(baseWarehouse.getWarehouseCode());
                        warehouseItemDTO.setName(baseWarehouse.getWarehouseDesc());
                        return warehouseItemDTO;
                    }).collect(Collectors.toList());
                }
            } else {
                List<BaseBestqiSupplier> baseBestqiSuppliers = baseBestqiSupplierMapper.selectList(new LambdaQueryWrapper<BaseBestqiSupplier>().in(BaseBestqiSupplier::getId, param.getReferenceIds()));
                if (org.apache.commons.collections4.CollectionUtils.isNotEmpty(baseBestqiSuppliers)) {
                    tobItemDTOList = baseBestqiSuppliers.stream().map(baseBestqiSupplier -> {
                        PriceCardSaveCompareDTO.WarehouseItemDTO warehouseItemDTO = new PriceCardSaveCompareDTO.WarehouseItemDTO();
                        warehouseItemDTO.setCode(baseBestqiSupplier.getCode());
                        warehouseItemDTO.setName(baseBestqiSupplier.getShortName());
                        return warehouseItemDTO;
                    }).collect(Collectors.toList());
                }
            }
        }
        if (Objects.equals(PriceCardTypeEnum.TOB.getCode(), param.getCardType())) {
            PriceCardSaveCompareDTO saveCompareDTO = new PriceCardSaveCompareDTO();
            BeanUtils.copyProperties(param, saveCompareDTO);
            saveCompareDTO.setReferenceIds(tobItemDTOList);
            String priceCardType = PriceCardTypeEnum.TOB.getCode();
            operationLogSaveService.saveOperationLogWithHtml(priceCardType.toUpperCase(Locale.ROOT), priceCard.getId(), "新增价卡", null, saveCompareDTO);
        } else {
            WarehousePriceCardSaveCompareDTO saveCompareDTO = new WarehousePriceCardSaveCompareDTO();
            BeanUtils.copyProperties(param, saveCompareDTO);
            saveCompareDTO.setReferenceIds(warehouseItemDTOList);
            String priceCardType = PriceCardTypeEnum.WAREHOUSE.getCode();
            operationLogSaveService.saveOperationLogWithHtml(priceCardType.toUpperCase(Locale.ROOT), priceCard.getId(), "新增价卡", null, saveCompareDTO);
        }
        log.info("新增价卡成功，价卡ID: {}, 价卡名称: {}", priceCard.getId(), priceCard.getPriceCardName());
        return priceCard.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updatePriceCard(PriceCardSaveParam param, boolean logFlag) {
        log.info("开始编辑价卡，价卡ID: {}, 价卡名称: {}", param.getId(), param.getPriceCardName());

        if (Objects.isNull(param.getId())) {
            throw new IllegalArgumentException("价卡ID不能为空");
        }

        // 1. 校验价卡是否存在
        PriceCard existPriceCard = this.getById(param.getId());
        if (Objects.isNull(existPriceCard)) {
            log.error("价卡不存在，ID: {}", param.getId());
            throw new IllegalArgumentException("价卡不存在");
        }

        // 保存更新前的数据用于操作日志（before数据）
        WarehousePriceCardSaveCompareDTO beforeDto = buildPriceCardCompareDTO(existPriceCard, param.getCardType());

        // 2. 校验价卡名称是否重复（排除自己）
        long count = this.lambdaQuery()
                .eq(PriceCard::getPriceCardName, param.getPriceCardName())
                .eq(PriceCard::getCardType, param.getCardType())
                .ne(PriceCard::getId, param.getId())
                .count();
        if (count > 0) {
            log.error("价卡名称已存在: {}", param.getPriceCardName());
            throw new IllegalArgumentException("价卡名称已存在");
        }

        // 4. 更新价卡主表
        PriceCard priceCard = new PriceCard();
        BeanUtils.copyProperties(param, priceCard);

        // 添加版本号
        priceCard.setCardVersion(UUID.fastUUID().toString(true));

        this.updateById(priceCard);

        // 5 更新价卡与仓库/服务商的绑定关系
        List<WarehousePriceCardSaveCompareDTO.WarehouseItemDTO> warehouseItemDTOList = changeBindings(param, logFlag);
        if (logFlag) {
            // 6. 保存操作日志（after数据）
            WarehousePriceCardSaveCompareDTO afterDto = new WarehousePriceCardSaveCompareDTO();
            BeanUtils.copyProperties(param, afterDto);
            afterDto.setCardVersion(priceCard.getCardVersion());
            afterDto.setReferenceIds(warehouseItemDTOList);
            String priceCardType = Objects.equals(PriceCardTypeEnum.TOB.getCode(), param.getCardType()) ? PriceCardTypeEnum.TOB.getCode() : PriceCardTypeEnum.WAREHOUSE.getCode();
            operationLogSaveService.saveOperationLogWithHtml(priceCardType.toUpperCase(Locale.ROOT), param.getId(), "编辑价卡", beforeDto, afterDto);
        }
        log.info("编辑价卡成功，价卡ID: {}, 价卡名称: {}", param.getId(), param.getPriceCardName());

        // 7. 批量编辑价卡费用项
        batchEditPriceCardItemTask(param);
    }

    private List<WarehousePriceCardSaveCompareDTO.WarehouseItemDTO> changeBindings(PriceCardSaveParam param, boolean logFlag) {
        List<WarehousePriceCardSaveCompareDTO.WarehouseItemDTO> warehouseItemDTOList = new ArrayList<>();

        // tob价卡不能编辑服务商
        if (StringUtils.equals(PriceCardTypeEnum.TOB.getCode(), param.getCardType())) {
            return warehouseItemDTOList;
        }

        if (CollUtil.isEmpty(param.getReferenceIds())) {
            param.setReferenceIds(new ArrayList<>());
        }

        // 5.1 删除旧的绑定关系 物理删除旧的绑定关系，避免唯一索引冲突
        bindingMapper.deleteByPriceCardIdAndCardType(param.getId(), param.getCardType());

        List<PriceCardBinding> bindingList = new ArrayList<>();
        for (Long referenceId : param.getReferenceIds()) {
            PriceCardBinding binding = new PriceCardBinding();
            binding.setCardType(param.getCardType());
            binding.setPriceCardId(param.getId());
            binding.setReferenceId(referenceId);
            bindingList.add(binding);
        }
        priceCardBindingService.saveBatch(bindingList);

        if (logFlag) {
            // 查询仓库/服务商信息用于操作日志
            if (Objects.equals(PriceCardTypeEnum.WAREHOUSE.getCode(), param.getCardType())) {
                if(CollUtil.isNotEmpty(param.getReferenceIds())) {
                    List<BaseWarehouse> baseWarehouses = baseWarehouseMapper.selectList(
                            new LambdaQueryWrapper<BaseWarehouse>().in(BaseWarehouse::getId, param.getReferenceIds()));
                    if (org.apache.commons.collections4.CollectionUtils.isNotEmpty(baseWarehouses)) {
                        warehouseItemDTOList = baseWarehouses.stream().map(baseWarehouse -> {
                            WarehousePriceCardSaveCompareDTO.WarehouseItemDTO warehouseItemDTO = new WarehousePriceCardSaveCompareDTO.WarehouseItemDTO();
                            warehouseItemDTO.setId(baseWarehouse.getId());
                            warehouseItemDTO.setCode(baseWarehouse.getWarehouseCode());
                            warehouseItemDTO.setName(baseWarehouse.getWarehouseDesc());
                            return warehouseItemDTO;
                        }).collect(Collectors.toList());
                    }
                }
            } else {
                List<BaseBestqiSupplier> baseBestqiSuppliers = baseBestqiSupplierMapper.selectList(
                        new LambdaQueryWrapper<BaseBestqiSupplier>().in(CollUtil.isNotEmpty(param.getReferenceIds()), BaseBestqiSupplier::getId, param.getReferenceIds()));
                if (org.apache.commons.collections4.CollectionUtils.isNotEmpty(baseBestqiSuppliers)) {
                    warehouseItemDTOList = baseBestqiSuppliers.stream().map(baseBestqiSupplier -> {
                        WarehousePriceCardSaveCompareDTO.WarehouseItemDTO warehouseItemDTO = new WarehousePriceCardSaveCompareDTO.WarehouseItemDTO();
                        warehouseItemDTO.setId(baseBestqiSupplier.getId());
                        warehouseItemDTO.setCode(baseBestqiSupplier.getCode());
                        warehouseItemDTO.setName(baseBestqiSupplier.getShortName());
                        return warehouseItemDTO;
                    }).collect(Collectors.toList());
                }
            }
        }
        return warehouseItemDTOList;
    }

    /**
     * 构建价卡对比DTO（用于操作日志）
     *
     * @param priceCard 价卡实体
     * @param cardType 价卡类型
     * @return 价卡对比DTO
     */
    private WarehousePriceCardSaveCompareDTO buildPriceCardCompareDTO(PriceCard priceCard, String cardType) {
        WarehousePriceCardSaveCompareDTO dto = new WarehousePriceCardSaveCompareDTO();
        dto.setId(priceCard.getId());
        dto.setCardType(priceCard.getCardType());
        dto.setPriceCardName(priceCard.getPriceCardName());
        dto.setCountryCode(priceCard.getCountryCode());
        dto.setStatus(priceCard.getStatus());
        dto.setCardVersion(priceCard.getCardVersion());
        if(StringUtils.isNotBlank(priceCard.getCurrency())) {
            dto.setCurrency(priceCard.getCurrency());
        }
        // 查询绑定关系
        List<Long> referenceIds = priceCardBindingService.lambdaQuery()
                .select(PriceCardBinding::getReferenceId)
                .eq(PriceCardBinding::getCardType, cardType)
                .eq(PriceCardBinding::getPriceCardId, priceCard.getId())
                .list()
                .stream()
                .map(PriceCardBinding::getReferenceId)
                .collect(Collectors.toList());

        // 查询仓库/服务商信息
        List<WarehousePriceCardSaveCompareDTO.WarehouseItemDTO> warehouseItemDTOList = new ArrayList<>();
        if (!CollectionUtils.isEmpty(referenceIds)) {
            if (Objects.equals(PriceCardTypeEnum.WAREHOUSE.getCode(), cardType)) {
                List<BaseWarehouse> baseWarehouses = baseWarehouseMapper.selectList(
                        new LambdaQueryWrapper<BaseWarehouse>().in(BaseWarehouse::getId, referenceIds));
                if (org.apache.commons.collections4.CollectionUtils.isNotEmpty(baseWarehouses)) {
                    warehouseItemDTOList = baseWarehouses.stream().map(baseWarehouse -> {
                        WarehousePriceCardSaveCompareDTO.WarehouseItemDTO warehouseItemDTO = new WarehousePriceCardSaveCompareDTO.WarehouseItemDTO();
                        warehouseItemDTO.setId(baseWarehouse.getId());
                        warehouseItemDTO.setCode(baseWarehouse.getWarehouseCode());
                        warehouseItemDTO.setName(baseWarehouse.getWarehouseDesc());
                        return warehouseItemDTO;
                    }).collect(Collectors.toList());
                }
            }
        }

        dto.setReferenceIds(warehouseItemDTOList);
        return dto;
    }

    private void batchEditPriceCardItemTask(PriceCardSaveParam param) {
        // 文件不存在时，不执行任务
        if (StringUtils.isBlank(param.getOssFilePath())) {
            return;
        }
        // 构建TaskCreateVO
        TaskCreateVO taskCreateVO = new TaskCreateVO();
        taskCreateVO.setOriginPath(param.getOssFilePath());
        taskCreateVO.setOriginName(param.getOriginFileName());
        if (StringUtils.equals(param.getCardType(), PriceCardTypeEnum.WAREHOUSE.getCode())) {
            // MQ配置（与消费者保持一致）
            taskCreateVO.setTaskDefinition(FeeCommonTaskEnum.EDIT_PRICE_CARD_IMPORT.build());
        } else {
            // MQ配置（与消费者保持一致）
            taskCreateVO.setTaskDefinition(FeeCommonTaskEnum.TOB_EDIT_PRICE_CARD_IMPORT.build());
        }
        param.setPriceCardId(param.getId());
        taskCreateVO.setParamJson(JSON.toJSONString(param));
        // 调用tms-common的createTask服务
        Long taskId = commonTaskInfoService.createTask(taskCreateVO);
        log.info("批量导入仓库价卡费用项导入任务创建成功, taskId: {}", taskId);
    }
    /**
     * 校验服务商/仓库是否已被其他价卡绑定
     * 规则：一个价卡可以绑定多个服务商/仓库，但一个服务商/仓库只能被一个价卡绑定
     * 优化：只对启用状态且未删除的仓库/服务商进行校验，异常提示中显示名称而非ID
     *
     * @param referenceIds       服务商/仓库ID列表
     * @param cardType           价卡类型
     * @param excludePriceCardId 排除的价卡ID（编辑时使用，新增时为null）
     */
    private void validateReferenceBinding(List<Long> referenceIds, String cardType, Long excludePriceCardId) {
        // 过滤出启用状态的referenceId
        List<Long> validReferenceIds = referenceIds;
        Map<Long, String> referenceIdToNameMap = new HashMap<>();

        if (PriceCardTypeEnum.WAREHOUSE.getCode().equals(cardType)) {
            // 仓库价卡：查询所有referenceId对应的仓库信息
            List<BaseWarehouse> warehouses = baseWarehouseMapper.selectBatchIds(referenceIds);

            if (!CollectionUtils.isEmpty(warehouses)) {
                // 只保留启用状态（warehouseStatus=1）的仓库ID
                validReferenceIds = warehouses.stream()
                        .filter(warehouse -> warehouse.getWarehouseStatus() != null && warehouse.getWarehouseStatus() == 1)
                        .map(BaseWarehouse::getId)
                        .collect(Collectors.toList());

                // 构建ID到名称的映射，用于异常提示
                referenceIdToNameMap = warehouses.stream()
                        .filter(warehouse -> warehouse.getWarehouseStatus() != null && warehouse.getWarehouseStatus() == 1)
                        .collect(Collectors.toMap(
                                BaseWarehouse::getId,
                                warehouse -> warehouse.getWarehouseDesc() != null ? warehouse.getWarehouseDesc() : "未知仓库",
                                (existing, replacement) -> existing
                        ));
            }

            // 如果没有启用状态的仓库，直接返回，不需要校验
            if (CollectionUtils.isEmpty(validReferenceIds)) {
                log.info("没有启用状态的仓库需要校验绑定关系");
                return;
            }
        } else if (PriceCardTypeEnum.TOB.getCode().equals(cardType)) {
            // ToB价卡：查询所有referenceId对应的服务商信息
            List<BaseBestqiSupplier> suppliers = baseBestqiSupplierMapper.selectBatchIds(referenceIds);

            if (!CollectionUtils.isEmpty(suppliers)) {
                // 只保留启用状态（status=1）且未删除（isDeleted=0或null）的服务商ID
                validReferenceIds = suppliers.stream()
                        .filter(supplier -> supplier.getIsDeleted() == null || supplier.getIsDeleted() == 0)
                        .map(BaseBestqiSupplier::getId)
                        .collect(Collectors.toList());

                // 构建ID到名称的映射，用于异常提示
                referenceIdToNameMap = suppliers.stream()
                        .filter(supplier -> supplier.getIsDeleted() == null || supplier.getIsDeleted() == 0)
                        .collect(Collectors.toMap(
                                BaseBestqiSupplier::getId,
                                supplier -> supplier.getShortName() != null ? supplier.getShortName() : "未知服务商",
                                (existing, replacement) -> existing
                        ));
            }

            // 如果没有启用状态且未删除的服务商，直接返回，不需要校验
            if (CollectionUtils.isEmpty(validReferenceIds)) {
                log.info("没有启用状态且未删除的服务商需要校验绑定关系");
                return;
            }
        }

        // 查询这些referenceId是否已被其他价卡绑定
        List<PriceCardBinding> existBindings = priceCardBindingService.lambdaQuery()
                .eq(PriceCardBinding::getCardType, cardType)
                .in(PriceCardBinding::getReferenceId, validReferenceIds)
                .list();

        // 如果是编辑操作，需要排除当前价卡的绑定
        if (excludePriceCardId != null) {
            existBindings = existBindings.stream()
                    .filter(binding -> !binding.getPriceCardId().equals(excludePriceCardId))
                    .collect(Collectors.toList());
        }

        // 如果存在已绑定的记录，抛出异常
        if (!CollectionUtils.isEmpty(existBindings)) {
            // 收集已绑定的referenceId
            List<Long> boundReferenceIds = existBindings.stream()
                    .map(PriceCardBinding::getReferenceId)
                    .distinct()
                    .collect(Collectors.toList());

            // 查询对应的价卡信息，用于提示
            List<Long> boundPriceCardIds = existBindings.stream()
                    .map(PriceCardBinding::getPriceCardId)
                    .distinct()
                    .collect(Collectors.toList());

            List<PriceCard> boundPriceCards = this.listByIds(boundPriceCardIds);
            String priceCardNames = boundPriceCards.stream()
                    .map(PriceCard::getPriceCardName)
                    .collect(Collectors.joining("、"));

            // 构建异常提示信息
            String referenceInfo;
            if (PriceCardTypeEnum.WAREHOUSE.getCode().equals(cardType)) {
                // 仓库价卡：显示仓库名称
                if (!referenceIdToNameMap.isEmpty()) {
                    Map<Long, String> finalReferenceIdToNameMap1 = referenceIdToNameMap;
                    referenceInfo = boundReferenceIds.stream()
                            .map(id -> finalReferenceIdToNameMap1.getOrDefault(id, "ID:" + id))
                            .collect(Collectors.joining("、"));
                } else {
                    referenceInfo = boundReferenceIds.toString();
                }
                log.error("仓库【{}】已被价卡【{}】绑定", referenceInfo, priceCardNames);
                throw new IllegalArgumentException(
                        String.format("仓库【%s】已被价卡【%s】绑定，一个仓库只能被一个价卡绑定",
                                referenceInfo, priceCardNames));
            } else {
                // ToB价卡：显示服务商名称
                if (!referenceIdToNameMap.isEmpty()) {
                    Map<Long, String> finalReferenceIdToNameMap = referenceIdToNameMap;
                    referenceInfo = boundReferenceIds.stream()
                            .map(id -> finalReferenceIdToNameMap.getOrDefault(id, "ID:" + id))
                            .collect(Collectors.joining("、"));
                } else {
                    referenceInfo = boundReferenceIds.toString();
                }
                log.error("服务商【{}】已被价卡【{}】绑定", referenceInfo, priceCardNames);
                throw new IllegalArgumentException(
                        String.format("服务商【%s】已被价卡【%s】绑定，一个服务商只能被一个价卡绑定",
                                referenceInfo, priceCardNames));
            }
        }
    }

    @Override
    public PriceCalculateResponse calculate(PriceCalculateRequest request) {
        if (log.isDebugEnabled()) {
            log.debug("开始价卡计算，价卡ID: {}", request.getPriceCardId());
        }

        // 1. 校验价卡是否存在（使用缓存）
        PriceCard priceCard = null;
        if (Objects.nonNull(request.getPriceCardId())) {
            priceCard = getPriceCardByIdWithCache(request.getPriceCardId());
        }
        if (StringUtils.isNotBlank(request.getWarehouseCode())) {
            priceCard = getPriceCardByWarehouseCodeWithCache(request.getWarehouseCode());
        }
        if (Objects.isNull(priceCard)) {
            log.error("价卡不存在，ID: {}", request);
            throw new IllegalArgumentException("价卡不存在");
        }

        // 2. 查询仓库价卡费用项明细列表（使用缓存）
        List<WarehousePriceCardItem> allItems = getPriceCardItemsWithCache(priceCard.getId());

        if (CollectionUtils.isEmpty(allItems)) {
            log.warn("价卡费用项明细为空，价卡ID: {}", priceCard.getId());
            return buildEmptyResponse();
        }

        if (log.isDebugEnabled()) {
            log.debug("查询到价卡费用项明细数量: {}", allItems.size());
        }

        // 3. 按费项分类(feeCategory)分组
        Map<String, List<WarehousePriceCardItem>> categoryMap = allItems.stream()
                .collect(Collectors.groupingBy(item ->
                    StringUtils.defaultIfBlank(item.getFeeCategory(), "未分类")));

        if (log.isDebugEnabled()) {
            log.debug("费项分类分组结果: {}", categoryMap.keySet());
        }

        // 4. 为每种费用类型创建对应的计算上下文
        String currentDate = LocalDate.now().format(DATE_FORMATTER);
        InboundCalculateContext inboundContext = convertToInboundContext(request, currentDate);
        StorageRentCalculateContext storageContext = convertToStorageRentContext(request, currentDate);
        OutboundCalculateContext outboundContext = convertToOutboundContext(request, currentDate);

        // 5. 批量查询表达式（使用缓存）
        List<Long> itemIds = allItems.stream().map(WarehousePriceCardItem::getId).collect(Collectors.toList());
        Map<Long, List<PriceCardItemExpression>> expressionsMap = getPriceCardExpressionsWithCache(priceCard.getId(), itemIds);
        // 6. 对每个分类的费用项进行筛选和匹配
        Map<String, List<WarehousePriceCardItem>> matchedItemsMap = new HashMap<>();

        for (Map.Entry<String, List<WarehousePriceCardItem>> entry : categoryMap.entrySet()) {
            String category = entry.getKey();
            List<WarehousePriceCardItem> items = entry.getValue();

            if (log.isDebugEnabled()) {
                log.debug("处理费项分类: {}, 费用项数量: {}", category, items.size());
            }

            // 6.1 单选条件筛选
            List<WarehousePriceCardItem> filteredItems = filterBySingleConditions(items, request);

            if (log.isDebugEnabled()) {
                log.debug("费项分类 {} 筛选后数量: {}", category, filteredItems.size());
            }

            // 6.2 根据费项分类选择对应的上下文进行条件表达式匹配
            List<WarehousePriceCardItem> matchedItems;
            if (FeeCategoryEnum.INBOUND.getCode().equals(category)) {
                matchedItems = matchByExpressions(filteredItems, inboundContext, expressionsMap);
            } else if (FeeCategoryEnum.STORAGE.getCode().equals(category)) {
                matchedItems = matchByExpressions(filteredItems, storageContext, expressionsMap);
            } else if (FeeCategoryEnum.OUTBOUND.getCode().equals(category)) {
                matchedItems = matchByExpressions(filteredItems, outboundContext, expressionsMap);
            } else {
                log.warn("未知的费项分类: {}", category);
                matchedItems = Collections.emptyList();
            }

            if (log.isDebugEnabled()) {
                log.debug("费项分类 {} 表达式匹配后数量: {}", category, matchedItems.size());
            }

            if (!CollectionUtils.isEmpty(matchedItems)) {
                matchedItemsMap.put(category, matchedItems);
            }
        }

        // 7. 构建响应结果（使用不同类型的context，传入request用于判断是否是单日库存费）
        PriceCalculateResponse response = buildResponse(matchedItemsMap, priceCard,
                inboundContext, storageContext, outboundContext, request);

        if (log.isDebugEnabled()) {
            log.debug("价卡计算完成，价卡ID: {}, 匹配到的费项分类数: {}",
                    priceCard.getId(), matchedItemsMap.size());
        }

        return response;
    }

    /**
     * 多商品项价卡计算
     * 支持传入多个item商品信息和产品尺寸明细
     * 每个item分别匹配表达式并计算费用，同时使用总尺寸信息计算总体费用项
     */
    @Override
    public PriceCalculateWithItemsResponse calculateWithItems(PriceCalculateWithItemsRequest request) {
        log.info("开始多商品项价卡计算，价卡ID: {}, 商品项数量: {}",
                request.getPriceCardId(), request.getItemProductInfoList().size());

        // 1. 校验价卡是否存在
        PriceCard priceCard = this.getById(request.getPriceCardId());
        if (Objects.isNull(priceCard)) {
            log.error("价卡不存在，ID: {}", request.getPriceCardId());
            throw new IllegalArgumentException("价卡不存在");
        }

        // 2. 查询仓库价卡费用项明细列表
        List<WarehousePriceCardItem> allItems = warehousePriceCardItemService.lambdaQuery()
                .eq(WarehousePriceCardItem::getPriceCardId, request.getPriceCardId())
                .list();

        if (CollectionUtils.isEmpty(allItems)) {
            log.warn("价卡费用项明细为空，价卡ID: {}", request.getPriceCardId());
            return buildEmptyWithItemsResponse(priceCard);
        }

        log.info("查询到价卡费用项明细数量: {}", allItems.size());

        // 3. 按费项分类(feeCategory)分组
        Map<String, List<WarehousePriceCardItem>> categoryMap = allItems.stream()
                .collect(Collectors.groupingBy(item ->
                        StringUtils.defaultIfBlank(item.getFeeCategory(), "未分类")));

        // 4. 获取汇率和币种
        String localCurrency = priceCard.getCurrency();
        String foreignCurrency = "USD";
        BigDecimal exchangeRate = getExchangeRate(foreignCurrency, localCurrency);

        // 5. 获取字典
        List<String> feeItemDic = new ArrayList<>();
        feeItemDic.add("price_card_fee_item");
        feeItemDic.add("price_card_fee_category");
        Map<String, Map<String, String>> dictCodeToValueMap = sysDictService.getDictCodeToValueMap(feeItemDic);
        Map<String, String> priceCardFeeItemMap = dictCodeToValueMap.get("price_card_fee_item");
        Map<String, String> priceCardFeeCategoryMap = dictCodeToValueMap.get("price_card_fee_category");

        String currentDate = LocalDate.now().format(DATE_FORMATTER);

        // 6. 遍历每个item，计算各自的费用
        List<ItemFeeResult> itemFeeResults = new ArrayList<>();
        BigDecimal allItemsLocalTotal = BigDecimal.ZERO;
        BigDecimal allItemsForeignTotal = BigDecimal.ZERO;

        for (ItemProductInfo itemInfo : request.getItemProductInfoList()) {
            log.info("处理商品项: {}", itemInfo.getItem());

            // 6.1 为当前item构建计算上下文（包含单个item的尺寸信息和总尺寸信息）
            ItemCalculateContext itemContext = buildItemCalculateContext(itemInfo, request.getTotalSizeInfo(),
                    request.getInboundInfo(), request.getComplianceInfo(), request.getOutboundInfo(), currentDate);

            // 6.2 对每个分类进行筛选和匹配
            Map<String, List<WarehousePriceCardItem>> itemMatchedItemsMap = new HashMap<>();

            for (Map.Entry<String, List<WarehousePriceCardItem>> entry : categoryMap.entrySet()) {
                String category = entry.getKey();
                List<WarehousePriceCardItem> items = entry.getValue();

                // 单选条件筛选（复用原有逻辑，需要构建临时的PriceCalculateRequest）
                PriceCalculateRequest tempRequest = buildTempPriceCalculateRequest(request, itemInfo);
                List<WarehousePriceCardItem> filteredItems = filterBySingleConditions(items, tempRequest);

                // 表达式匹配（使用包含单个item尺寸信息的上下文）
                List<WarehousePriceCardItem> matchedItems = matchByExpressionsWithItemContext(filteredItems, itemContext, category);

                if (!CollectionUtils.isEmpty(matchedItems)) {
                    itemMatchedItemsMap.put(category, matchedItems);
                }
            }

            // 6.3 计算该item的费用
            List<FeeCategoryResult> itemFeeCategoryResults = buildFeeCategoryResultsWithItemContext(
                    itemMatchedItemsMap, itemContext, request, exchangeRate,
                    priceCardFeeItemMap, priceCardFeeCategoryMap, localCurrency, foreignCurrency);

            // 6.4 计算该item的小计
            BigDecimal itemLocalTotal = itemFeeCategoryResults.stream()
                    .map(FeeCategoryResult::getSubtotalLocal)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal itemForeignTotal = itemFeeCategoryResults.stream()
                    .map(FeeCategoryResult::getSubtotalForeign)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            allItemsLocalTotal = allItemsLocalTotal.add(itemLocalTotal);
            allItemsForeignTotal = allItemsForeignTotal.add(itemForeignTotal);

            // 6.5 构建item费用结果
            ItemFeeResult itemFeeResult = ItemFeeResult.builder()
                    .item(itemInfo.getItem())
                    .feeCategoryResults(itemFeeCategoryResults)
                    .subtotalLocal(itemLocalTotal.setScale(10, BigDecimal.ROUND_HALF_UP))
                    .subtotalForeign(itemForeignTotal.setScale(10, BigDecimal.ROUND_HALF_UP))
                    .currencyLocal(localCurrency)
                    .currencyForeign(foreignCurrency)
                    .build();

            itemFeeResults.add(itemFeeResult);
        }

        // 7. 使用总尺寸信息计算总体费用项
        TotalSizeCalculateContext totalContext = buildTotalSizeCalculateContext(request.getTotalSizeInfo(),
                request.getInboundInfo(), request.getComplianceInfo(), request.getOutboundInfo(), currentDate);

        Map<String, List<WarehousePriceCardItem>> totalMatchedItemsMap = new HashMap<>();

        for (Map.Entry<String, List<WarehousePriceCardItem>> entry : categoryMap.entrySet()) {
            String category = entry.getKey();
            List<WarehousePriceCardItem> items = entry.getValue();

            // 单选条件筛选
            PriceCalculateRequest tempRequest = buildTempPriceCalculateRequestForTotal(request);
            List<WarehousePriceCardItem> filteredItems = filterBySingleConditions(items, tempRequest);

            // 表达式匹配（使用总尺寸信息的上下文）
            List<WarehousePriceCardItem> matchedItems = matchByExpressionsWithTotalContext(filteredItems, totalContext, category);

            if (!CollectionUtils.isEmpty(matchedItems)) {
                totalMatchedItemsMap.put(category, matchedItems);
            }
        }

        // 计算总体费用项
        List<FeeCategoryResult> totalFeeCategoryResults = buildFeeCategoryResultsWithTotalContext(
                totalMatchedItemsMap, totalContext, request, exchangeRate,
                priceCardFeeItemMap, priceCardFeeCategoryMap, localCurrency, foreignCurrency);

        // 计算总体费用项的小计
        BigDecimal totalCategoryLocalTotal = totalFeeCategoryResults.stream()
                .map(FeeCategoryResult::getSubtotalLocal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalCategoryForeignTotal = totalFeeCategoryResults.stream()
                .map(FeeCategoryResult::getSubtotalForeign)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // 8. 计算最终总费用（所有item费用 + 总体费用项）
        BigDecimal finalLocalTotal = allItemsLocalTotal.add(totalCategoryLocalTotal);
        BigDecimal finalForeignTotal = allItemsForeignTotal.add(totalCategoryForeignTotal);

        // 9. 构建响应
        PriceCalculateWithItemsResponse response = PriceCalculateWithItemsResponse.builder()
                .calculationResult(PriceCalculateResponse.CalculationResult.builder()
                        .factory(priceCard.getPriceCardName())
                        .exchangeRate(exchangeRate)
                        .build())
                .itemFeeResults(itemFeeResults)
                .totalFeeCategoryResults(totalFeeCategoryResults)
                .totalFee(PriceCalculateResponse.TotalFee.builder()
                        .localTotalAmount(finalLocalTotal.setScale(10, BigDecimal.ROUND_HALF_UP))
                        .currency(localCurrency)
                        .foreignTotalAmount(finalForeignTotal.setScale(10, BigDecimal.ROUND_HALF_UP))
                        .build())
                .build();

        log.info("多商品项价卡计算完成，价卡ID: {}, 商品项数量: {}, 总费用(本币): {}, 总费用(外币): {}",
                request.getPriceCardId(), request.getItemProductInfoList().size(),
                finalLocalTotal, finalForeignTotal);

        return response;
    }

    /**
     * 构建空的多商品项响应
     */
    private PriceCalculateWithItemsResponse buildEmptyWithItemsResponse(PriceCard priceCard) {
        return PriceCalculateWithItemsResponse.builder()
                .calculationResult(PriceCalculateResponse.CalculationResult.builder()
                        .factory(priceCard != null ? priceCard.getPriceCardName() : "未知")
                        .exchangeRate(BigDecimal.ONE)
                        .build())
                .itemFeeResults(Collections.emptyList())
                .totalFeeCategoryResults(Collections.emptyList())
                .totalFee(PriceCalculateResponse.TotalFee.builder()
                        .localTotalAmount(BigDecimal.ZERO)
                        .foreignTotalAmount(BigDecimal.ZERO)
                        .build())
                .build();
    }

    /**
     * 为单个item构建计算上下文
     * 包含单个item的尺寸信息和总尺寸信息
     * 单个重量传给表达式字段名为weight，总重量传给表达式字段名为weightSku
     * 单个数量传给公式的是pcsCount，总数量传给公式的是pcsCountSku
     */
    private ItemCalculateContext buildItemCalculateContext(ItemProductInfo itemInfo, TotalSizeInfo totalSizeInfo,
                                                           PriceCalculateRequest.InboundInfo inboundInfo,
                                                           PriceCalculateRequest.ComplianceInfo complianceInfo,
                                                           PriceCalculateRequest.OutboundInfo outboundInfo,
                                                           String currentDate) {
        ItemCalculateContext.ItemCalculateContextBuilder builder = ItemCalculateContext.builder();

        // 单个item的尺寸信息（单位转换）
        BigDecimal weightInKg = convertWeight(itemInfo.getWeightSku(), itemInfo.getWeightUnit());
        BigDecimal weightBoxKg = convertWeight(itemInfo.getBoxWeight(), itemInfo.getWeightUnit());
        BigDecimal lengthInCm = convertLength(itemInfo.getLength(), itemInfo.getSizeUnit());
        BigDecimal widthInCm = convertLength(itemInfo.getWidth(), itemInfo.getSizeUnit());
        BigDecimal heightInCm = convertLength(itemInfo.getHeight(), itemInfo.getSizeUnit());

        // 计算体积和三边之和
        BigDecimal volume = itemInfo.getVolume();
        BigDecimal edgeSum = null;
        if (lengthInCm != null && widthInCm != null && heightInCm != null) {
            if (volume == null) {
                volume = lengthInCm.multiply(widthInCm).multiply(heightInCm);
            }
            edgeSum = lengthInCm.add(widthInCm).add(heightInCm);
        }

        // 设置单个item的信息（传给表达式的字段名为weight, length, width, height, volume等）
        builder.model(itemInfo.getModel())
                .weightSku(weightInKg)
                .weightUnit("kg")
                .length(lengthInCm)
                .width(widthInCm)
                .height(heightInCm)
                .sizeUnit("cm")
                .volume(volume)
                .edgeSum(edgeSum)
                .weightBox(weightBoxKg)
                .boxCountSku(itemInfo.getBoxCountSku() != null ? new BigDecimal(itemInfo.getBoxCountSku()) : null)
                .pcsCountSku(itemInfo.getQuantity() != null ? new BigDecimal(itemInfo.getQuantity()) : null);

        // 设置总尺寸信息（传给表达式的字段名为weightSku, volumeSku, pcsCountSku等）
        if (totalSizeInfo != null) {
            BigDecimal totalWeightInKg = convertWeight(totalSizeInfo.getTotalWeight(), totalSizeInfo.getWeightUnit());
            builder.weight(totalWeightInKg)
                    .volumeSku(totalSizeInfo.getTotalVolume())
                    .pcsCount(totalSizeInfo.getTotalQuantity() != null ? new BigDecimal(totalSizeInfo.getTotalQuantity()) : null);
        }

        // 设置业务信息
        builder.currentDate(currentDate);

        if (inboundInfo != null) {
            builder.inboundAttr(inboundInfo.getInboundChannels())
                    .transportMode(inboundInfo.getInternationalTransportMethods())
                    .inboundMode(inboundInfo.getInboundMethods())
                    .containerType(inboundInfo.getContainerType())
                    .shippingMethod(CollUtil.isNotEmpty(inboundInfo.getShippingMethods()) ? inboundInfo.getShippingMethods().get(0) : null)
                    .boxCount(inboundInfo.getBoxCount() != null ? new BigDecimal(inboundInfo.getBoxCount()) : null)
                    .skuKinds(inboundInfo.getSkuKinds() != null ? new BigDecimal(inboundInfo.getSkuKinds()) : null)
                    .palletCount(inboundInfo.getPalletCount() != null ? new BigDecimal(inboundInfo.getPalletCount()) : null)
                    .containerCount(inboundInfo.getContainerCount() != null ? new BigDecimal(inboundInfo.getContainerCount()) : null);
        }

        if (complianceInfo != null) {
            builder.inventoryType(complianceInfo.getInventoryTypes())
                    .chargeType(complianceInfo.getCalculationTypes());
            if (complianceInfo.getInventoryAgeType() != null && complianceInfo.getInventoryAgeType() == StorageAgeUnitEnum.DAY.getInventoryAgeType()) {
                builder.inventoryAgeDay(complianceInfo.getInventoryAge() != null ? new BigDecimal(complianceInfo.getInventoryAge()) : null);
            } else {
                builder.inventoryAgeMonth(complianceInfo.getInventoryAge() != null ? new BigDecimal(complianceInfo.getInventoryAge()) : null);
            }
        }

        if (outboundInfo != null) {
            builder.orderAttr(outboundInfo.getOrderTypes())
                    .deliveryMode(outboundInfo.getShippingMethods())
                    .selfPickupFlag(outboundInfo.getSelfPickupFlag())
                    .urgentFlag(outboundInfo.getUrgentFlag())
                    .palletType(outboundInfo.getPalletType())
                    .boxMarkCount(outboundInfo.getBoxMarkCount())
                    .palletMarkCount(outboundInfo.getPalletMarkCount() != null ? new BigDecimal(outboundInfo.getPalletMarkCount()) : null)
                    .skuTagCount(outboundInfo.getSkuTagCount() != null ? new BigDecimal(outboundInfo.getSkuTagCount()) : null)
                    .changeTagCount(outboundInfo.getChangeTagCount() != null ? new BigDecimal(outboundInfo.getChangeTagCount()) : null)
                    .asinTagCount(outboundInfo.getAsinTagCount() != null ? new BigDecimal(outboundInfo.getAsinTagCount()) : null)
                    .trnTagCount(outboundInfo.getTrnTagCount() != null ? new BigDecimal(outboundInfo.getTrnTagCount()) : null)
                    .selfPickupDays(outboundInfo.getSelfPickupDays());
        }

        return builder.build();
    }

    /**
     * 为总尺寸信息构建计算上下文
     * 总重量传给表达式字段名为weight（在总体计算时）
     * 总数量传给公式的是pcsCount（在总体计算时）
     */
    private TotalSizeCalculateContext buildTotalSizeCalculateContext(TotalSizeInfo totalSizeInfo,
                                                                      PriceCalculateRequest.InboundInfo inboundInfo,
                                                                      PriceCalculateRequest.ComplianceInfo complianceInfo,
                                                                      PriceCalculateRequest.OutboundInfo outboundInfo,
                                                                      String currentDate) {
        TotalSizeCalculateContext.TotalSizeCalculateContextBuilder builder = TotalSizeCalculateContext.builder();

        // 设置总尺寸信息
        if (totalSizeInfo != null) {
            BigDecimal totalWeightInKg = convertWeight(totalSizeInfo.getTotalWeight(), totalSizeInfo.getWeightUnit());
            builder.weight(totalWeightInKg)
                    .weightUnit("kg")
                    .volume(totalSizeInfo.getTotalVolume())
                    .pcsCount(totalSizeInfo.getTotalQuantity() != null ? new BigDecimal(totalSizeInfo.getTotalQuantity()) : null);
        }

        // 设置业务信息
        builder.currentDate(currentDate);

        if (inboundInfo != null) {
            builder.inboundAttr(inboundInfo.getInboundChannels())
                    .transportMode(inboundInfo.getInternationalTransportMethods())
                    .inboundMode(inboundInfo.getInboundMethods())
                    .containerType(inboundInfo.getContainerType())
                    .shippingMethod(CollUtil.isNotEmpty(inboundInfo.getShippingMethods()) ? inboundInfo.getShippingMethods().get(0) : null)
                    .boxCount(inboundInfo.getBoxCount() != null ? new BigDecimal(inboundInfo.getBoxCount()) : null)
                    .skuKinds(inboundInfo.getSkuKinds() != null ? new BigDecimal(inboundInfo.getSkuKinds()) : null)
                    .palletCount(inboundInfo.getPalletCount() != null ? new BigDecimal(inboundInfo.getPalletCount()) : null)
                    .containerCount(inboundInfo.getContainerCount() != null ? new BigDecimal(inboundInfo.getContainerCount()) : null);
        }

        if (complianceInfo != null) {
            builder.inventoryType(complianceInfo.getInventoryTypes())
                    .chargeType(complianceInfo.getCalculationTypes());
            if (complianceInfo.getInventoryAgeType() != null && complianceInfo.getInventoryAgeType() == StorageAgeUnitEnum.DAY.getInventoryAgeType()) {
                builder.inventoryAgeDay(complianceInfo.getInventoryAge() != null ? new BigDecimal(complianceInfo.getInventoryAge()) : null);
            } else {
                builder.inventoryAgeMonth(complianceInfo.getInventoryAge() != null ? new BigDecimal(complianceInfo.getInventoryAge()) : null);
            }
        }

        if (outboundInfo != null) {
            builder.orderAttr(outboundInfo.getOrderTypes())
                    .deliveryMode(outboundInfo.getShippingMethods())
                    .selfPickupFlag(outboundInfo.getSelfPickupFlag())
                    .urgentFlag(outboundInfo.getUrgentFlag())
                    .palletType(outboundInfo.getPalletType())
                    .boxMarkCount(outboundInfo.getBoxMarkCount())
                    .palletCount(outboundInfo.getPalletCount() != null ? new BigDecimal(outboundInfo.getPalletCount()) : null)
                    .boxCount(outboundInfo.getBoxCount() != null ? new BigDecimal(outboundInfo.getBoxCount()) : null)
                    .skuKinds(outboundInfo.getSkuKinds() != null ? new BigDecimal(outboundInfo.getSkuKinds()) : null)
                    .palletMarkCount(outboundInfo.getPalletMarkCount() != null ? new BigDecimal(outboundInfo.getPalletMarkCount()) : null)
                    .skuTagCount(outboundInfo.getSkuTagCount() != null ? new BigDecimal(outboundInfo.getSkuTagCount()) : null)
                    .changeTagCount(outboundInfo.getChangeTagCount() != null ? new BigDecimal(outboundInfo.getChangeTagCount()) : null)
                    .asinTagCount(outboundInfo.getAsinTagCount() != null ? new BigDecimal(outboundInfo.getAsinTagCount()) : null)
                    .trnTagCount(outboundInfo.getTrnTagCount() != null ? new BigDecimal(outboundInfo.getTrnTagCount()) : null)
                    .selfPickupDays(outboundInfo.getSelfPickupDays());
        }

        return builder.build();
    }

    /**
     * 重量单位转换为千克
     */
    private BigDecimal convertWeight(BigDecimal weight, String weightUnit) {
        if (weight == null || StringUtils.isBlank(weightUnit)) {
            return weight;
        }
        try {
            double convertedWeight = weightConverter.convert(weight.doubleValue(), weightUnit);
            return BigDecimal.valueOf(convertedWeight);
        } catch (Exception e) {
            log.warn("重量单位转换失败: {} {}, 使用原值", weight, weightUnit, e);
            return weight;
        }
    }

    /**
     * 长度单位转换为厘米
     */
    private BigDecimal convertLength(BigDecimal length, String sizeUnit) {
        if (length == null || StringUtils.isBlank(sizeUnit)) {
            return length;
        }
        try {
            return BigDecimal.valueOf(lengthConverter.convert(length.doubleValue(), sizeUnit));
        } catch (Exception e) {
            log.warn("长度单位转换失败: {} {}, 使用原值", length, sizeUnit, e);
            return length;
        }
    }

    /**
     * 构建临时的PriceCalculateRequest用于筛选条件
     */
    private PriceCalculateRequest buildTempPriceCalculateRequest(PriceCalculateWithItemsRequest request, ItemProductInfo itemInfo) {
        PriceCalculateRequest tempRequest = new PriceCalculateRequest();
        tempRequest.setPriceCardId(request.getPriceCardId());

        // 构建商品信息
        PriceCalculateRequest.ProductInfo productInfo = new PriceCalculateRequest.ProductInfo();
        productInfo.setModel(itemInfo.getModel());
        productInfo.setWeight(itemInfo.getWeightSku());
        productInfo.setWeightUnit(itemInfo.getWeightUnit());
        productInfo.setLength(itemInfo.getLength());
        productInfo.setWidth(itemInfo.getWidth());
        productInfo.setHeight(itemInfo.getHeight());
        productInfo.setSizeUnit(itemInfo.getSizeUnit());
        tempRequest.setProductInfo(productInfo);

        tempRequest.setInboundInfo(request.getInboundInfo());
        tempRequest.setComplianceInfo(request.getComplianceInfo());
        tempRequest.setOutboundInfo(request.getOutboundInfo());

        return tempRequest;
    }

    /**
     * 构建临时的PriceCalculateRequest用于总尺寸筛选条件
     */
    private PriceCalculateRequest buildTempPriceCalculateRequestForTotal(PriceCalculateWithItemsRequest request) {
        PriceCalculateRequest tempRequest = new PriceCalculateRequest();
        tempRequest.setPriceCardId(request.getPriceCardId());

        // 使用总尺寸信息构建商品信息
        PriceCalculateRequest.ProductInfo productInfo = new PriceCalculateRequest.ProductInfo();
        if (request.getTotalSizeInfo() != null) {
            productInfo.setWeight(request.getTotalSizeInfo().getTotalWeight());
            productInfo.setWeightUnit(request.getTotalSizeInfo().getWeightUnit());
        }
        tempRequest.setProductInfo(productInfo);

        tempRequest.setInboundInfo(request.getInboundInfo());
        tempRequest.setComplianceInfo(request.getComplianceInfo());
        tempRequest.setOutboundInfo(request.getOutboundInfo());

        return tempRequest;
    }

    /**
     * 使用单个item上下文进行表达式匹配
     */
    private List<WarehousePriceCardItem> matchByExpressionsWithItemContext(
            List<WarehousePriceCardItem> items, ItemCalculateContext context, String feeCategory) {

        List<WarehousePriceCardItem> matchedItems = new ArrayList<>();

        for (WarehousePriceCardItem item : items) {
            List<PriceCardItemExpression> expressions = priceCardItemExpressionService.lambdaQuery()
                    .eq(PriceCardItemExpression::getCardItemId, item.getId())
                    .eq(PriceCardItemExpression::getCardType, "warehouse")
                    .list();
            if (!item.getBillingUnit1().contains("(SKU)")) {
                log.debug("费用项 {} 未按单计费，默认不匹配", item.getId());
                continue;
            }
            if (CollectionUtils.isEmpty(expressions)) {
                log.debug("费用项 {} 没有条件表达式，默认匹配", item.getId());
                matchedItems.add(item);
                continue;
            }



            boolean allMatch = true;
            for (PriceCardItemExpression expression : expressions) {
                String expressionText = expression.getConditionExpressionText();

                if (StringUtils.isBlank(expressionText)) {
                    continue;
                }

                try {
                    Boolean result = QlExpressUtil.evaluateExpression(expressionText, context);

                    if (!Boolean.TRUE.equals(result)) {
                        log.debug("费用项 {} 的表达式 {} 不匹配", item.getId(), expressionText);
                        allMatch = false;
                        break;
                    }
                } catch (Exception e) {
                    log.error("表达式评估失败，费用项ID: {}, 表达式: {}", item.getId(), expressionText, e);
                    allMatch = false;
                    break;
                }
            }

            if (allMatch) {
                log.debug("费用项 {} 所有表达式匹配成功", item.getId());
                matchedItems.add(item);
            }
        }

        return matchedItems;
    }

    /**
     * 使用总尺寸上下文进行表达式匹配
     */
    private List<WarehousePriceCardItem> matchByExpressionsWithTotalContext(
            List<WarehousePriceCardItem> items, TotalSizeCalculateContext context, String feeCategory) {

        List<WarehousePriceCardItem> matchedItems = new ArrayList<>();

        for (WarehousePriceCardItem item : items) {
            List<PriceCardItemExpression> expressions = priceCardItemExpressionService.lambdaQuery()
                    .eq(PriceCardItemExpression::getCardItemId, item.getId())
                    .eq(PriceCardItemExpression::getCardType, "warehouse")
                    .list();
            if (item.getBillingUnit1().contains("(SKU)")) {
                log.debug("费用项 {} 按单计费，总费用默认不匹配", item.getId());
                continue;
            }
            if (CollectionUtils.isEmpty(expressions)) {
                log.debug("费用项 {} 没有条件表达式，默认匹配", item.getId());
                matchedItems.add(item);
                continue;
            }



            boolean allMatch = true;
            for (PriceCardItemExpression expression : expressions) {
                String expressionText = expression.getConditionExpressionText();

                if (StringUtils.isBlank(expressionText)) {
                    continue;
                }

                try {
                    Boolean result = QlExpressUtil.evaluateExpression(expressionText, context);

                    if (!Boolean.TRUE.equals(result)) {
                        log.debug("费用项 {} 的表达式 {} 不匹配", item.getId(), expressionText);
                        allMatch = false;
                        break;
                    }
                } catch (Exception e) {
                    log.error("表达式评估失败，费用项ID: {}, 表达式: {}", item.getId(), expressionText, e);
                    allMatch = false;
                    break;
                }
            }

            if (allMatch) {
                log.debug("费用项 {} 所有表达式匹配成功", item.getId());
                matchedItems.add(item);
            }
        }

        return matchedItems;
    }

    /**
     * 使用item上下文构建费项分类结果
     */
    private List<FeeCategoryResult> buildFeeCategoryResultsWithItemContext(
            Map<String, List<WarehousePriceCardItem>> matchedItemsMap,
            ItemCalculateContext context,
            PriceCalculateWithItemsRequest request,
            BigDecimal exchangeRate,
            Map<String, String> priceCardFeeItemMap,
            Map<String, String> priceCardFeeCategoryMap,
            String localCurrency,
            String foreignCurrency) {

        List<FeeCategoryResult> results = new ArrayList<>();

        for (Map.Entry<String, List<WarehousePriceCardItem>> entry : matchedItemsMap.entrySet()) {
            String feeCategory = entry.getKey();
            List<WarehousePriceCardItem> items = entry.getValue();
            String feeCategoryName = MapUtils.getKeyByValue(priceCardFeeCategoryMap, feeCategory);

            boolean isDailyCost = isDailyCostCalculationForItems(request, feeCategory);

            // 按费用项分组
            Map<String, List<WarehousePriceCardItem>> feeItemMap = items.stream()
                    .collect(Collectors.groupingBy(item ->
                            StringUtils.defaultIfBlank(item.getFeeItem(), "未知费用项")));

            List<FeeItemResult> feeItemResults = new ArrayList<>();
            BigDecimal categorySubtotalLocal = BigDecimal.ZERO;
            BigDecimal categorySubtotalForeign = BigDecimal.ZERO;

            for (Map.Entry<String, List<WarehousePriceCardItem>> feeItemEntry : feeItemMap.entrySet()) {
                String feeItem = feeItemEntry.getKey();
                List<WarehousePriceCardItem> feeItemList = feeItemEntry.getValue();
                String feeItemName = MapUtils.getKeyByValue(priceCardFeeItemMap, feeItem);

                BigDecimal itemTotalLocal = feeItemList.stream()
                        .map(item -> {
                            BigDecimal calculateAmount = calculateItemAmountWithContext(item, context, isDailyCost);
                            if (Objects.nonNull(item.getMaxCharge())) {
                                return calculateAmount.compareTo(item.getMaxCharge()) > 0 ? item.getMaxCharge() : calculateAmount;
                            } else {
                                return calculateAmount;
                            }
                        })
                        .reduce(BigDecimal.ZERO, BigDecimal::add);

                BigDecimal itemTotalForeign = convertToForeignCurrency(itemTotalLocal, exchangeRate);
                WarehousePriceCardItem warehousePriceCardItem = feeItemList.get(0);
                categorySubtotalLocal = categorySubtotalLocal.add(itemTotalLocal);
                categorySubtotalForeign = categorySubtotalForeign.add(itemTotalForeign);
                BigDecimal unitPrice = warehousePriceCardItem.getChargedAmount1();
                if(warehousePriceCardItem.getBillingUnit1().contains("/PCS(SKU)")) {
                    unitPrice = itemTotalLocal.divide(context.getPcsCountSku(), 10, BigDecimal.ROUND_HALF_UP);
                }
                FeeItemResult feeItemResult = FeeItemResult.builder()
                        .feeItem(feeItemName)
                        .unitPrice(unitPrice)
                        .amountLocal(itemTotalLocal.setScale(10, BigDecimal.ROUND_HALF_UP))
                        .amountForeign(itemTotalForeign.setScale(10, BigDecimal.ROUND_HALF_UP))
                        .currencyLocal(localCurrency)
                        .currencyForeign(foreignCurrency)
                        .build();

                feeItemResults.add(feeItemResult);
            }

            FeeCategoryResult categoryResult = FeeCategoryResult.builder()
                    .feeCategory(feeCategoryName)
                    .feeItems(feeItemResults)
                    .subtotalLocal(categorySubtotalLocal.setScale(10, BigDecimal.ROUND_HALF_UP))
                    .subtotalForeign(categorySubtotalForeign.setScale(10, BigDecimal.ROUND_HALF_UP))
                    .build();

            // 根据请求中的信息类型决定是否添加该分类
            if (Objects.nonNull(request.getInboundInfo()) && Objects.equals(FeeCategoryEnum.INBOUND.getCode(), feeCategory)) {
                results.add(categoryResult);
            } else if (Objects.nonNull(request.getOutboundInfo()) && Objects.equals(FeeCategoryEnum.OUTBOUND.getCode(), feeCategory)) {
                results.add(categoryResult);
            } else if (Objects.nonNull(request.getComplianceInfo()) && Objects.equals(FeeCategoryEnum.STORAGE.getCode(), feeCategory)) {
                results.add(categoryResult);
            }
        }

        return results;
    }

    /**
     * 使用总尺寸上下文构建费项分类结果
     */
    private List<FeeCategoryResult> buildFeeCategoryResultsWithTotalContext(
            Map<String, List<WarehousePriceCardItem>> matchedItemsMap,
            TotalSizeCalculateContext context,
            PriceCalculateWithItemsRequest request,
            BigDecimal exchangeRate,
            Map<String, String> priceCardFeeItemMap,
            Map<String, String> priceCardFeeCategoryMap,
            String localCurrency,
            String foreignCurrency) {

        List<FeeCategoryResult> results = new ArrayList<>();

        for (Map.Entry<String, List<WarehousePriceCardItem>> entry : matchedItemsMap.entrySet()) {
            String feeCategory = entry.getKey();
            List<WarehousePriceCardItem> items = entry.getValue();
            String feeCategoryName = MapUtils.getKeyByValue(priceCardFeeCategoryMap, feeCategory);

            boolean isDailyCost = isDailyCostCalculationForItems(request, feeCategory);

            // 按费用项分组
            Map<String, List<WarehousePriceCardItem>> feeItemMap = items.stream()
                    .collect(Collectors.groupingBy(item ->
                            StringUtils.defaultIfBlank(item.getFeeItem(), "未知费用项")));

            List<FeeItemResult> feeItemResults = new ArrayList<>();
            BigDecimal categorySubtotalLocal = BigDecimal.ZERO;
            BigDecimal categorySubtotalForeign = BigDecimal.ZERO;

            for (Map.Entry<String, List<WarehousePriceCardItem>> feeItemEntry : feeItemMap.entrySet()) {
                String feeItem = feeItemEntry.getKey();
                List<WarehousePriceCardItem> feeItemList = feeItemEntry.getValue();
                String feeItemName = MapUtils.getKeyByValue(priceCardFeeItemMap, feeItem);

                BigDecimal itemTotalLocal = feeItemList.stream()
                        .map(item -> {
                            BigDecimal calculateAmount = calculateItemAmountWithTotalContext(item, context, isDailyCost);
                            if (Objects.nonNull(item.getMaxCharge())) {
                                return calculateAmount.compareTo(item.getMaxCharge()) > 0 ? item.getMaxCharge() : calculateAmount;
                            } else {
                                return calculateAmount;
                            }
                        })
                        .reduce(BigDecimal.ZERO, BigDecimal::add);

                BigDecimal itemTotalForeign = convertToForeignCurrency(itemTotalLocal, exchangeRate);

                categorySubtotalLocal = categorySubtotalLocal.add(itemTotalLocal);
                categorySubtotalForeign = categorySubtotalForeign.add(itemTotalForeign);
                BigDecimal unitPrice = feeItemList.get(0).getChargedAmount1();
                if (Objects.nonNull(feeItemList.get(0).getChargedAmount2())) {
                    unitPrice = unitPrice.add(feeItemList.get(0).getChargedAmount2());
                }
                FeeItemResult feeItemResult = FeeItemResult.builder()
                        .feeItem(feeItemName)
                        .unitPrice(unitPrice)
                        .amountLocal(itemTotalLocal.setScale(10, BigDecimal.ROUND_HALF_UP))
                        .amountForeign(itemTotalForeign.setScale(10, BigDecimal.ROUND_HALF_UP))
                        .currencyLocal(localCurrency)
                        .currencyForeign(foreignCurrency)
                        .build();

                feeItemResults.add(feeItemResult);
            }

            FeeCategoryResult categoryResult = FeeCategoryResult.builder()
                    .feeCategory(feeCategoryName)
                    .feeItems(feeItemResults)
                    .subtotalLocal(categorySubtotalLocal.setScale(10, BigDecimal.ROUND_HALF_UP))
                    .subtotalForeign(categorySubtotalForeign.setScale(10, BigDecimal.ROUND_HALF_UP))
                    .build();

            // 根据请求中的信息类型决定是否添加该分类
            if (Objects.nonNull(request.getInboundInfo()) && Objects.equals(FeeCategoryEnum.INBOUND.getCode(), feeCategory)) {
                results.add(categoryResult);
            } else if (Objects.nonNull(request.getOutboundInfo()) && Objects.equals(FeeCategoryEnum.OUTBOUND.getCode(), feeCategory)) {
                results.add(categoryResult);
            } else if (Objects.nonNull(request.getComplianceInfo()) && Objects.equals(FeeCategoryEnum.STORAGE.getCode(), feeCategory)) {
                results.add(categoryResult);
            }
        }

        return results;
    }

    /**
     * 判断是否是单日库存费计算（用于多商品项）
     */
    private boolean isDailyCostCalculationForItems(PriceCalculateWithItemsRequest request, String feeCategory) {
        if (request == null || request.getComplianceInfo() == null) {
            return false;
        }
        String calculationType = request.getComplianceInfo().getCalculationTypes();
        return ("2".equals(calculationType) || "单日库存费".equals(calculationType))
                && Objects.equals(feeCategory, FeeCategoryEnum.STORAGE.getCode());
    }

    /**
     * 使用item上下文计算费用项金额
     */
    private BigDecimal calculateItemAmountWithContext(WarehousePriceCardItem item, ItemCalculateContext context, boolean isDailyCost) {
        if (isDailyCost) {
            String dynamicFormula = generateDailyCostFormulaForItemContext(item, context);
            if (StringUtils.isNotBlank(dynamicFormula)) {
                try {
                    log.info("单日库存费动态生成公式 - 费用项ID: {}, 单位: {}, 公式: {}",
                            item.getId(), item.getBillingUnit1(), dynamicFormula);
                    return QlExpressUtil.evaluateNumberExpression(dynamicFormula, context);
                } catch (Exception e) {
                    log.error("单日库存费动态公式执行失败，费用项ID: {}, 公式: {}", item.getId(), dynamicFormula, e);
                }
            }
        }

        if (StringUtils.isNotBlank(item.getCalculationFormula())) {
            try {
                return QlExpressUtil.evaluateNumberExpression(item.getCalculationFormula(), context);
            } catch (Exception e) {
                log.error("计算公式执行失败，费用项ID: {}, 公式: {}", item.getId(), item.getCalculationFormula(), e);
            }
        }

        if (item.getChargedAmount1() != null) {
            return item.getChargedAmount1();
        }

        return BigDecimal.ZERO;
    }

    /**
     * 使用总尺寸上下文计算费用项金额
     */
    private BigDecimal calculateItemAmountWithTotalContext(WarehousePriceCardItem item, TotalSizeCalculateContext context, boolean isDailyCost) {
        if (isDailyCost) {
            String dynamicFormula = generateDailyCostFormulaForTotalContext(item, context);
            if (StringUtils.isNotBlank(dynamicFormula)) {
                try {
                    log.info("单日库存费动态生成公式 - 费用项ID: {}, 单位: {}, 公式: {}",
                            item.getId(), item.getBillingUnit1(), dynamicFormula);
                    return QlExpressUtil.evaluateNumberExpression(dynamicFormula, context);
                } catch (Exception e) {
                    log.error("单日库存费动态公式执行失败，费用项ID: {}, 公式: {}", item.getId(), dynamicFormula, e);
                }
            }
        }

        if (StringUtils.isNotBlank(item.getCalculationFormula())) {
            try {
                return QlExpressUtil.evaluateNumberExpression(item.getCalculationFormula(), context);
            } catch (Exception e) {
                log.error("计算公式执行失败，费用项ID: {}, 公式: {}", item.getId(), item.getCalculationFormula(), e);
            }
        }

        if (item.getChargedAmount1() != null) {
            return item.getChargedAmount1();
        }

        return BigDecimal.ZERO;
    }

    /**
     * 为item上下文生成单日库存费公式
     */
    private String generateDailyCostFormulaForItemContext(WarehousePriceCardItem item, ItemCalculateContext context) {
        String unit = item.getBillingUnit1();
        BigDecimal price = item.getChargedAmount1();

        if (price == null || StringUtils.isBlank(unit)) {
            return null;
        }

        String formula = null;

        if (unit.contains("/m³·天") || unit.contains("/m³·月") || unit.contains("/立方米·月") || unit.contains("/立方米·天")) {
            formula = String.format("(volume / 1000000) * pcsCount * %s", price);
        } else if (unit.contains("/cm³·天") || unit.contains("/cm³·月") || unit.contains("/立方厘米·月") || unit.contains("/立方厘米·天")) {
            formula = String.format("volume * pcsCount * %s", price);
        } else if (unit.contains("/dm³·天") || unit.contains("/dm³·月") || unit.contains("/立方分米·月") || unit.contains("/立方分米·天")) {
            formula = String.format("(volume / 1000) * pcsCount * %s", price);
        } else if (unit.contains("/inch³·天") || unit.contains("/inch³·月") || unit.contains("/立方英尺·月") || unit.contains("/立方英尺·天")) {
            formula = String.format("(volume / 28316.8466) * pcsCount * %s", price);
        } else if (unit.contains("/托·天") || unit.contains("/托·月")) {
            formula = String.format("palletCount * %s", price);
        }

        return formula;
    }

    /**
     * 为总尺寸上下文生成单日库存费公式
     */
    private String generateDailyCostFormulaForTotalContext(WarehousePriceCardItem item, TotalSizeCalculateContext context) {
        String unit = item.getBillingUnit1();
        BigDecimal price = item.getChargedAmount1();

        if (price == null || StringUtils.isBlank(unit)) {
            return null;
        }

        String formula = null;

        if (unit.contains("/m³·天") || unit.contains("/m³·月") || unit.contains("/立方米·月") || unit.contains("/立方米·天")) {
            formula = String.format("(volume / 1000000) * pcsCount * %s", price);
        } else if (unit.contains("/cm³·天") || unit.contains("/cm³·月") || unit.contains("/立方厘米·月") || unit.contains("/立方厘米·天")) {
            formula = String.format("volume * pcsCount * %s", price);
        } else if (unit.contains("/dm³·天") || unit.contains("/dm³·月") || unit.contains("/立方分米·月") || unit.contains("/立方分米·天")) {
            formula = String.format("(volume / 1000) * pcsCount * %s", price);
        } else if (unit.contains("/inch³·天") || unit.contains("/inch³·月") || unit.contains("/立方英尺·月") || unit.contains("/立方英尺·天")) {
            formula = String.format("(volume / 28316.8466) * pcsCount * %s", price);
        } else if (unit.contains("/托·天") || unit.contains("/托·月")) {
            formula = String.format("palletCount * %s", price);
        }

        return formula;
    }

    @Override
    public List<ModelInfoDTO> queryModel(String model) {
        return baseMapper.queryModelList(model);
    }

    @Override
    public List<PriceCard> getListById(Collection<Long> id) {
        return baseMapper.selectByIds(id);
    }

    @Override
    public List<PriceCard> getListByVersion(Collection<String> cardVersion) {
        return baseMapper.selectList(new LambdaQueryWrapper<PriceCard>().in(PriceCard::getCardVersion, cardVersion)
            .eq(PriceCard::getStatus, 0).eq(PriceCard::getIsDeleted, 0));
    }

    /**
     * 构建商品信息（共有字段）
     * 进行单位转换：长宽高转为厘米，重量转为千克
     */
    private void buildProductInfo(PriceCalculateRequest.ProductInfo productInfo,
                                   Object builder) {
        if (productInfo == null) {
            return;
        }

        // 1. 单位转换：将重量转换为千克（kg）
        BigDecimal weightInKg = null;
        if (productInfo.getWeight() != null && StringUtils.isNotBlank(productInfo.getWeightUnit())) {
            try {
                double convertedWeight = weightConverter.convert(
                    productInfo.getWeight().doubleValue(),
                    productInfo.getWeightUnit()
                );
                weightInKg = BigDecimal.valueOf(convertedWeight);
                log.debug("重量单位转换: {} {} -> {} kg",
                    productInfo.getWeight(), productInfo.getWeightUnit(), weightInKg);
            } catch (Exception e) {
                log.warn("重量单位转换失败: {} {}, 使用原值",
                    productInfo.getWeight(), productInfo.getWeightUnit(), e);
                weightInKg = productInfo.getWeight();
            }
        }
        BigDecimal[] sizeList = {
                productInfo.getLength(),
                productInfo.getWidth(),
                productInfo.getHeight()
        };
        Arrays.sort(sizeList, Comparator.reverseOrder());

        // 2. 单位转换：将长宽高转换为厘米（cm）
        BigDecimal lengthInCm = null;
        BigDecimal widthInCm = null;
        BigDecimal heightInCm = null;

        if (StringUtils.isNotBlank(productInfo.getSizeUnit())) {
            try {
                if (productInfo.getLength() != null) {
                    lengthInCm = BigDecimal.valueOf(
                        lengthConverter.convert(sizeList[0].doubleValue(), productInfo.getSizeUnit())
                    );
                }
                if (productInfo.getWidth() != null) {
                    widthInCm = BigDecimal.valueOf(
                        lengthConverter.convert(sizeList[1].doubleValue(), productInfo.getSizeUnit())
                    );
                }
                if (productInfo.getHeight() != null) {
                    heightInCm = BigDecimal.valueOf(
                        lengthConverter.convert(sizeList[2].doubleValue(), productInfo.getSizeUnit())
                    );
                }
                log.debug("长度单位转换: 长{}{}->{}cm, 宽{}{}->{}cm, 高{}{}->{}cm",
                    productInfo.getLength(), productInfo.getSizeUnit(), lengthInCm,
                    productInfo.getWidth(), productInfo.getSizeUnit(), widthInCm,
                    productInfo.getHeight(), productInfo.getSizeUnit(), heightInCm);
            } catch (Exception e) {
                log.warn("长度单位转换失败，使用原值", e);
                lengthInCm = productInfo.getLength();
                widthInCm = productInfo.getWidth();
                heightInCm = productInfo.getHeight();
            }
        } else {
            // 如果没有提供单位，直接使用原值
            lengthInCm = productInfo.getLength();
            widthInCm = productInfo.getWidth();
            heightInCm = productInfo.getHeight();
        }

        // 3. 计算体积（长*宽*高，单位：立方厘米）
        BigDecimal volume = null;
        BigDecimal edgeSum = null;
        if (lengthInCm != null && widthInCm != null && heightInCm != null) {
            volume = lengthInCm.multiply(widthInCm).multiply(heightInCm);
            edgeSum = lengthInCm.add(widthInCm).add(heightInCm);
            log.debug("计算体积: {}cm³, 三边之和: {}cm", volume, edgeSum);
        }

        // 4. 设置转换后的标准单位值到builder
        String standardWeightUnit = "kg";  // 标准重量单位：千克
        String standardSizeUnit = "cm";    // 标准长度单位：厘米

        // 根据builder类型设置值
        if (builder instanceof InboundCalculateContext.InboundCalculateContextBuilder) {
            InboundCalculateContext.InboundCalculateContextBuilder b =
                (InboundCalculateContext.InboundCalculateContextBuilder) builder;
            b.model(productInfo.getModel())
             .weight(weightInKg)
             .weightUnit(standardWeightUnit)
             .length(lengthInCm)
             .width(widthInCm)
             .height(heightInCm)
             .sizeUnit(standardSizeUnit)
             .volume(volume)
             .edgeSum(edgeSum);
        } else if (builder instanceof StorageRentCalculateContext.StorageRentCalculateContextBuilder) {
            StorageRentCalculateContext.StorageRentCalculateContextBuilder b =
                (StorageRentCalculateContext.StorageRentCalculateContextBuilder) builder;
            b.model(productInfo.getModel())
             .weight(weightInKg)
             .weightUnit(standardWeightUnit)
             .length(lengthInCm)
             .width(widthInCm)
             .height(heightInCm)
             .sizeUnit(standardSizeUnit)
             .volume(volume)
             .edgeSum(edgeSum);
        } else if (builder instanceof OutboundCalculateContext.OutboundCalculateContextBuilder) {
            OutboundCalculateContext.OutboundCalculateContextBuilder b =
                (OutboundCalculateContext.OutboundCalculateContextBuilder) builder;
            b.model(productInfo.getModel())
             .weight(weightInKg)
             .weightUnit(standardWeightUnit)
             .length(lengthInCm)
             .width(widthInCm)
             .height(heightInCm)
             .sizeUnit(standardSizeUnit)
             .volume(volume)
             .edgeSum(edgeSum);
        }
    }

    /**
     * 从缓存获取价卡，缓存未命中时从数据库查询并缓存
     */
    private PriceCard getPriceCardByIdWithCache(Long priceCardId) {
        String cacheKey = CACHE_KEY_PREFIX_PRICE_CARD + priceCardId;
        try {
            PriceCard cached = (PriceCard) redisUtil.get(cacheKey);
            if (cached != null) {
                if (log.isDebugEnabled()) {
                    log.debug("从Redis缓存获取到价卡，ID: {}", priceCardId);
                }
                return cached;
            }
        } catch (Exception e) {
            log.warn("从Redis缓存获取价卡失败，ID: {}, error: {}", priceCardId, e.getMessage());
        }

        // 缓存未命中，从数据库查询
        PriceCard priceCard = this.getById(priceCardId);

        // 存入Redis缓存（包括null值，避免缓存穿透）
        try {
            int expireSeconds = priceCard != null ? CACHE_EXPIRE_SECONDS : CACHE_NULL_EXPIRE_SECONDS;
            redisUtil.set(cacheKey, priceCard, expireSeconds);
            if (log.isDebugEnabled()) {
                log.debug("价卡已存入Redis缓存，ID: {}, found: {}", priceCardId, priceCard != null);
            }
        } catch (Exception e) {
            log.warn("存储价卡到Redis缓存失败，ID: {}, error: {}", priceCardId, e.getMessage());
        }

        return priceCard;
    }

    /**
     * 从缓存获取价卡（通过仓库编码），缓存未命中时从数据库查询并缓存
     */
    private PriceCard getPriceCardByWarehouseCodeWithCache(String warehouseCode) {
        String cacheKey = CACHE_KEY_PREFIX_PRICE_CARD_WAREHOUSE + warehouseCode;
        try {
            PriceCard cached = (PriceCard) redisUtil.get(cacheKey);
            if (cached != null) {
                if (log.isDebugEnabled()) {
                    log.debug("从Redis缓存获取到价卡，warehouseCode: {}", warehouseCode);
                }
                return cached;
            }
        } catch (Exception e) {
            log.warn("从Redis缓存获取价卡失败，warehouseCode: {}, error: {}", warehouseCode, e.getMessage());
        }

        // 缓存未命中，从数据库查询
        PriceCard priceCard = priceCardMapper.queryTocPriceCardByWarehouseCode(warehouseCode);

        // 存入Redis缓存（包括null值，避免缓存穿透）
        try {
            int expireSeconds = priceCard != null ? CACHE_EXPIRE_SECONDS : CACHE_NULL_EXPIRE_SECONDS;
            redisUtil.set(cacheKey, priceCard, expireSeconds);
            if (log.isDebugEnabled()) {
                log.debug("价卡已存入Redis缓存，warehouseCode: {}, found: {}", warehouseCode, priceCard != null);
            }
        } catch (Exception e) {
            log.warn("存储价卡到Redis缓存失败，warehouseCode: {}, error: {}", warehouseCode, e.getMessage());
        }

        return priceCard;
    }

    /**
     * 从缓存获取价卡费用项明细列表，缓存未命中时从数据库查询并缓存
     */
    @SuppressWarnings("unchecked")
    private List<WarehousePriceCardItem> getPriceCardItemsWithCache(Long priceCardId) {
        String cacheKey = CACHE_KEY_PREFIX_PRICE_CARD_ITEMS + priceCardId;
        try {
            List<WarehousePriceCardItem> cached = (List<WarehousePriceCardItem>) redisUtil.get(cacheKey);
            if (cached != null && !cached.isEmpty()) {
                if (log.isDebugEnabled()) {
                    log.debug("从Redis缓存获取到价卡费用项明细列表，价卡ID: {}, 数量: {}", priceCardId, cached.size());
                }
                return cached;
            }
        } catch (Exception e) {
            log.warn("从Redis缓存获取价卡费用项明细列表失败，价卡ID: {}, error: {}", priceCardId, e.getMessage());
        }

        // 缓存未命中，从数据库查询
        List<WarehousePriceCardItem> allItems = warehousePriceCardItemService.lambdaQuery()
                .eq(WarehousePriceCardItem::getPriceCardId, priceCardId)
                .list();

        // 存入Redis缓存
        try {
            int expireSeconds = !CollectionUtils.isEmpty(allItems) ? CACHE_EXPIRE_SECONDS : CACHE_NULL_EXPIRE_SECONDS;
            redisUtil.set(cacheKey, allItems, expireSeconds);
            if (log.isDebugEnabled()) {
                log.debug("价卡费用项明细列表已存入Redis缓存，价卡ID: {}, 数量: {}", priceCardId, 
                        allItems != null ? allItems.size() : 0);
            }
        } catch (Exception e) {
            log.warn("存储价卡费用项明细列表到Redis缓存失败，价卡ID: {}, error: {}", priceCardId, e.getMessage());
        }

        return allItems;
    }

    /**
     * 从缓存获取价卡表达式Map，缓存未命中时从数据库查询并缓存
     */
    @SuppressWarnings("unchecked")
    private Map<Long, List<PriceCardItemExpression>> getPriceCardExpressionsWithCache(Long priceCardId, List<Long> itemIds) {
        String cacheKey = CACHE_KEY_PREFIX_PRICE_CARD_EXPRESSIONS + priceCardId;
        try {
            List<PriceCardItemExpression> cached = (List<PriceCardItemExpression>) redisUtil.get(cacheKey);
            if (cached != null && !cached.isEmpty()) {
                if (log.isDebugEnabled()) {
                    log.debug("从Redis缓存获取到价卡表达式Map，价卡ID: {}, 表达式项数: {}", priceCardId, cached.size());
                }
                return cached.stream().collect(Collectors.groupingBy(PriceCardItemExpression::getCardItemId));
            }
        } catch (Exception e) {
            log.warn("从Redis缓存获取价卡表达式Map失败，价卡ID: {}, error: {}", priceCardId, e.getMessage());
        }

        // 缓存未命中，从数据库查询
        List<PriceCardItemExpression> expressions = new ArrayList<>();
        if (!CollectionUtils.isEmpty(itemIds)) {
            expressions = priceCardItemExpressionService.lambdaQuery()
                    .in(PriceCardItemExpression::getCardItemId, itemIds)
                    .eq(PriceCardItemExpression::getCardType, PriceCardTypeEnum.WAREHOUSE.getCode())
                    .list();
        }

        // 存入Redis缓存
        try {
            int expireSeconds = !expressions.isEmpty() ? CACHE_EXPIRE_SECONDS : CACHE_NULL_EXPIRE_SECONDS;
            redisUtil.set(cacheKey, expressions, expireSeconds);
            if (log.isDebugEnabled()) {
                log.debug("价卡表达式Map已存入Redis缓存，价卡ID: {}, 表达式项数: {}", priceCardId, expressions.size());
            }
        } catch (Exception e) {
            log.warn("存储价卡表达式Map到Redis缓存失败，价卡ID: {}, error: {}", priceCardId, e.getMessage());
        }

        return expressions.stream().collect(Collectors.groupingBy(PriceCardItemExpression::getCardItemId));
    }

    /**
     * 将请求参数转换为入库费用计算上下文
     */
    private InboundCalculateContext convertToInboundContext(PriceCalculateRequest request, String currentDate) {
        InboundCalculateContext.InboundCalculateContextBuilder builder = InboundCalculateContext.builder();

        // 商品信息（共有字段）
        buildProductInfo(request.getProductInfo(), builder);
        // 入库特有字段
        if (request.getInboundInfo() != null) {
            PriceCalculateRequest.InboundInfo inboundInfo = request.getInboundInfo();
            builder.inboundAttr(inboundInfo.getInboundChannels())
                   .transportMode(inboundInfo.getInternationalTransportMethods())
                   .inboundMode(inboundInfo.getInboundMethods())
                   .containerType(inboundInfo.getContainerType())
                   .shippingMethod(CollUtil.isNotEmpty(inboundInfo.getShippingMethods()) ? inboundInfo.getShippingMethods().get(0) : null)
                   .currentDate(currentDate)
                   .boxCount(Objects.nonNull(inboundInfo.getBoxCount()) ? new BigDecimal(inboundInfo.getBoxCount()) : null)
                   .skuKinds(Objects.nonNull(inboundInfo.getSkuKinds()) ? new BigDecimal(inboundInfo.getSkuKinds()) : null)
                   .palletCount(Objects.nonNull(inboundInfo.getPalletCount()) ? new BigDecimal(inboundInfo.getPalletCount()) : null)
                   .pcsCount(Objects.nonNull(inboundInfo.getPcsCount()) ? new BigDecimal(inboundInfo.getPcsCount()) : null)
                   .containerCount(Objects.nonNull(inboundInfo.getContainerCount()) ? new BigDecimal(inboundInfo.getContainerCount()) : null);
        }

        return builder.build();
    }

    /**
     * 将请求参数转换为仓租费用计算上下文
     */
    private StorageRentCalculateContext convertToStorageRentContext(PriceCalculateRequest request, String currentDate) {
        StorageRentCalculateContext.StorageRentCalculateContextBuilder builder =
            StorageRentCalculateContext.builder();

        // 商品信息（共有字段）
        buildProductInfo(request.getProductInfo(), builder);
        // 仓租特有字段
        if (request.getComplianceInfo() != null) {
            PriceCalculateRequest.ComplianceInfo complianceInfo = request.getComplianceInfo();
            builder.inboundAttr(complianceInfo.getInboundPassTypes())
                   .inventoryType(complianceInfo.getInventoryTypes())
                   .chargeType(complianceInfo.getCalculationTypes())
                   .currentDate(currentDate);
            if (complianceInfo.getInventoryAgeType() == StorageAgeUnitEnum.DAY.getInventoryAgeType()) {
                builder.inventoryAgeDay(Objects.nonNull(complianceInfo.getInventoryAge()) ? new BigDecimal(complianceInfo.getInventoryAge()) : null);
            } else {
                builder.inventoryAgeMonth(Objects.nonNull(complianceInfo.getInventoryAge()) ? new BigDecimal(complianceInfo.getInventoryAge()) : null);
            }
            if (complianceInfo.getCountType() == CountTypeEnum.PCS_COUNT.getCode()) {
                builder.pcsCount(Objects.nonNull(complianceInfo.getCount()) ? new BigDecimal(complianceInfo.getCount()) : null);
            } else {
                builder.palletCount(Objects.nonNull(complianceInfo.getCount()) ? new BigDecimal(complianceInfo.getCount()) : null);
            }
        }

        return builder.build();
    }

    /**
     * 将请求参数转换为出库费用计算上下文
     */
    private OutboundCalculateContext convertToOutboundContext(PriceCalculateRequest request, String currentDate) {
        OutboundCalculateContext.OutboundCalculateContextBuilder builder = OutboundCalculateContext.builder();

        // 商品信息（共有字段）
        buildProductInfo(request.getProductInfo(), builder);

        // 出库特有字段
        if (request.getOutboundInfo() != null) {
            PriceCalculateRequest.OutboundInfo outboundInfo = request.getOutboundInfo();
            builder.orderAttr(outboundInfo.getOrderTypes())
                   .shippingMethod(outboundInfo.getShippingMethods())
                   .selfPickupFlag(outboundInfo.getSelfPickupFlag())
                   .urgentFlag(outboundInfo.getUrgentFlag())
                   .palletType(outboundInfo.getPalletType())
                   .currentDate(currentDate)
                   .palletCount(Objects.nonNull(outboundInfo.getPalletCount()) ? new BigDecimal(outboundInfo.getPalletCount()) : null)
                   .boxCount(Objects.nonNull(outboundInfo.getBoxCount()) ? new BigDecimal(outboundInfo.getBoxCount()) : null)
                   .skuKinds(Objects.nonNull(outboundInfo.getSkuKinds()) ? new BigDecimal(outboundInfo.getSkuKinds()) : null)
                   .boxMarkCount(outboundInfo.getBoxMarkCount())
                   .palletMarkCount(Objects.nonNull(outboundInfo.getPalletMarkCount()) ? new BigDecimal(outboundInfo.getPalletMarkCount()) : null)
                   .skuTagCount(Objects.nonNull(outboundInfo.getSkuTagCount()) ? new BigDecimal(outboundInfo.getSkuTagCount()) : null)
                   .changeTagCount(Objects.nonNull(outboundInfo.getChangeTagCount()) ? new BigDecimal(outboundInfo.getChangeTagCount()) : null)
                   .pcsCount(Objects.nonNull(outboundInfo.getPcsCount()) ? new BigDecimal(outboundInfo.getPcsCount()) : null)
                   .asinTagCount(Objects.nonNull(outboundInfo.getAsinTagCount()) ? new BigDecimal(outboundInfo.getAsinTagCount()) : null)
                   .trnTagCount(Objects.nonNull(outboundInfo.getTrnTagCount()) ? new BigDecimal(outboundInfo.getTrnTagCount()) : null)
                   .selfPickupDays(outboundInfo.getSelfPickupDays());
        }

        return builder.build();
    }

    /**
     * 单选条件筛选
     * 筛选条件包括：入库属性、国际运输方式、入库方式、库存类型、订单属性、派送方式、是否自提
     */
    private List<WarehousePriceCardItem> filterBySingleConditions(
            List<WarehousePriceCardItem> items, PriceCalculateRequest request) {

        return items.stream().filter(item -> {

            // 入库属性筛选
            if (Objects.equals(FeeCategoryEnum.INBOUND.getCode(), item.getFeeCategory())) {
                if (request.getInboundInfo() != null &&
                        StringUtils.isNotBlank(request.getInboundInfo().getInboundChannels()) &&
                        StringUtils.isNotBlank(item.getInboundAttr())) {
                    if (!item.getInboundAttr().equals(request.getInboundInfo().getInboundChannels())) {
                        return false;
                    }
                }

                // 国际运输方式筛选
                if (request.getInboundInfo() != null &&
                        StringUtils.isNotBlank(request.getInboundInfo().getInternationalTransportMethods()) &&
                        StringUtils.isNotBlank(item.getTransportMode())) {
                    if (!item.getTransportMode().equals(request.getInboundInfo().getInternationalTransportMethods())) {
                        return false;
                    }
                }

                // 入库方式筛选
                if (request.getInboundInfo() != null &&
                        StringUtils.isNotBlank(request.getInboundInfo().getInboundMethods()) &&
                        StringUtils.isNotBlank(item.getInboundMode())) {
                    if (!item.getInboundMode().equals(request.getInboundInfo().getInboundMethods())) {
                        return false;
                    }
                }
                if (request.getInboundInfo() != null &&
                        CollUtil.isNotEmpty(request.getInboundInfo().getShippingMethods()) &&
                        StringUtils.isNotBlank(item.getDeliveryMode())) {
                    if (!item.getDeliveryMode().equals(request.getInboundInfo().getShippingMethods().get(0))) {
                        return false;
                    }
                }
            }
            if (Objects.equals(FeeCategoryEnum.STORAGE.getCode(), item.getFeeCategory())) {
                // 库存类型筛选
                if (request.getComplianceInfo() != null &&
                        StringUtils.isNotBlank(request.getComplianceInfo().getInventoryTypes()) &&
                        StringUtils.isNotBlank(item.getInventoryType())) {
                    if (!item.getInventoryType().equals(request.getComplianceInfo().getInventoryTypes())) {
                        return false;
                    }
                }
                // 入库属性筛选
                if (request.getComplianceInfo() != null &&
                        StringUtils.isNotBlank(request.getComplianceInfo().getInboundPassTypes()) &&
                        StringUtils.isNotBlank(item.getInboundAttr())) {
                    if (!item.getInboundAttr().equals(request.getComplianceInfo().getInboundPassTypes())) {
                        return false;
                    }
                }
            }

            if (Objects.equals(FeeCategoryEnum.OUTBOUND.getCode(), item.getFeeCategory())) {
                // 订单属性筛选
                if (request.getOutboundInfo() != null &&
                        StringUtils.isNotBlank(request.getOutboundInfo().getOrderTypes()) &&
                        StringUtils.isNotBlank(item.getOrderAttr())) {
                    if (!item.getOrderAttr().equals(request.getOutboundInfo().getOrderTypes())) {
                        return false;
                    }
                }

                // 派送方式筛选
                if (request.getOutboundInfo() != null &&
                        StringUtils.isNotBlank(request.getOutboundInfo().getShippingMethods()) &&
                        StringUtils.isNotBlank(item.getDeliveryMode())) {
                    if (!item.getDeliveryMode().equals(request.getOutboundInfo().getShippingMethods())) {
                        return false;
                    }
                }
            }
            // 是否自提筛选（这里可能需要扩展WarehousePriceCardItem实体，暂时通过deliveryMode判断）
            // 如果需要单独的自提字段，需要修改实体类
//            if (request.getOutboundInfo() != null &&
//                StringUtils.isNotBlank(request.getOutboundInfo().getSelfPickupFlag())) {
//                // TODO: 根据实际业务逻辑实现自提筛选
//                // 这里可能需要在WarehousePriceCardItem中添加自提字段
//            }

            return true;
        }).collect(Collectors.toList());
    }

    /**
     * 条件表达式匹配（使用扁平化的计算上下文）
     *
     * @param context        可以是 InboundCalculateContext, StorageRentCalculateContext, 或 OutboundCalculateContext
     * @param expressionsMap
     */
    private List<WarehousePriceCardItem> matchByExpressions(
            List<WarehousePriceCardItem> items, Object context, Map<Long, List<PriceCardItemExpression>> expressionsMap) {

        List<WarehousePriceCardItem> matchedItems = new ArrayList<>();

        for (WarehousePriceCardItem item : items) {
            // 查询该费用项的条件表达式
            List<PriceCardItemExpression> expressions = expressionsMap.get(item.getId());

            if (CollectionUtils.isEmpty(expressions)) {
                // 没有条件表达式，默认匹配
                log.debug("费用项 {} 没有条件表达式，默认匹配", item.getId());
                matchedItems.add(item);
                continue;
            }

            // 验证所有表达式是否都匹配
            boolean allMatch = true;
            for (PriceCardItemExpression expression : expressions) {
                String expressionText = expression.getConditionExpressionText();

                if (StringUtils.isBlank(expressionText)) {
                    // 表达式为空，默认匹配
                    continue;
                }

                try {
                    // 使用QlExpress评估表达式（使用扁平化的context，可直接访问字段）
                    Boolean result = QlExpressUtil.evaluateExpression(expressionText, context);

                    if (!Boolean.TRUE.equals(result)) {
                        log.debug("费用项 {} 的表达式 {} 不匹配", item.getId(), expressionText);
                        allMatch = false;
                        break;
                    }
                } catch (Exception e) {
                    log.error("表达式评估失败，费用项ID: {}, 表达式: {}", item.getId(), expressionText, e);
                    allMatch = false;
                    break;
                }
            }

            if (allMatch) {
                log.debug("费用项 {} 所有表达式匹配成功", item.getId());
                matchedItems.add(item);
            }
        }

        return matchedItems;
    }

    /**
     * 构建空响应
     */
    private PriceCalculateResponse buildEmptyResponse() {
        return PriceCalculateResponse.builder()
                .calculationResult(PriceCalculateResponse.CalculationResult.builder()
                        .factory("未知")
                        .exchangeRate(BigDecimal.ZERO)
                        .build())
                .feeCategoryResults(Collections.emptyList())
                .totalFee(PriceCalculateResponse.TotalFee.builder()
                        .localTotalAmount(BigDecimal.ZERO)
                        .foreignTotalAmount(BigDecimal.ZERO)
                        .build())
                .build();
    }

    /**
     * 构建响应结果（使用三种类型的计算上下文）
     */
    private PriceCalculateResponse buildResponse(
            Map<String, List<WarehousePriceCardItem>> matchedItemsMap,
            PriceCard priceCard,
            InboundCalculateContext inboundContext,
            StorageRentCalculateContext storageContext,
            OutboundCalculateContext outboundContext,
            PriceCalculateRequest request) {
        // 这里需要根据具体的业务逻辑，使用费用项中的计算公式、收费金额等字段进行计算

        // 构建动态费用项列表（传入价卡信息以获取币种，传入request用于判断是否是单日库存费）
        List<FeeCategoryResult> feeCategoryResults = buildFeeCategoryResults(matchedItemsMap, priceCard,
                inboundContext, storageContext, outboundContext, request);
        // 获取价卡币种（本币）
        String localCurrency = priceCard.getCurrency();
        String foreignCurrency = "USD"; // 外币固定为美元

        // 获取汇率：从本币到美元的汇率
        BigDecimal exchangeRate = getExchangeRate(foreignCurrency, localCurrency);
        // 计算总费用
        BigDecimal localTotal = feeCategoryResults.stream()
                .map(FeeCategoryResult::getSubtotalLocal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal foreignTotal = feeCategoryResults.stream()
                .map(FeeCategoryResult::getSubtotalForeign)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return PriceCalculateResponse.builder()
                .calculationResult(PriceCalculateResponse.CalculationResult.builder()
                        .factory(priceCard.getPriceCardName())
                        .exchangeRate(exchangeRate)
                        .build())
                .priceCard(priceCard)
                .feeCategoryResults(feeCategoryResults)
                .totalFee(PriceCalculateResponse.TotalFee.builder()
                        .localTotalAmount(localTotal.setScale(10, BigDecimal.ROUND_HALF_UP))
                        .currency(localCurrency)
                        .foreignTotalAmount(foreignTotal.setScale(10, BigDecimal.ROUND_HALF_UP))
                        .build())
                .build();
    }

    /**
     * 构建费项分类动态结果列表
     * 先按费用项（feeItem）分组求和，再按费项分类（feeCategory）分组
     *
     * @param matchedItemsMap 匹配到的费用项明细（按费项分类分组）
     * @param priceCard 价卡主表信息（包含币种）
     * @param inboundContext 入库上下文
     * @param storageContext 仓租上下文
     * @param outboundContext 出库上下文
     * @param request 计算请求（用于判断是否是单日库存费）
     * @return 费项分类结果列表
     */
    private List<FeeCategoryResult> buildFeeCategoryResults(
            Map<String, List<WarehousePriceCardItem>> matchedItemsMap,
            PriceCard priceCard,
            InboundCalculateContext inboundContext,
            StorageRentCalculateContext storageContext,
            OutboundCalculateContext outboundContext,
            PriceCalculateRequest request) {

        List<FeeCategoryResult> results = new ArrayList<>();

        // 获取价卡币种（本币）
        String localCurrency = priceCard.getCurrency();
        String foreignCurrency = "USD"; // 外币固定为美元

        // 获取汇率：从本币到美元的汇率
        BigDecimal exchangeRate = getExchangeRate(foreignCurrency, localCurrency);

        log.info("价卡币种: {}, 目标币种: {}, 汇率: {}", localCurrency, foreignCurrency, exchangeRate);

        // 判断是否是单日库存费


        List<String> feeItemDic = new ArrayList<String>();
        feeItemDic.add("price_card_fee_item");
        feeItemDic.add("price_card_fee_category");
        Map<String, Map<String, String>> dictCodeToValueMap = sysDictService.getDictCodeToValueMap(feeItemDic);
        Map<String, String> priceCardFeeItemMap = dictCodeToValueMap.get("price_card_fee_item");
        Map<String, String> priceCardFeeCategoryMap = dictCodeToValueMap.get("price_card_fee_category");
        // 遍历每个费项分类
        for (Map.Entry<String, List<WarehousePriceCardItem>> entry : matchedItemsMap.entrySet()) {
            String feeCategory = entry.getKey();
            List<WarehousePriceCardItem> items = entry.getValue();
            String feeCategoryName = MapUtils.getKeyByValue(priceCardFeeCategoryMap, feeCategory);
            // 选择对应的上下文
            Object context = getContextByCategory(feeCategory, inboundContext, storageContext, outboundContext);
            boolean isDailyCost = isDailyCostCalculation(request, feeCategory);
            if (isDailyCost) {
                log.info("检测到单日库存费计算，将使用动态生成的计算公式");
            }
            // 1. 先按费用项（feeItem）分组
            Map<String, List<WarehousePriceCardItem>> feeItemMap = items.stream()
                    .collect(Collectors.groupingBy(item ->
                        StringUtils.defaultIfBlank(item.getFeeItem(), "未知费用项")));

            log.debug("费项分类【{}】包含费用项: {}", feeCategory, feeItemMap.keySet());

            // 2. 对每个费用项进行计算求和
            List<FeeItemResult> feeItemResults = new ArrayList<>();
            BigDecimal categorySubtotalLocal = BigDecimal.ZERO;
            BigDecimal categorySubtotalForeign = BigDecimal.ZERO;

            for (Map.Entry<String, List<WarehousePriceCardItem>> feeItemEntry : feeItemMap.entrySet()) {
                String feeItem = feeItemEntry.getKey();
                List<WarehousePriceCardItem> feeItemList = feeItemEntry.getValue();
                String feeItemName = MapUtils.getKeyByValue(priceCardFeeItemMap, feeItem);
                // 计算该费用项的总金额（本币，按价卡币种计算）
                BigDecimal itemTotalLocal = feeItemList.stream()
                        .map(item -> {
                            BigDecimal calculateAmount =calculateItemAmount(item, context, isDailyCost);
                            if (Objects.nonNull(item.getMaxCharge())) {
                                return calculateAmount.compareTo(item.getMaxCharge()) > 0 ? item.getMaxCharge() : calculateAmount;
                            } else {
                                return calculateAmount;
                            }
                        })
                        .reduce(BigDecimal.ZERO, BigDecimal::add);

                // 根据汇率转换为美元（外币）
                BigDecimal itemTotalForeign = convertToForeignCurrency(itemTotalLocal, exchangeRate);

                // 累加到分类小计
                categorySubtotalLocal = categorySubtotalLocal.add(itemTotalLocal);
                categorySubtotalForeign = categorySubtotalForeign.add(itemTotalForeign);

                // 创建费用项结果
                FeeItemResult feeItemResult = FeeItemResult.builder()
                        .feeItem(feeItemName)
                        .amountLocal(itemTotalLocal.setScale(10, BigDecimal.ROUND_HALF_UP))
                        .amountForeign(itemTotalForeign.setScale(10, BigDecimal.ROUND_HALF_UP))
                        .currencyLocal(localCurrency)
                        .currencyForeign(foreignCurrency)
                        .build();

                feeItemResults.add(feeItemResult);

                log.debug("费用项【{}】计算结果: 本币({})={}, 外币({})={}",
                        feeItem, localCurrency, itemTotalLocal, foreignCurrency, itemTotalForeign);
            }

            // 3. 创建费项分类结果

            FeeCategoryResult categoryResult = FeeCategoryResult.builder()
                    .feeCategory(feeCategoryName)
                    .feeItems(feeItemResults)
                    .subtotalLocal(categorySubtotalLocal.setScale(10, BigDecimal.ROUND_HALF_UP))
                    .subtotalForeign(categorySubtotalForeign.setScale(10, BigDecimal.ROUND_HALF_UP))
                    .build();
            if (Objects.nonNull(request.getInboundInfo()) && Objects.equals(FeeCategoryEnum.INBOUND.getCode(), feeCategory)) {
                results.add(categoryResult);
            } else if (Objects.nonNull(request.getOutboundInfo()) && Objects.equals(FeeCategoryEnum.OUTBOUND.getCode(), feeCategory)) {
                results.add(categoryResult);
            } else if (Objects.nonNull(request.getComplianceInfo()) && Objects.equals(FeeCategoryEnum.STORAGE.getCode(), feeCategory)) {
                results.add(categoryResult);
            }


            log.info("费项分类【{}】计算完成: 费用项数={}, 小计(本币)={} {}, 小计(外币)={} {}",
                    feeCategory, feeItemResults.size(),
                    categorySubtotalLocal, localCurrency,
                    categorySubtotalForeign, foreignCurrency);
        }

        return results;
    }

    /**
     * 判断是否是单日库存费计算
     *
     * @param request 价格计算请求
     * @return true-单日库存费, false-其他
     */
    private boolean isDailyCostCalculation(PriceCalculateRequest request, String feeCategory) {
        if (request == null || request.getComplianceInfo() == null) {
            return false;
        }
        String calculationType = request.getComplianceInfo().getCalculationTypes();
        // 判断计算类型是否为"2"或"单日库存费"
        return ("2".equals(calculationType) || "单日库存费".equals(calculationType)) && Objects.equals(feeCategory, FeeCategoryEnum.STORAGE.getCode());
    }

    /**
     * 根据费项分类获取对应的上下文
     */
    private Object getContextByCategory(String feeCategory,
                                        InboundCalculateContext inboundContext,
                                        StorageRentCalculateContext storageContext,
                                        OutboundCalculateContext outboundContext) {
        if ("inbound_fee".equals(feeCategory)) {
            return inboundContext;
        } else if ("storage_fee".equals(feeCategory)) {
            return storageContext;
        } else if ("outbound_fee".equals(feeCategory)) {
            return outboundContext;
        } else {
            log.warn("未知的费项分类: {}, 使用入库上下文", feeCategory);
            return inboundContext;
        }
    }

    /**
     * 计算单个费用项的金额（使用扁平化的计算上下文）
     *
     * @param item 费用项明细
     * @param context 计算上下文（InboundCalculateContext, StorageRentCalculateContext, 或 OutboundCalculateContext）
     * @param isDailyCost 是否是单日库存费
     * @return 计算后的金额
     */
    private BigDecimal calculateItemAmount(WarehousePriceCardItem item, Object context, boolean isDailyCost) {
        // 如果是单日库存费，根据单位动态生成计算公式
        if (isDailyCost) {
            String dynamicFormula = generateDailyCostFormula(item, context);
            if (StringUtils.isNotBlank(dynamicFormula)) {
                try {
                    log.info("单日库存费动态生成公式 - 费用项ID: {}, 单位: {}, 公式: {}",
                            item.getId(), item.getBillingUnit1(), dynamicFormula);
                    return QlExpressUtil.evaluateNumberExpression(dynamicFormula, context);
                } catch (Exception e) {
                    log.error("单日库存费动态公式执行失败，费用项ID: {}, 公式: {}", item.getId(), dynamicFormula, e);
                }
            }
        }

        // 如果有计算公式，使用QlExpress计算（使用扁平化的context，可直接访问字段）
        if (StringUtils.isNotBlank(item.getCalculationFormula())) {
            try {
                return QlExpressUtil.evaluateNumberExpression(item.getCalculationFormula(), context);
            } catch (Exception e) {
                log.error("计算公式执行失败，费用项ID: {}, 公式: {}", item.getId(), item.getCalculationFormula(), e);
            }
        }

        // 否则使用固定金额
        if (item.getChargedAmount1() != null) {
            return item.getChargedAmount1();
        }

        return BigDecimal.ZERO;
    }

    /**
     * 根据单位为单日库存费动态生成计算公式
     *
     * @param item 费用项明细
     * @param context 计算上下文
     * @return 生成的计算公式字符串
     */
    private String generateDailyCostFormula(WarehousePriceCardItem item, Object context) {
        String unit = item.getBillingUnit1();
        BigDecimal price = item.getChargedAmount1();

        // 价格必须存在
        if (price == null) {
            log.warn("费用项ID {} 价格为空，无法生成计算公式", item.getId());
            return null;
        }

        // 单位必须存在
        if (StringUtils.isBlank(unit)) {
            log.warn("费用项ID {} 单位为空，无法生成计算公式", item.getId());
            return null;
        }

        // 只有仓租费上下文才处理
        if (!(context instanceof StorageRentCalculateContext)) {
            log.debug("费用项ID {} 上下文不是仓租费上下文，不生成动态公式", item.getId());
            return null;
        }

        StorageRentCalculateContext storageContext = (StorageRentCalculateContext) context;

        // 根据单位生成对应的公式
        String formula = null;

        if (unit.contains("/m³·天") || unit.contains("/m³·月") || unit.contains("/立方米·月") || unit.contains("/立方米·天")) {
            // 体积 * 件数 * 价格
            // 体积单位需要转换：立方厘米转为立方米（除以1000000）
            formula = String.format("(volume / 1000000) * pcsCount * %s", price);
            log.debug("生成公式 - 单位: {}, 公式: {}", unit, formula);
        } else if (unit.contains("/cm³·天") || unit.contains("/cm³·月") || unit.contains("/立方厘米·月") || unit.contains("/立方厘米·天")) {
            formula = String.format("volume * pcsCount * %s", price);
            log.debug("生成公式 - 单位: {}, 公式: {}", unit, formula);
        } else if (unit.contains("/dm³·天") || unit.contains("/dm³·月") || unit.contains("/立方分米·月") || unit.contains("/立方分米·天")) {
            formula = String.format("(volume / 1000) * pcsCount * %s", price);
            log.debug("生成公式 - 单位: {}, 公式: {}", unit, formula);
        } else if (unit.contains("/inch³·天") || unit.contains("/inch³·月") || unit.contains("/立方英尺·月") || unit.contains("/立方英尺·天")) {
            formula = String.format("(volume / 28316.8466) * pcsCount * %s", price);
            log.debug("生成公式 - 单位: {}, 公式: {}", unit, formula);
        } else if (unit.contains("/托·天") || unit.contains("/托·月")) {
            // 托数 * 价格
            formula = String.format("palletCount * %s", price);
            log.debug("生成公式 - 单位: {}, 公式: {}", unit, formula);
        } else {
            log.warn("费用项ID {} 单位 {} 不匹配任何规则，无法生成计算公式", item.getId(), unit);
            return null;
        }

        return formula;
    }

    /**
     * 获取汇率
     *
     * @param baseCurrency 基本货币（美元USD）
     * @param transactionCurrency 交易货币（价卡币种）
     * @return 汇率，如果查询失败返回1.0
     */
    private BigDecimal getExchangeRate(String baseCurrency, String transactionCurrency) {
        try {
            // 如果交易货币就是美元，汇率为1
            if ("USD".equalsIgnoreCase(transactionCurrency)) {
                return BigDecimal.ONE;
            }

            // 查询最新生效的汇率
            BaseExchangeRate exchangeRateEntity = baseExchangeRateMapper.getLatestEffectiveRate(
                    baseCurrency, transactionCurrency);

            if (exchangeRateEntity != null && StringUtils.isNotBlank(exchangeRateEntity.getExchangerate())) {
                BigDecimal rate = new BigDecimal(exchangeRateEntity.getExchangerate());
                log.info("查询到汇率: {} -> {}, 汇率: {}", transactionCurrency, baseCurrency, rate);
                return rate;
            } else {
                log.warn("未查询到汇率: {} -> {}, 使用默认汇率1.0", transactionCurrency, baseCurrency);
                return BigDecimal.ONE;
            }
        } catch (Exception e) {
            log.error("查询汇率失败: {} -> {}, 使用默认汇率1.0", transactionCurrency, baseCurrency, e);
            return BigDecimal.ONE;
        }
    }

    /**
     * 将本币金额转换为外币金额
     *
     * @param localAmount 本币金额
     * @param exchangeRate 汇率
     * @return 外币金额
     */
    private BigDecimal convertToForeignCurrency(BigDecimal localAmount, BigDecimal exchangeRate) {
        if (localAmount == null) {
            return BigDecimal.ZERO;
        }

        if (exchangeRate == null || exchangeRate.compareTo(BigDecimal.ZERO) == 0) {
            log.warn("汇率为空或为0，无法转换，返回原金额");
            return localAmount;
        }

        // 本币金额 / 汇率 = 外币金额（美元）
        // 例如：100 CNY / 7.2 = 13.89 USD
        BigDecimal foreignAmount = localAmount.multiply(exchangeRate);

        log.debug("币种转换: {} / {} = {}", localAmount, exchangeRate, foreignAmount);

        return foreignAmount;
    }

    /**
     * TOB价卡计算
     *
     * @param request TOB价卡计算请求
     * @return TOB价卡计算响应
     */
    @Override
    public TobPriceCalculateResponse tobCalculate(TobPriceCalculateRequest request) {
        log.info("开始TOB价卡计算 - 起始仓: {}, 目的仓: {}, 运输方式: {}, 发货模式: {}, 数量: {}",
                request.getOriginFcCode(), request.getDestinationFcCode(),
                request.getTransportMethod(), request.getShippingMode(), request.getQuantity());

        try {
            // 1. 根据FC code和其他条件查询匹配的TOB价卡费用项
            List<TobPriceCardItem> items = queryTobPriceCardItems(request, null);
            // 未找到匹配的TOB价卡费用项
            if (CollectionUtils.isEmpty(items)) {
                log.warn("未找到匹配的TOB价卡费用项 - 起始仓: {}, 目的仓: {}",
                        request.getOriginFcCode(), request.getDestinationFcCode());
                return buildEmptyTobResponse();
            }

            log.info("查询到 {} 个候选TOB价卡费用项", items.size());

            // 2. 筛选符合条件表达式的费用项
            List<TobPriceCardItem> matchedItems = filterByExpressions(items, request);

            if (CollectionUtils.isEmpty(matchedItems)) {
                log.warn("没有匹配条件表达式的TOB价卡费用项");
                return buildEmptyTobResponse();
            }

            log.info("筛选后匹配 {} 个TOB价卡费用项", matchedItems.size());

            // 3. 按价卡ID分组，构建返回结果
            Map<Long, List<TobPriceCardItem>> groupedByPriceCard = matchedItems.stream()
                    .collect(Collectors.groupingBy(TobPriceCardItem::getPriceCardId));

            List<TobPriceCalculateResponse.CalculationResultItem> resultList = new ArrayList<>();
            BigDecimal exchangeRate = null;

            // 4. 遍历每个价卡，构建结果项
            for (Map.Entry<Long, List<TobPriceCardItem>> entry : groupedByPriceCard.entrySet()) {
                Long priceCardId = entry.getKey();
                List<TobPriceCardItem> priceCardItems = entry.getValue();

                // 查询价卡信息
                PriceCard priceCard = this.getById(priceCardId);
                if (priceCard == null) {
                    log.warn("价卡不存在，ID: {}", priceCardId);
                    continue;
                }

                BaseBestqiSupplier baseBestqiSupplier = null;
                // 获取价卡绑定的服务商信息
                PriceCardBinding binding = priceCardBindingService.lambdaQuery()
                        .eq(PriceCardBinding::getPriceCardId, priceCardId)
                        .eq(PriceCardBinding::getCardType, PriceCardTypeEnum.TOB.getCode())
                        .last("LIMIT 1")
                        .one();
                if (binding != null) {
                    baseBestqiSupplier = baseBestqiSupplierMapper.selectById(binding.getReferenceId());
                }
                // 计算该价卡的总费用（可能有多个费用项）
//                BigDecimal totalPrice = priceCardItems.stream()
//                        .map(TobPriceCardItem::getPrice)
//                        .filter(Objects::nonNull)
//                        .reduce(BigDecimal.ZERO, BigDecimal::add);
                BigDecimal quantity = new BigDecimal(request.getQuantity());
                BigDecimal totalPrice = priceCardItems.stream()
                        .filter(Objects::nonNull)
                        .map(item -> {
                            BigDecimal price = item.getPrice();
                            return price.multiply(quantity);
                        })
                        .reduce(BigDecimal.ZERO, BigDecimal::add);

                // 获取本币币种
                String localCurrency = priceCardItems.get(0).getCurrency();
                BigDecimal price = priceCardItems.get(0).getPrice();

                // 获取汇率（第一次获取后缓存）
                if (exchangeRate == null) {
                    exchangeRate = getExchangeRate("USD", localCurrency);
                }

                // 转换为美元
                BigDecimal foreignPrice = convertToForeignCurrency(totalPrice, exchangeRate);

                // 构建结果项
                TobPriceCalculateResponse.CalculationResultItem resultItem =
                        TobPriceCalculateResponse.CalculationResultItem.builder()
                                .providerName(baseBestqiSupplier != null ? String.valueOf(baseBestqiSupplier.getShortName()) : "")
                                .providerCode(baseBestqiSupplier != null ? String.valueOf(baseBestqiSupplier.getCode()) : "")
                                .priceCardId(priceCardId)
                                .priceCardName(priceCard.getPriceCardName())
                                .localDeliveryFee(totalPrice)
                                .localCurrency(localCurrency)
                                .price(price)
                                .foreignDeliveryFee(foreignPrice)
                                .foreignCurrency("USD")
                                .rate(exchangeRate)
                                .build();
                resultList.add(resultItem);
            }
            resultList.sort(Comparator.comparing(TobPriceCalculateResponse.CalculationResultItem::getLocalDeliveryFee));
            // 5. 构建最终响应
            TobPriceCalculateResponse response = TobPriceCalculateResponse.builder()
                    .resultList(resultList)
                    .build();

            log.info("TOB价卡计算完成 - 匹配到 {} 个价卡结果", resultList.size());
            return response;
        } catch (Exception e) {
            log.error("TOB价卡计算失败", e);
            throw new RuntimeException("TOB价卡计算失败: " + e.getMessage(), e);
        }
    }

    /**
     * TOB价卡计算
     *
     * @param request TOB价卡计算请求
     * @return TOB价卡计算响应
     */
    @Override
    public TobPriceCalculateResponse tobCalculateByPriceCard(TobPriceCalculateRequest request, Long priceCardId) {
        log.info("开始TOB价卡计算 - 起始仓: {}, 目的仓: {}, 运输方式: {}, 发货模式: {}, 数量: {}",
                request.getOriginFcCode(), request.getDestinationFcCode(),
                request.getTransportMethod(), request.getShippingMode(), request.getQuantity());

        try {
            // 1. 根据FC code和其他条件查询匹配的TOB价卡费用项
            List<TobPriceCardItem> items = queryTobPriceCardItems(request, priceCardId);
            // 未找到匹配的TOB价卡费用项
            if (CollectionUtils.isEmpty(items)) {
                log.warn("未找到匹配的TOB价卡费用项 - 起始仓: {}, 目的仓: {}",
                        request.getOriginFcCode(), request.getDestinationFcCode());
                return buildEmptyTobResponse();
            }

            log.info("查询到 {} 个候选TOB价卡费用项", items.size());

            // 2. 筛选符合条件表达式的费用项
            List<TobPriceCardItem> matchedItems = filterByExpressions(items, request);

            if (CollectionUtils.isEmpty(matchedItems)) {
                log.warn("没有匹配条件表达式的TOB价卡费用项");
                return buildEmptyTobResponse();
            }

            log.info("筛选后匹配 {} 个TOB价卡费用项", matchedItems.size());


            List<TobPriceCalculateResponse.CalculationResultItem> resultList = new ArrayList<>();
            BigDecimal exchangeRate = null;

            // 4. 遍历每个价卡，构建结果项
            // 查询价卡信息
            PriceCard priceCard = this.getById(priceCardId);
            if (priceCard == null) {
                log.warn("价卡不存在，ID: {}", priceCardId);
                return buildEmptyTobResponse();
            }

            BaseBestqiSupplier baseBestqiSupplier = null;
            // 获取价卡绑定的服务商信息
            PriceCardBinding binding = priceCardBindingService.lambdaQuery()
                    .eq(PriceCardBinding::getPriceCardId, priceCardId)
                    .eq(PriceCardBinding::getCardType, PriceCardTypeEnum.TOB.getCode())
                    .last("LIMIT 1")
                    .one();
            if (binding != null) {
                baseBestqiSupplier = baseBestqiSupplierMapper.selectById(binding.getReferenceId());
            }
            // 计算该价卡的总费用（可能有多个费用项）
//                BigDecimal totalPrice = priceCardItems.stream()
//                        .map(TobPriceCardItem::getPrice)
//                        .filter(Objects::nonNull)
//                        .reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal quantity = new BigDecimal(request.getQuantity());
            BigDecimal trunkQuantity = new BigDecimal(Objects.nonNull(request.getTrunkQuantity()) ? request.getTrunkQuantity() : 0D);
            BigDecimal totalPrice = matchedItems.stream()
                    .filter(Objects::nonNull)
                    .map(item -> {
                        if (Objects.equals("by_truck", item.getShippingMode())) {
                            BigDecimal price = item.getPrice();
                            return price.multiply(trunkQuantity);
                        } else {
                            BigDecimal price = item.getPrice();
                            return price.multiply(quantity);
                        }
                    })
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            // 获取本币币种
            String localCurrency = matchedItems.get(0).getCurrency();
            BigDecimal price = matchedItems.get(0).getPrice();
            // 获取汇率（第一次获取后缓存）
            if (exchangeRate == null) {
                exchangeRate = getExchangeRate("USD", localCurrency);
            }

            // 转换为美元
            BigDecimal foreignPrice = convertToForeignCurrency(totalPrice, exchangeRate);

            // 构建结果项
            TobPriceCalculateResponse.CalculationResultItem resultItem =
                    TobPriceCalculateResponse.CalculationResultItem.builder()
                            .providerName(baseBestqiSupplier != null ? String.valueOf(baseBestqiSupplier.getShortName()) : "")
                            .providerCode(baseBestqiSupplier != null ? String.valueOf(baseBestqiSupplier.getCode()) : "")
                            .priceCardId(priceCardId)
                            .priceCardName(priceCard.getPriceCardName())
                            .localDeliveryFee(totalPrice)
                            .localCurrency(localCurrency)
                            .price(price)
                            .foreignDeliveryFee(foreignPrice)
                            .foreignCurrency("USD")
                            .rate(exchangeRate)
                            .build();
            resultList.add(resultItem);


            resultList.sort(Comparator.comparing(TobPriceCalculateResponse.CalculationResultItem::getLocalDeliveryFee));
            // 5. 构建最终响应
            TobPriceCalculateResponse response = TobPriceCalculateResponse.builder()
                    .resultList(resultList)
                    .build();

            log.info("TOB价卡计算完成 - 匹配到 {} 个价卡结果", resultList.size());
            return response;
        } catch (Exception e) {
            log.error("TOB价卡计算失败", e);
            throw new RuntimeException("TOB价卡计算失败: " + e.getMessage(), e);
        }
    }

    /**
     * 查询匹配的TOB价卡费用项
     *
     * @param request 请求参数
     * @return 费用项列表
     */
    private List<TobPriceCardItem> queryTobPriceCardItems(TobPriceCalculateRequest request, Long priceCardId) {
        LambdaQueryWrapper<TobPriceCardItem> queryWrapper = new LambdaQueryWrapper<>();

        LambdaQueryWrapper<PriceCard> priceCardQueryWrapper = new LambdaQueryWrapper<>();
        priceCardQueryWrapper.eq(PriceCard::getCardType, PriceCardTypeEnum.TOB.getCode());
        priceCardQueryWrapper.eq(PriceCard::getStatus, 1);
        if (Objects.nonNull(priceCardId)) {
            priceCardQueryWrapper.eq(PriceCard::getId, priceCardId);
        }
        List<PriceCard> priceCards = priceCardMapper.selectList(priceCardQueryWrapper);
        if (CollUtil.isNotEmpty(priceCards)) {
            queryWrapper.in(TobPriceCardItem::getPriceCardId, priceCards.stream().map(PriceCard::getId).collect(Collectors.toList()));
        }
        // FC code匹配（起始仓且目的仓）
        queryWrapper.and(wrapper -> wrapper
                .eq(TobPriceCardItem::getOriginFcCode, request.getOriginFcCode())
                .eq(TobPriceCardItem::getDestFcCode, request.getDestinationFcCode())
        );

        // 运输方式匹配（派送方式对应运输方式）
        if (StringUtils.isNotBlank(request.getTransportMethod())) {
            queryWrapper.eq(TobPriceCardItem::getDeliveryMode, request.getTransportMethod());
        }

        // 发货模式匹配
        if (StringUtils.isNotBlank(request.getShippingMode())) {
            queryWrapper.eq(TobPriceCardItem::getShippingMode, request.getShippingMode());
        }

        // 托盘类型匹配（仅当发货模式为"按托"时）
        if ("by_pallet".equals(request.getShippingMode()) && StringUtils.isNotBlank(request.getPalletType())) {
            queryWrapper.eq(TobPriceCardItem::getPalletType, request.getPalletType());
        }

        // 生效日期在提货日期之前
        if (request.getPickupDate() != null) {
            queryWrapper.le(TobPriceCardItem::getEffectiveDate,
                    java.sql.Date.valueOf(request.getPickupDate()));
        }

        return tobPriceCardItemService.list(queryWrapper);
    }

    /**
     * 通过条件表达式筛选费用项
     *
     * @param items TOB价卡费用项列表
     * @param request 请求参数
     * @return 筛选后的费用项列表
     */
    private List<TobPriceCardItem> filterByExpressions(List<TobPriceCardItem> items,
                                                        TobPriceCalculateRequest request) {
        if (CollectionUtils.isEmpty(items)) {
            return new ArrayList<>();
        }

        // 1. 收集所有费用项ID
        List<Long> itemIds = items.stream()
                .map(TobPriceCardItem::getId)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());

        if (itemIds.isEmpty()) {
            return new ArrayList<>();
        }

        // 2. 批量查询所有条件表达式
        List<PriceCardItemExpression> allExpressions = priceCardItemExpressionService.lambdaQuery()
                .eq(PriceCardItemExpression::getCardType, PriceCardTypeEnum.TOB.getCode())
                .in(PriceCardItemExpression::getCardItemId, itemIds)
                .orderByAsc(PriceCardItemExpression::getCardItemId)
                .orderByAsc(PriceCardItemExpression::getSortOrder)
                .list();

        // 3. 按 card_item_id 分组，每组只取第一个表达式（sortOrder最小的）
        Map<Long, PriceCardItemExpression> expressionMap = new HashMap<>();
        if (CollUtil.isNotEmpty(allExpressions)) {
            for (PriceCardItemExpression expr : allExpressions) {
                expressionMap.putIfAbsent(expr.getCardItemId(), expr);
            }
        }

        // 4. 遍历费用项，使用Map获取对应的表达式
        List<TobPriceCardItem> matchedItems = new ArrayList<>();

        for (TobPriceCardItem item : items) {
            PriceCardItemExpression expression = expressionMap.get(item.getId());

            if (Objects.isNull(expression) || StringUtils.isBlank(expression.getConditionExpressionText())) {
                // 没有条件表达式，默认匹配
                matchedItems.add(item);
                log.debug("费用项无条件表达式，默认匹配 - ID: {}", item.getId());
            } else {
                // 执行表达式计算
                try {
                    // 准备表达式上下文，使用 number 作为变量名
                    Map<String, Object> context = new HashMap<>();
                    context.put(PriceCardConstants.QUANTITY_CONDITION_CODE, request.getQuantity());

                    // 执行表达式计算
                    Boolean result = QlExpressUtil.evaluateExpression(expression.getConditionExpressionText(), context);

                    if (Boolean.TRUE.equals(result)) {
                        matchedItems.add(item);
                        log.debug("费用项通过条件表达式匹配 - ID: {}, 表达式ID: {}", 
                                item.getId(), expression.getId());
                    } else {
                        log.debug("费用项条件表达式不匹配 - 费用项ID: {}, 表达式ID: {}, 表达式: {}",
                                item.getId(), expression.getId(), expression.getConditionExpressionText());
                    }
                } catch (Exception e) {
                    log.error("条件表达式计算失败 - 费用项ID: {}, 表达式ID: {}, 表达式文本: {}",
                            item.getId(), expression.getId(), expression.getConditionExpressionText(), e);
                }
            }
        }

        return matchedItems;
    }

    /**
     * 构建空的TOB响应
     *
     * @return 空响应
     */
    private TobPriceCalculateResponse buildEmptyTobResponse() {
        return TobPriceCalculateResponse.builder()
                .resultList(new ArrayList<>())
                .build();
    }
}
