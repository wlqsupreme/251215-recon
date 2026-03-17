package org.bsq.tms.fee.modules.pricecard.service.impl;

import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.bsq.tms.common.service.IOperationLogSaveService;
import org.bsq.tms.fee.common.constants.PriceCardConstants;
import org.bsq.tms.fee.modules.base.domain.entity.BaseBestqiSupplier;
import org.bsq.tms.fee.modules.pricecard.domain.dto.*;
import org.bsq.tms.fee.modules.pricecard.domain.vo.*;
import org.bsq.tms.fee.modules.pricecard.domain.entity.PriceCard;
import org.bsq.tms.fee.modules.pricecard.domain.entity.PriceCardBinding;
import org.bsq.tms.fee.modules.pricecard.domain.entity.PriceCardItemExpression;
import org.bsq.tms.fee.modules.pricecard.domain.entity.TobPriceCardItem;
import org.bsq.tms.fee.common.enums.PriceCardTypeEnum;
import org.bsq.tms.fee.modules.base.mapper.BaseBestqiSupplierMapper;
import org.bsq.tms.fee.modules.pricecard.mapper.PriceCardBindingMapper;
import org.bsq.tms.fee.modules.pricecard.mapper.PriceCardItemExpressionMapper;
import org.bsq.tms.fee.modules.pricecard.mapper.PriceCardMapper;
import org.bsq.tms.fee.modules.pricecard.mapper.TobPriceCardItemMapper;
import org.bsq.tms.fee.modules.pricecard.service.ITobPriceCardQueryService;
import org.bsq.tms.fee.common.util.MapUtils;
import org.jeecg.bestqi.dict.DictHandler;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/**
 * TOB价卡查询服务实现
 */
@Slf4j
@Service
public class TobPriceCardQueryServiceImpl implements ITobPriceCardQueryService {

    @Resource
    private PriceCardMapper priceCardMapper;

    @Resource
    private PriceCardBindingMapper priceCardBindingMapper;

    @Resource
    private TobPriceCardItemMapper tobPriceCardItemMapper;

    @Resource
    private PriceCardItemExpressionMapper priceCardItemExpressionMapper;

    @Resource
    private BaseBestqiSupplierMapper baseBestqiSupplierMapper;

    @Resource
    private IOperationLogSaveService operationLogSaveService;
    @Resource
    private DictHandler dictHandler;

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern(PriceCardConstants.DateTimePattern.DATE);

    /**
     * 字段到列的映射关系（不可变Map保证线程安全）
     */
    private static final Map<String, com.baomidou.mybatisplus.core.toolkit.support.SFunction<PriceCard, ?>> COLUMN_MAP;

    static {
        Map<String, com.baomidou.mybatisplus.core.toolkit.support.SFunction<PriceCard, ?>> map = new HashMap<>(8);
        map.put("priceCardName", PriceCard::getPriceCardName);
        map.put("status", PriceCard::getStatus);
        map.put("updatedTime", PriceCard::getUpdatedTime);
        map.put("createdTime", PriceCard::getCreatedTime);
        COLUMN_MAP = Collections.unmodifiableMap(map);
    }

    @Override
    public IPage<TobPriceCardListVO> queryList(TobPriceCardQueryParam param) {
        log.debug("执行TOB价卡列表查询 - 查询条件: priceCardName={}, status={}, vendorName={}, fcCodeList={}, countryCodeList={}",
                param.getPriceCardName(), param.getStatus(), param.getVendorName(),
                param.getFcCodeList(), param.getCountryCodeList());

        List<Long> finalFilteredPriceCardIds = new ArrayList<>();
        boolean hasIdFilter = false;

        // 服务商名称筛选
        if (StringUtils.isNotBlank(param.getVendorName())) {
            LambdaQueryWrapper<BaseBestqiSupplier> supplierWrapper = new LambdaQueryWrapper<>();
            supplierWrapper.like(BaseBestqiSupplier::getFullName, param.getVendorName());
            List<BaseBestqiSupplier> suppliers = baseBestqiSupplierMapper.selectList(supplierWrapper);
            if (CollectionUtils.isEmpty(suppliers)) {
                return new Page<>(param.getPageNo(), param.getPageSize(), 0);
            }
            List<Long> supplierIds = suppliers.stream().map(BaseBestqiSupplier::getId).collect(Collectors.toList());

            LambdaQueryWrapper<PriceCardBinding> bindingWrapper = new LambdaQueryWrapper<>();
            bindingWrapper.select(PriceCardBinding::getPriceCardId)
                    .in(PriceCardBinding::getReferenceId, supplierIds)
                    .eq(PriceCardBinding::getCardType, PriceCardConstants.CardType.TOB);
            List<PriceCardBinding> bindings = priceCardBindingMapper.selectList(bindingWrapper);
            if (CollectionUtils.isEmpty(bindings)) {
                return new Page<>(param.getPageNo(), param.getPageSize(), 0);
            }
            List<Long> priceCardIdsFromVendor = bindings.stream()
                    .map(PriceCardBinding::getPriceCardId)
                    .distinct()
                    .collect(Collectors.toList());
            finalFilteredPriceCardIds.addAll(priceCardIdsFromVendor);
            hasIdFilter = true;
        }

        // FC Code筛选
        if (CollectionUtils.isNotEmpty(param.getFcCodeList())) {
            LambdaQueryWrapper<TobPriceCardItem> itemWrapper = new LambdaQueryWrapper<>();
            itemWrapper.select(TobPriceCardItem::getPriceCardId).and(w -> w
                    .in(TobPriceCardItem::getOriginFcCode, param.getFcCodeList())
                    .or()
                    .in(TobPriceCardItem::getDestFcCode, param.getFcCodeList())
            );
            List<TobPriceCardItem> items = tobPriceCardItemMapper.selectList(itemWrapper);
            if (CollectionUtils.isEmpty(items)) {
                return new Page<>(param.getPageNo(), param.getPageSize(), 0);
            }
            List<Long> priceCardIdsFromFcCode = items.stream()
                    .map(TobPriceCardItem::getPriceCardId)
                    .distinct()
                    .collect(Collectors.toList());

            if (hasIdFilter) {
                finalFilteredPriceCardIds.retainAll(priceCardIdsFromFcCode); // intersection
            } else {
                finalFilteredPriceCardIds.addAll(priceCardIdsFromFcCode);
            }
            hasIdFilter = true;
        }


        Page<PriceCard> page = new Page<>(param.getPageNo(), param.getPageSize());

        LambdaQueryWrapper<PriceCard> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(PriceCard::getCardType, PriceCardConstants.CardType.TOB);

        if (hasIdFilter) {
            if (CollectionUtils.isEmpty(finalFilteredPriceCardIds)) {
                return new Page<>(param.getPageNo(), param.getPageSize(), 0);
            }
            wrapper.in(PriceCard::getId, finalFilteredPriceCardIds);
        }

        // 价卡名称模糊搜索
        if (StringUtils.isNotBlank(param.getPriceCardName())) {
            wrapper.like(StrUtil.isNotBlank(param.getPriceCardName()),
                    PriceCard::getPriceCardName, param.getPriceCardName());
        }

        // 价卡ID精确搜索
        if (StringUtils.isNotBlank(param.getPriceCardId())) {
            wrapper.eq(StrUtil.isNotBlank(param.getPriceCardId()),
                    PriceCard::getId, param.getPriceCardId());
        }

        // 国家编码筛选
        if (CollectionUtils.isNotEmpty(param.getCountryCodeList())) {
            wrapper.in(PriceCard::getCountryCode, param.getCountryCodeList());
        }

        // 币种筛选
        if (CollectionUtils.isNotEmpty(param.getCurrencyList())) {
            wrapper.in(PriceCard::getCurrency, param.getCurrencyList());
        }

        // 状态筛选
        wrapper.eq(param.getStatus() != null, PriceCard::getStatus, param.getStatus());

        // 排序
        if (PriceCardConstants.Order.ASC.equalsIgnoreCase(param.getOrder())) {
            wrapper.orderByAsc(getColumnByField(param.getColumn()));
        } else {
            wrapper.orderByDesc(getColumnByField(param.getColumn()));
        }

        IPage<PriceCard> priceCardPage = priceCardMapper.selectPage(page, wrapper);
        log.debug("TOB价卡数据库查询完成 - 查询到{}条记录", priceCardPage.getRecords().size());

        // 转换为VO
        IPage<TobPriceCardListVO> voPage = new Page<>(priceCardPage.getCurrent(),
                priceCardPage.getSize(), priceCardPage.getTotal());

        // 批量查询绑定关系
        List<Long> priceCardIds = priceCardPage.getRecords().stream()
                .map(PriceCard::getId)
                .collect(Collectors.toList());
        Map<Long, List<PriceCardBindingVO>> bindingsMap = batchQueryBindings(priceCardIds);

        List<TobPriceCardListVO> voList = priceCardPage.getRecords().stream()
                .map(priceCard -> convertToListVO(priceCard, bindingsMap))
                .collect(Collectors.toList());

        voPage.setRecords(voList);

        return voPage;
    }

    @Override
    public PriceCardDetailVO queryDetail(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("价卡ID不能为空");
        }

        PriceCard priceCard = priceCardMapper.selectById(id);
        if (priceCard == null) {
            log.warn("TOB价卡不存在 - ID: {}", id);
            throw new IllegalArgumentException("价卡不存在");
        }

        if (!PriceCardConstants.CardType.TOB.equals(priceCard.getCardType())) {
            log.warn("价卡类型不匹配 - ID: {}, 期望类型: TOB, 实际类型: {}",
                    id, priceCard.getCardType());
            throw new IllegalArgumentException("价卡类型不匹配");
        }

        PriceCardDetailVO detailVO = new PriceCardDetailVO();

        // ========== 使用 BeanUtils 复制基础属性 ==========
        BeanUtils.copyProperties(priceCard, detailVO);

        // 手动设置属性名不一致的字段
        detailVO.setPriceCardId(priceCard.getId()); // id -> priceCardId

        // 绑定关系
        List<PriceCardBindingVO> bindings = queryBindings(id, PriceCardConstants.CardType.TOB);
        detailVO.setBindings(bindings);
        log.debug("查询到{}个绑定关系", bindings.size());

        // 费用项明细（与TobPriceCardItemBatchEditParam.TobPriceCardItemParam保持一致）
//        List<TobPriceCardItemBatchEditParam.TobPriceCardItemParam> items = queryTobItems(detailVO, id);
//        detailVO.setItems(items);
//        log.debug("查询到{}个费用项", items.size());

        return detailVO;
    }

    @Override
    public IPage<TobPriceCardItemBatchEditParam.TobPriceCardItemParam> queryPriceCardItemList(TobPriceCardItemQueryParam param) {
        if (param == null || param.getPriceCardId() == null) {
            throw new IllegalArgumentException("价卡Id不能为空");
        }

        PriceCard priceCard = priceCardMapper.selectById(param.getPriceCardId());
        if (priceCard == null) {
            log.warn("TOB价卡不存在 - ID: {}", param.getPriceCardId());
            throw new IllegalArgumentException("价卡不存在");
        }

        Page<TobPriceCardItemBatchEditParam.TobPriceCardItemParam> pageItems = queryTobItems(param, priceCard);
        return pageItems;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PriceCardStatusUpdateResultVO updateStatus(PriceCardStatusUpdateParam param) {
        // 参数校验
        if (param.getIds() == null || param.getIds().isEmpty()) {
            throw new IllegalArgumentException("价卡ID列表不能为空");
        }

        log.info("开始批量更新TOB价卡状态 - 待更新数量: {}, 目标状态: {}",
                param.getIds().size(), param.getStatus());

        Date updateTime = new Date();

        // 批量查询所有价卡
        List<PriceCard> priceCards = priceCardMapper.selectBatchIds(param.getIds());

        // 验证查询结果
        if (priceCards == null || priceCards.isEmpty()) {
            log.error("批量更新失败 - 未查询到任何价卡");
            throw new IllegalArgumentException("未查询到任何价卡");
        }

        // 验证数量是否匹配
        if (priceCards.size() != param.getIds().size()) {
            log.error("批量更新失败 - 部分价卡不存在，期望: {}, 实际: {}",
                    param.getIds().size(), priceCards.size());
            throw new IllegalArgumentException("部分价卡不存在");
        }

        // 验证所有价卡类型
        for (PriceCard priceCard : priceCards) {
            if (!PriceCardConstants.CardType.TOB.equals(priceCard.getCardType())) {
                log.error("批量更新失败 - 价卡类型不匹配，ID: {}, 类型: {}",
                        priceCard.getId(), priceCard.getCardType());
                throw new IllegalArgumentException("价卡类型不匹配，ID: " + priceCard.getId());
            }
        }

        // 启用价卡时，检查绑定的服务商是否已经被其他已启用的价卡绑定
        if (PriceCardConstants.Status.ENABLED.equals(param.getStatus())) {
            checkSupplierBindingConflict(param.getIds());
        }

        // 保存更新前的价卡状态，用于记录操作日志（深拷贝，避免引用问题）
        Map<Long, PriceCard> beforePriceCardMap = new HashMap<>();
        for (PriceCard priceCard : priceCards) {
            PriceCard beforeCard = new PriceCard();
            BeanUtils.copyProperties(priceCard, beforeCard);
            beforePriceCardMap.put(priceCard.getId(), beforeCard);
        }

        // ✅ 性能优化：使用批量更新（1条SQL，而不是N条）
        LambdaUpdateWrapper<PriceCard> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.in(PriceCard::getId, param.getIds())
                .set(PriceCard::getStatus, param.getStatus())
                .set(PriceCard::getUpdatedTime, updateTime);

        int updateCount = priceCardMapper.update(null, updateWrapper);
        log.info("TOB价卡状态批量更新完成 - 成功: {}", updateCount);

        // 记录操作日志 - 批量操作拆分为多个单条操作
        // 注意：日志记录失败会导致事务回滚
        List<String> feeItemDic = new ArrayList<String>();
        feeItemDic.add("common_status");
        Map<String, Map<String, String>> dictCodeToValueMap = dictHandler.queryDictCodeToItemTextToValueByCodeList(feeItemDic);
        Map<String, String> commonStatusMap = dictCodeToValueMap.get("common_status");
        String operationType = getOperationTypeByStatus(param.getStatus());
        for (PriceCard priceCard : priceCards) {
            // 获取更新前对象（从数据库查询的原始值）
            PriceCard beforeCard = beforePriceCardMap.get(priceCard.getId());
            PriceCardStatusCompareDTO beforeDTO = new PriceCardStatusCompareDTO();
            PriceCardStatusCompareDTO afterDTO = new PriceCardStatusCompareDTO();
            beforeDTO.setId(beforeCard.getId());
            beforeDTO.setStatus(MapUtils.getKeyByValue(commonStatusMap, beforeCard.getStatus().toString()));
            afterDTO.setId(priceCard.getId());
            afterDTO.setStatus(MapUtils.getKeyByValue(commonStatusMap, param.getStatus().toString()));
            operationLogSaveService.saveOperationLog(
                    PriceCardTypeEnum.TOB.getCode(),
                    priceCard.getId(),
                    operationType,
                    beforeDTO,
                    afterDTO
            );
        }

        return PriceCardStatusUpdateResultVO.builder()
                .successCount(updateCount)
                .failedCount(0)
                .failedDetails(new ArrayList<>())
                .build();
    }

    /**
     * 转换为列表VO
     */
    private TobPriceCardListVO convertToListVO(PriceCard priceCard, Map<Long, List<PriceCardBindingVO>> bindingsMap) {
        TobPriceCardListVO vo = new TobPriceCardListVO();
        BeanUtils.copyProperties(priceCard, vo);
        vo.setStatusLabel(getStatusLabel(priceCard.getStatus()));

        // 从批量查询结果中获取绑定关系
        List<PriceCardBindingVO> bindings = bindingsMap.getOrDefault(priceCard.getId(), new ArrayList<>());
        vo.setBindings(bindings);
        if (!bindings.isEmpty()) {
            // 提取服务商名称
            String vendorNames = bindings.stream()
                    .map(PriceCardBindingVO::getReferenceName)
                    .filter(StrUtil::isNotBlank)
                    .collect(Collectors.joining(","));
            vo.setVendorNames(vendorNames);

            // 提取FC Code
            String fcCodes = bindings.stream()
                    .map(PriceCardBindingVO::getReferenceCode)
                    .filter(StrUtil::isNotBlank)
                    .collect(Collectors.joining(","));
            vo.setFcCode(fcCodes);
        } else {
            vo.setVendorNames("");
            vo.setFcCode("");
        }

        return vo;
    }

    /**
     * 获取状态标签
     *
     * @param status 状态值
     * @return 状态标签
     */
    private String getStatusLabel(Integer status) {
        if (Objects.equals(PriceCardConstants.Status.ENABLED, status)) {
            return PriceCardConstants.StatusLabel.ENABLED;
        } else if (Objects.equals(PriceCardConstants.Status.DEPRECATED, status)) {
            return PriceCardConstants.StatusLabel.DEPRECATED;
        } else {
            return PriceCardConstants.StatusLabel.DISABLED;
        }
    }

    /**
     * 查询绑定关系
     */
    private List<PriceCardBindingVO> queryBindings(Long priceCardId, String cardType) {
        LambdaQueryWrapper<PriceCardBinding> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(PriceCardBinding::getPriceCardId, priceCardId);
        wrapper.eq(PriceCardBinding::getCardType, cardType);

        List<PriceCardBinding> bindings = priceCardBindingMapper.selectList(wrapper);

        if (bindings.isEmpty()) {
            return new ArrayList<>();
        }

        // 批量查询服务商信息（TOB价卡绑定的是贝思奇服务商）
        List<Long> supplierIds = bindings.stream()
                .map(PriceCardBinding::getReferenceId)
                .collect(Collectors.toList());

        Map<Long, BaseBestqiSupplier> supplierMap = new HashMap<>();
        if (!supplierIds.isEmpty()) {
            LambdaQueryWrapper<BaseBestqiSupplier> supplierWrapper = new LambdaQueryWrapper<>();
            supplierWrapper.select(BaseBestqiSupplier::getId, BaseBestqiSupplier::getCode, BaseBestqiSupplier::getShortName)
                    .in(BaseBestqiSupplier::getId, supplierIds);
            List<BaseBestqiSupplier> suppliers = baseBestqiSupplierMapper.selectList(supplierWrapper);
            supplierMap = suppliers.stream()
                    .collect(Collectors.toMap(BaseBestqiSupplier::getId, s -> s));
        }

        // 组装 VO
        Map<Long, BaseBestqiSupplier> finalSupplierMap = supplierMap;
        return bindings.stream().map(binding -> {
            PriceCardBindingVO vo = new PriceCardBindingVO();
            vo.setReferenceId(binding.getReferenceId());

            // 从服务商信息中获取名称和编码
            BaseBestqiSupplier supplier = finalSupplierMap.get(binding.getReferenceId());
            if (supplier != null) {
                vo.setReferenceName(supplier.getShortName());
                vo.setReferenceCode(supplier.getCode());
            } else {
                log.warn("未找到服务商信息 - referenceId: {}", binding.getReferenceId());
                vo.setReferenceName("");
                vo.setReferenceCode("");
            }

            return vo;
        }).collect(Collectors.toList());
    }

    /**
     * 查询TOB费用项明细（返回与TobPriceCardItemParam一致的数据结构）
     */
    private Page<TobPriceCardItemBatchEditParam.TobPriceCardItemParam> queryTobItems(TobPriceCardItemQueryParam param, PriceCard priceCard) {
        Page<TobPriceCardItem> page = new Page<>(param.getPageNo(), param.getPageSize());

        LambdaQueryWrapper<TobPriceCardItem> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(TobPriceCardItem::getPriceCardId, param.getPriceCardId());

        if (CollectionUtils.isNotEmpty(param.getFcCodeList())) {
            // FC code匹配（起始仓或目的仓）
            wrapper.and(tmpWrapper -> tmpWrapper
                    .in(TobPriceCardItem::getOriginFcCode, param.getFcCodeList())
                    .or()
                    .in(TobPriceCardItem::getDestFcCode, param.getFcCodeList())
            );
        }
        if (param.getStartEffectiveDate() != null) {
            wrapper.ge(TobPriceCardItem::getEffectiveDate,
                    java.sql.Date.valueOf(param.getStartEffectiveDate()));
        }
        if (param.getEndEffectiveDate() != null) {
            wrapper.le(TobPriceCardItem::getEffectiveDate,
                    java.sql.Date.valueOf(param.getEndEffectiveDate()));
        }

        wrapper.orderByAsc(TobPriceCardItem::getId);
        IPage<TobPriceCardItem> tobPriceCardItemPage = tobPriceCardItemMapper.selectPage(page, wrapper);
        List<TobPriceCardItem> items = Optional.ofNullable(tobPriceCardItemPage.getRecords()).orElse(new ArrayList<>());

        // 批量查询所有费用项的计费条件
        List<Long> itemIds = Optional.ofNullable(items)
                .orElse(Collections.emptyList()) // 防止NPE
                .stream()
                .filter(Objects::nonNull)
                .map(TobPriceCardItem::getId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());


        Map<Long, List<PriceCardItemExpression>> expressionsMap = new HashMap<>();
        if (CollectionUtils.isNotEmpty(itemIds)) {
            LambdaQueryWrapper<PriceCardItemExpression> expWrapper = new LambdaQueryWrapper<>();
            expWrapper.in(PriceCardItemExpression::getCardItemId, itemIds)
                    .eq(PriceCardItemExpression::getCardType, PriceCardConstants.CardType.TOB)
                    .orderByAsc(PriceCardItemExpression::getSortOrder);

            List<PriceCardItemExpression> allExpressions = priceCardItemExpressionMapper.selectList(expWrapper);
            expressionsMap = allExpressions.stream()
                    .collect(Collectors.groupingBy(PriceCardItemExpression::getCardItemId));
        }


        List<TobPriceCardItemBatchEditParam.TobPriceCardItemParam> voList = new ArrayList<>();

        for (TobPriceCardItem item : items) {
            TobPriceCardItemBatchEditParam.TobPriceCardItemParam vo =
                    new TobPriceCardItemBatchEditParam.TobPriceCardItemParam();

            // 使用BeanUtils复制基础字段
            BeanUtils.copyProperties(item, vo);
            if (item.getEffectiveDate() != null) {
                Instant instant = item.getEffectiveDate().toInstant();
                LocalDateTime dateTime = LocalDateTime.ofInstant(instant, ZoneId.systemDefault());
                vo.setEffectiveDate(DATE_FORMATTER.format(dateTime));
            }

            // 计费条件列表（结构化数据）
            List<PriceCardItemExpression> expressions = expressionsMap.getOrDefault(item.getId(), new ArrayList<>());
            List<PriceCardItemDetailVO.PriceCardItemConditionVO> conditions = expressions.stream()
                    .map(exp -> {
                        PriceCardItemDetailVO.PriceCardItemConditionVO conditionVO =
                                new PriceCardItemDetailVO.PriceCardItemConditionVO();
                        // 使用 BeanUtils 复制表达式属性
                        BeanUtils.copyProperties(exp, conditionVO);

                        // 反转第一个操作符（如果需要）
                        String reversedExpressionName = reverseFirstOperatorIfNeeded(conditionVO.getConditionParam());
                        conditionVO.setConditionParam(reversedExpressionName);
                        
                        // 会自动复制：conditionCode, conditionNameCn, conditionParam
                        return conditionVO;
                    })
                    .collect(Collectors.toList());
            vo.setConditions(conditions);

            voList.add(vo);
        }

        Page<TobPriceCardItemBatchEditParam.TobPriceCardItemParam> voPage = new Page<>(param.getPageNo(), param.getPageSize());
        BeanUtils.copyProperties(tobPriceCardItemPage, voPage);
        voPage.setRecords(voList);

        return voPage;
    }

    /**
     * 根据状态获取操作类型
     *
     * @param status 状态值
     * @return 操作类型描述
     */
    private String getOperationTypeByStatus(Integer status) {
        if (PriceCardConstants.Status.ENABLED.equals(status)) {
            return "启用价卡";
        } else if (PriceCardConstants.Status.DISABLED.equals(status)) {
            return "禁用价卡";
        } else if (PriceCardConstants.Status.DEPRECATED.equals(status)) {
            return "废弃价卡";
        } else {
            return "更新价卡状态";
        }
    }

    /**
     * 根据字段名获取数据库列
     */
    private com.baomidou.mybatisplus.core.toolkit.support.SFunction<PriceCard, ?> getColumnByField(String field) {
        return COLUMN_MAP.getOrDefault(field, PriceCard::getId);
    }

    /**
     * 检查服务商绑定冲突
     * 启用价卡时，检查该价卡绑定的贝思奇服务商是否已经被其他已启用的价卡绑定
     *
     * @param priceCardIds 要启用的价卡ID列表
     * @throws IllegalArgumentException 如果存在绑定冲突
     */
    private void checkSupplierBindingConflict(List<Long> priceCardIds) {
        log.debug("开始检查服务商绑定冲突 - 价卡ID列表: {}", priceCardIds);

        // 1. 一次性查询所有TOB类型的绑定关系
        LambdaQueryWrapper<PriceCardBinding> bindingWrapper = new LambdaQueryWrapper<>();
        bindingWrapper.eq(PriceCardBinding::getCardType, PriceCardConstants.CardType.TOB);
        List<PriceCardBinding> allBindings = priceCardBindingMapper.selectList(bindingWrapper);

        if (CollectionUtils.isEmpty(allBindings)) {
            log.debug("系统中没有任何TOB价卡绑定关系，无需检查冲突");
            return;
        }

        // 2. 查询所有相关价卡的状态和名称
        Set<Long> allPriceCardIds = allBindings.stream()
                .map(PriceCardBinding::getPriceCardId)
                .collect(Collectors.toSet());

        LambdaQueryWrapper<PriceCard> priceCardWrapper = new LambdaQueryWrapper<>();
        priceCardWrapper.select(PriceCard::getId, PriceCard::getPriceCardName, PriceCard::getStatus)
                .in(PriceCard::getId, allPriceCardIds)
                .eq(PriceCard::getCardType, PriceCardConstants.CardType.TOB);

        Map<Long, PriceCard> priceCardMap = priceCardMapper.selectList(priceCardWrapper).stream()
                .collect(Collectors.toMap(PriceCard::getId, pc -> pc));

        // 3. 内存中分组并检查冲突（边遍历边检查，发现冲突立即抛出）
        Set<Long> toEnablePriceCardIdSet = new HashSet<>(priceCardIds);
        Set<Long> toEnableSupplierIds = new HashSet<>();
        Map<Long, Long> enabledSupplierToPriceCard = new HashMap<>();

        for (PriceCardBinding binding : allBindings) {
            Long priceCardId = binding.getPriceCardId();
            Long supplierId = binding.getReferenceId();
            PriceCard priceCard = priceCardMap.get(priceCardId);

            if (priceCard == null) {
                continue;
            }

            if (toEnablePriceCardIdSet.contains(priceCardId)) {
                // 待启用价卡的服务商
                toEnableSupplierIds.add(supplierId);
            } else if (PriceCardConstants.Status.ENABLED.equals(priceCard.getStatus())) {
                // 其他已启用价卡的服务商
                enabledSupplierToPriceCard.put(supplierId, priceCardId);
            }
        }

        // 4. 检查冲突：找到第一个冲突就抛出异常
        for (Long supplierId : toEnableSupplierIds) {
            if (enabledSupplierToPriceCard.containsKey(supplierId)) {
                // 发现冲突，查询服务商和价卡名称
                Long conflictPriceCardId = enabledSupplierToPriceCard.get(supplierId);
                String conflictPriceCardName = priceCardMap.get(conflictPriceCardId).getPriceCardName();

                // 查询服务商名称
                BaseBestqiSupplier supplier = baseBestqiSupplierMapper.selectById(supplierId);
                String supplierName = supplier != null ? supplier.getShortName() : "ID:" + supplierId;

                String errorMessage = String.format("启用失败：服务商[%s]已被价卡[%s]绑定",
                        supplierName, conflictPriceCardName);
                log.error("服务商绑定冲突 - {}", errorMessage);
                throw new IllegalArgumentException(errorMessage);
            }
        }

        log.debug("未发现服务商绑定冲突");
    }

    /**
     * 批量查询绑定关系
     */
    private Map<Long, List<PriceCardBindingVO>> batchQueryBindings(List<Long> priceCardIds) {
        if (CollectionUtils.isEmpty(priceCardIds)) {
            return new HashMap<>();
        }
        // 1. 批量查询绑定关系
        LambdaQueryWrapper<PriceCardBinding> bindingWrapper = new LambdaQueryWrapper<>();
        bindingWrapper.in(PriceCardBinding::getPriceCardId, priceCardIds)
                .eq(PriceCardBinding::getCardType, PriceCardConstants.CardType.TOB);

        List<PriceCardBinding> allBindings = priceCardBindingMapper.selectList(bindingWrapper);
        if (CollectionUtils.isEmpty(allBindings)) {
            return new HashMap<>();
        }

        // 2. 批量查询服务商信息（TOB价卡绑定的是贝思奇服务商）
        Set<Long> supplierIds = new HashSet<>();
        for (PriceCardBinding binding : allBindings) {
            if (binding == null || binding.getReferenceId() == null) {
                continue;
            }
            supplierIds.add(binding.getReferenceId());
        }

        Map<Long, BaseBestqiSupplier> supplierMap = new HashMap<>();
        if (CollectionUtils.isNotEmpty(supplierIds)) {
            LambdaQueryWrapper<BaseBestqiSupplier> supplierWrapper = new LambdaQueryWrapper<>();
            supplierWrapper.select(BaseBestqiSupplier::getId, BaseBestqiSupplier::getCode, BaseBestqiSupplier::getShortName)
                    .in(BaseBestqiSupplier::getId, supplierIds);
            List<BaseBestqiSupplier> suppliers = baseBestqiSupplierMapper.selectList(supplierWrapper);
            if (CollectionUtils.isNotEmpty(suppliers)) {
                for (BaseBestqiSupplier supplier : suppliers) {
                    supplierMap.put(supplier.getId(), supplier);
                }
            }
        }

        Map<Long, List<PriceCardBindingVO>> result = new HashMap<>();
        for (PriceCardBinding binding : allBindings) {
            if (binding == null || binding.getPriceCardId() == null || binding.getReferenceId() == null) {
                continue;
            }
            BaseBestqiSupplier supplier = supplierMap.get(binding.getReferenceId());
            if (supplier == null) {
                continue;
            }
            List<PriceCardBindingVO> bindingVOs = result.computeIfAbsent(
                    binding.getPriceCardId(),
                    k -> new ArrayList<>()
            );
            PriceCardBindingVO vo = new PriceCardBindingVO();
            vo.setReferenceId(binding.getReferenceId());
            vo.setReferenceName(supplier.getShortName());
            vo.setReferenceCode(supplier.getCode());
            bindingVOs.add(vo);
        }

        return result;
    }

    /**
     * 反转操作符（用于双边范围的第一个运算符）
     * 例如：10 < X 需要反转为 X > 10
     */
    private String reverseOperator(String operator) {
        return switch (operator) {
            case ">" -> "<";
            case ">=" -> "<=";
            case "<" -> ">";
            case "<=" -> ">=";
            default -> operator;
        };
    }

    /**
     * 如果条件表达式名称包含双边范围，则反转第一个操作符
     * @param conditionParam 原始表达式名称
     * @return 反转后的表达式名称
     */
    private String reverseFirstOperatorIfNeeded(String conditionParam) {
        if (conditionParam == null || !conditionParam.contains("operator2")) {
            return conditionParam;
        }
        JSONObject jsonObject = JSON.parseObject(conditionParam);
        jsonObject.put("operator", reverseOperator(jsonObject.getString("operator")));
        return JSON.toJSONString(jsonObject);
    }
}

