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
import org.bsq.tms.fee.common.annotation.UseApiToken;
import org.bsq.tms.common.service.IOperationLogSaveService;
import org.bsq.tms.common.service.IPushDataRecordService;
import org.bsq.tms.common.task.vo.PushDataRecordVO;
import org.bsq.tms.common.utils.FeishuUtil;
import org.bsq.tms.fee.common.constants.PriceCardConstants;
import org.bsq.tms.fee.integration.consumer.MQConstants;
import org.bsq.tms.fee.modules.pricecard.domain.dto.PriceCardStatusCompareDTO;
import org.bsq.tms.fee.modules.pricecard.domain.dto.PriceCardStatusUpdateParam;
import org.bsq.tms.fee.modules.pricecard.domain.dto.WarehousePriceCardQueryParam;
import org.bsq.tms.fee.modules.pricecard.domain.entity.*;
import org.bsq.tms.fee.modules.pricecard.domain.vo.*;
import org.bsq.tms.fee.modules.pricecard.service.IEccangPriceCardBindingLogService;
import org.bsq.tms.fee.modules.pricecard.service.IWarehousePriceCardQueryService;
import org.bsq.tms.fee.modules.base.domain.entity.BaseWarehouse;
import org.bsq.tms.fee.common.enums.PriceCardTypeEnum;
import org.bsq.tms.fee.modules.base.mapper.BaseWarehouseMapper;
import org.bsq.tms.fee.modules.pricecard.mapper.PriceCardBindingMapper;
import org.bsq.tms.fee.modules.pricecard.mapper.PriceCardItemExpressionMapper;
import org.bsq.tms.fee.modules.pricecard.mapper.PriceCardMapper;
import org.bsq.tms.fee.modules.pricecard.mapper.WarehousePriceCardItemMapper;
import org.bsq.tms.fee.common.util.MapUtils;
import org.jeecg.bestqi.dict.DictHandler;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 仓库价卡查询服务实现
 */
@Slf4j
@Service
public class WarehousePriceCardQueryServiceImpl implements IWarehousePriceCardQueryService {

    @Resource
    private PriceCardMapper priceCardMapper;

    @Resource
    private PriceCardBindingMapper priceCardBindingMapper;

    @Resource
    private WarehousePriceCardItemMapper warehousePriceCardItemMapper;

    @Resource
    private PriceCardItemExpressionMapper priceCardItemExpressionMapper;

    @Resource
    private BaseWarehouseMapper baseWarehouseMapper;

    @Resource
    private IOperationLogSaveService operationLogSaveService;

    @Resource
    private WarehousePrcConfigServiceImpl warehousePrcConfigService;

    @Resource
    private IEccangPriceCardBindingLogService eccangPriceCardBindingLogService;

    @Resource
    private IPushDataRecordService pushDataRecordService;


    @Value("${ecang.warn.webhookUrl:https://open.feishu.cn/open-apis/bot/v2/hook/5c19fec3-38c9-48d7-a699-6f21ca534360}")
    private String ecPrcWarnWebhookUrl;

    @Value("${ecang.warn.webhookSign:zBOkdxImFLXaC7cJQiwbBf}")
    private String ecPrcWarnWebhookSign;
    @Resource
    private DictHandler dictHandler;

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
    public IPage<WarehousePriceCardListVO> queryList(WarehousePriceCardQueryParam param) {
        log.debug("执行仓库价卡列表查询 - 查询条件: priceCardName={}, warehouseKeyword={}, status={}",
                param.getPriceCardName(), param.getWarehouseKeyword(), param.getStatus());

        Page<PriceCard> page = new Page<>(param.getPageNo(), param.getPageSize());

        LambdaQueryWrapper<PriceCard> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(PriceCard::getCardType, PriceCardConstants.CardType.WAREHOUSE);

        // 价卡名称模糊搜索
        wrapper.like(StrUtil.isNotBlank(param.getPriceCardName()),
                PriceCard::getPriceCardName, param.getPriceCardName());

        // 价卡ID精确搜索
        wrapper.eq(StrUtil.isNotBlank(param.getPriceCardId()),
                PriceCard::getId, param.getPriceCardId());

        // 根据仓库编码或仓库名称查询关联价卡
        if (StrUtil.isNotBlank(param.getWarehouseKeyword())) {
            List<Long> priceCardIds = queryPriceCardIdsByWarehouseKeyword(param.getWarehouseKeyword());
            if (priceCardIds.isEmpty()) {
                // 如果没有找到匹配的仓库，返回空结果
                log.debug("未找到匹配的仓库，返回空结果");
                return new Page<>(param.getPageNo(), param.getPageSize(), 0);
            }
            wrapper.in(PriceCard::getId, priceCardIds);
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
        log.debug("仓库价卡数据库查询完成 - 查询到{}条记录", priceCardPage.getRecords().size());

        // 转换为VO
        IPage<WarehousePriceCardListVO> voPage = new Page<>(priceCardPage.getCurrent(),
                priceCardPage.getSize(), priceCardPage.getTotal());

        // 批量查询绑定关系（避免N+1查询问题）
        List<Long> priceCardIds = priceCardPage.getRecords().stream()
                .map(PriceCard::getId)
                .collect(Collectors.toList());
        Map<Long, List<PriceCardBindingVO>> bindingsMap = batchQueryBindings(priceCardIds);

        List<WarehousePriceCardListVO> voList = priceCardPage.getRecords().stream()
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
            log.warn("仓库价卡不存在 - ID: {}", id);
            throw new IllegalArgumentException("价卡不存在");
        }

        if (!PriceCardConstants.CardType.WAREHOUSE.equals(priceCard.getCardType())) {
            log.warn("价卡类型不匹配 - ID: {}, 期望类型: WAREHOUSE, 实际类型: {}",
                    id, priceCard.getCardType());
            throw new IllegalArgumentException("价卡类型不匹配");
        }

        PriceCardDetailVO detailVO = new PriceCardDetailVO();

        // ========== 使用 BeanUtils 复制基础属性 ==========
        BeanUtils.copyProperties(priceCard, detailVO);

        // 手动设置属性名不一致的字段
        detailVO.setPriceCardId(priceCard.getId());

        // 绑定关系
        List<PriceCardBindingVO> bindings = queryBindings(id, PriceCardConstants.CardType.WAREHOUSE);
        detailVO.setBindings(bindings);
        log.debug("查询到{}个绑定关系", bindings.size());

        // 费用项明细（使用新的 VO 结构）
        List<PriceCardItemDetailVO> items = queryWarehouseItemsDetail(id);
        detailVO.setItems(items);
        log.debug("查询到{}个费用项", items.size());

        return detailVO;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PriceCardStatusUpdateResultVO updateStatus(PriceCardStatusUpdateParam param) {
        // 参数校验
        if (param.getIds() == null || param.getIds().isEmpty()) {
            throw new IllegalArgumentException("价卡ID列表不能为空");
        }

        log.info("开始批量更新仓库价卡状态 - 待更新数量: {}, 目标状态: {}",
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
            if (!PriceCardConstants.CardType.WAREHOUSE.equals(priceCard.getCardType())) {
                log.error("批量更新失败 - 价卡类型不匹配，ID: {}, 类型: {}",
                        priceCard.getId(), priceCard.getCardType());
                throw new IllegalArgumentException("价卡类型不匹配，ID: " + priceCard.getId());
            }
        }

        // 启用价卡时，检查绑定的仓库是否已经被其他已启用的价卡绑定
        if (PriceCardConstants.Status.ENABLED.equals(param.getStatus())) {
            checkWarehouseBindingConflict(param.getIds());
        }

        // 禁用价卡时，处理易仓价卡禁用和绑定记录软删除
        if (PriceCardConstants.Status.DISABLED.equals(param.getStatus()) ||
            PriceCardConstants.Status.DEPRECATED.equals(param.getStatus())) {
            handleEccangPriceCardDisable(param.getIds());
        }

        // 启用价卡时，检查是否从禁用状态改为启用状态，如果是则同步到易仓
        if (PriceCardConstants.Status.ENABLED.equals(param.getStatus())) {
            handleEccangPriceCardEnable(param.getIds(), priceCards);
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
        log.info("仓库价卡状态批量更新完成 - 成功: {}", updateCount);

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
            // 构建更新后对象（包含新状态）
            PriceCardStatusCompareDTO beforeDTO = new PriceCardStatusCompareDTO();
            PriceCardStatusCompareDTO afterDTO = new PriceCardStatusCompareDTO();
            beforeDTO.setId(beforeCard.getId());
            beforeDTO.setStatus(MapUtils.getKeyByValue(commonStatusMap, beforeCard.getStatus().toString()));
            afterDTO.setId(priceCard.getId());
            afterDTO.setStatus(MapUtils.getKeyByValue(commonStatusMap, param.getStatus().toString()));
            operationLogSaveService.saveOperationLog(
                    PriceCardTypeEnum.WAREHOUSE.getCode(),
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
    private WarehousePriceCardListVO convertToListVO(PriceCard priceCard, Map<Long, List<PriceCardBindingVO>> bindingsMap) {
        WarehousePriceCardListVO vo = new WarehousePriceCardListVO();
        BeanUtils.copyProperties(priceCard, vo);
        vo.setStatusLabel(getStatusLabel(priceCard.getStatus()));
        vo.setBillingCurrency(priceCard.getCurrency());
        vo.setBindings(bindingsMap.getOrDefault(priceCard.getId(), new ArrayList<>()));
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
     * 批量查询绑定关系
     */
    private Map<Long, List<PriceCardBindingVO>> batchQueryBindings(List<Long> priceCardIds) {
        if (CollectionUtils.isEmpty(priceCardIds)) {
            return new HashMap<>();
        }
        // 1. 批量查询绑定关系
        LambdaQueryWrapper<PriceCardBinding> bindingWrapper = new LambdaQueryWrapper<>();
        bindingWrapper.in(PriceCardBinding::getPriceCardId, priceCardIds)
                .eq(PriceCardBinding::getCardType, PriceCardConstants.CardType.WAREHOUSE);

        List<PriceCardBinding> allBindings = priceCardBindingMapper.selectList(bindingWrapper);
        if (CollectionUtils.isEmpty(allBindings)) {
            return new HashMap<>();
        }

        // 2. 批量查询仓库信息
        Set<Long> warehouseIds = new HashSet<>();
        for (PriceCardBinding binding : allBindings) {
            if (binding == null || binding.getReferenceId() == null) {
                continue;
            }
            warehouseIds.add(binding.getReferenceId());
        }

        Map<Long, BaseWarehouse> warehouseMap = new HashMap<>();
        if (CollectionUtils.isNotEmpty(warehouseIds)) {
            LambdaQueryWrapper<BaseWarehouse> whWrapper = new LambdaQueryWrapper<>();
            whWrapper.select(BaseWarehouse::getId, BaseWarehouse::getWarehouseCode, BaseWarehouse::getWarehouseDesc)
                    .in(BaseWarehouse::getId, warehouseIds);
            List<BaseWarehouse> warehouses = baseWarehouseMapper.selectList(whWrapper);
            if (CollectionUtils.isNotEmpty(warehouses)) {
                for (BaseWarehouse warehouse : warehouses) {
                    warehouseMap.put(warehouse.getId(), warehouse);
                }
            }
        }

        Map<Long, List<PriceCardBindingVO>> result = new HashMap<>();
        for (PriceCardBinding binding : allBindings) {
            if (binding == null || binding.getPriceCardId() == null || binding.getReferenceId() == null) {
                continue;
            }
            BaseWarehouse warehouse = warehouseMap.get(binding.getReferenceId());
            if (warehouse == null) {
                continue;
            }
            List<PriceCardBindingVO> bindingVOs = result.computeIfAbsent(
                    binding.getPriceCardId(),
                    k -> new ArrayList<>()
            );
            PriceCardBindingVO vo = new PriceCardBindingVO();
            vo.setReferenceId(binding.getReferenceId());
            vo.setReferenceName(warehouse.getWarehouseDesc());
            vo.setReferenceCode(warehouse.getWarehouseCode());
            bindingVOs.add(vo);
        }

        return result;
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

        // 批量查询仓库信息（性能优化：一次查询所有）
        List<Long> warehouseIds = bindings.stream()
                .map(PriceCardBinding::getReferenceId)
                .collect(Collectors.toList());

        Map<Long, BaseWarehouse> warehouseMap = new HashMap<>();
        if (!warehouseIds.isEmpty()) {
            LambdaQueryWrapper<BaseWarehouse> whWrapper = new LambdaQueryWrapper<>();
            whWrapper.select(BaseWarehouse::getId, BaseWarehouse::getWarehouseCode, BaseWarehouse::getWarehouseDesc)
                    .in(BaseWarehouse::getId, warehouseIds);
            List<BaseWarehouse> warehouses = baseWarehouseMapper.selectList(whWrapper);
            warehouseMap = warehouses.stream()
                    .collect(Collectors.toMap(BaseWarehouse::getId, w -> w));
        }

        // 组装 VO
        Map<Long, BaseWarehouse> finalWarehouseMap = warehouseMap;
        return bindings.stream().map(binding -> {
            PriceCardBindingVO vo = new PriceCardBindingVO();
            vo.setReferenceId(binding.getReferenceId());

            // 从仓库信息中获取名称和编码
            BaseWarehouse warehouse = finalWarehouseMap.get(binding.getReferenceId());
            if (warehouse != null) {
                vo.setReferenceName(warehouse.getWarehouseDesc());
                vo.setReferenceCode(warehouse.getWarehouseCode());
            } else {
                log.warn("未找到仓库信息 - referenceId: {}", binding.getReferenceId());
                vo.setReferenceName("");
                vo.setReferenceCode("");
            }

            return vo;
        }).collect(Collectors.toList());
    }

    /**
     * 查询仓库费用项明细（详情页专用，返回完整结构）
     */
    private List<PriceCardItemDetailVO> queryWarehouseItemsDetail(Long priceCardId) {
        LambdaQueryWrapper<WarehousePriceCardItem> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(WarehousePriceCardItem::getPriceCardId, priceCardId);
        wrapper.orderByAsc(WarehousePriceCardItem::getId);

        List<WarehousePriceCardItem> items = warehousePriceCardItemMapper.selectList(wrapper);

        // 批量查询所有费用项的计费条件
        List<Long> itemIds = items.stream().map(WarehousePriceCardItem::getId).collect(Collectors.toList());
        Map<Long, List<PriceCardItemExpression>> expressionsMap = new HashMap<>();
        if (!itemIds.isEmpty()) {
            LambdaQueryWrapper<PriceCardItemExpression> expWrapper = new LambdaQueryWrapper<>();
            expWrapper.in(PriceCardItemExpression::getCardItemId, itemIds)
                    .eq(PriceCardItemExpression::getCardType, PriceCardConstants.CardType.WAREHOUSE)
                    .orderByAsc(PriceCardItemExpression::getSortOrder);

            List<PriceCardItemExpression> allExpressions = priceCardItemExpressionMapper.selectList(expWrapper);
            expressionsMap = allExpressions.stream()
                    .collect(Collectors.groupingBy(PriceCardItemExpression::getCardItemId));
        }

        List<PriceCardItemDetailVO> voList = new ArrayList<>();
        for (WarehousePriceCardItem item : items) {
            PriceCardItemDetailVO vo = new PriceCardItemDetailVO();

            // ========== 使用 BeanUtils 复制同名属性 ==========
            BeanUtils.copyProperties(item, vo);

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

        return voList;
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
     * 检查仓库绑定冲突
     * 启用价卡时，检查该价卡绑定的仓库是否已经被其他已启用的价卡绑定
     *
     * @param priceCardIds 要启用的价卡ID列表
     * @throws IllegalArgumentException 如果存在绑定冲突
     */
    private void checkWarehouseBindingConflict(List<Long> priceCardIds) {
        log.debug("开始检查仓库绑定冲突 - 价卡ID列表: {}", priceCardIds);

        // 1. 查询这些价卡绑定的所有仓库ID
        LambdaQueryWrapper<PriceCardBinding> bindingWrapper = new LambdaQueryWrapper<>();
        bindingWrapper.in(PriceCardBinding::getPriceCardId, priceCardIds)
                .eq(PriceCardBinding::getCardType, PriceCardConstants.CardType.WAREHOUSE);

        List<PriceCardBinding> currentBindings = priceCardBindingMapper.selectList(bindingWrapper);

        if (currentBindings == null || currentBindings.isEmpty()) {
            log.debug("价卡未绑定任何仓库，无需检查冲突");
            return;
        }

        // 提取仓库ID列表
        List<Long> warehouseIds = currentBindings.stream()
                .map(PriceCardBinding::getReferenceId)
                .distinct()
                .collect(Collectors.toList());

        log.debug("待启用价卡绑定的仓库数量: {}", warehouseIds.size());

        // 2. 查询这些仓库是否已被其他已启用的仓库价卡绑定
        LambdaQueryWrapper<PriceCardBinding> conflictBindingWrapper = new LambdaQueryWrapper<>();
        conflictBindingWrapper.in(PriceCardBinding::getReferenceId, warehouseIds)
                .eq(PriceCardBinding::getCardType, PriceCardConstants.CardType.WAREHOUSE)
                .notIn(PriceCardBinding::getPriceCardId, priceCardIds);

        List<PriceCardBinding> conflictBindings = priceCardBindingMapper.selectList(conflictBindingWrapper);

        if (conflictBindings == null || conflictBindings.isEmpty()) {
            log.debug("未发现绑定冲突");
            return;
        }

        // 3. 检查这些冲突的价卡是否处于启用状态
        List<Long> conflictPriceCardIds = conflictBindings.stream()
                .map(PriceCardBinding::getPriceCardId)
                .distinct()
                .collect(Collectors.toList());

        LambdaQueryWrapper<PriceCard> priceCardWrapper = new LambdaQueryWrapper<>();
        priceCardWrapper.in(PriceCard::getId, conflictPriceCardIds)
                .eq(PriceCard::getStatus, PriceCardConstants.Status.ENABLED)
                .eq(PriceCard::getCardType, PriceCardConstants.CardType.WAREHOUSE);

        List<PriceCard> enabledConflictPriceCards = priceCardMapper.selectList(priceCardWrapper);

        if (enabledConflictPriceCards == null || enabledConflictPriceCards.isEmpty()) {
            log.debug("冲突的价卡均未启用，无需处理");
            return;
        }

        // 4. 构建详细的冲突信息
        Map<Long, String> conflictPriceCardMap = enabledConflictPriceCards.stream()
                .collect(Collectors.toMap(PriceCard::getId, PriceCard::getPriceCardName));

        // 找出具体冲突的仓库
        List<String> conflictMessages = new ArrayList<>();
        for (PriceCardBinding conflictBinding : conflictBindings) {
            if (conflictPriceCardMap.containsKey(conflictBinding.getPriceCardId())) {
                String conflictPriceCardName = conflictPriceCardMap.get(conflictBinding.getPriceCardId());
                conflictMessages.add(String.format("仓库ID[%d]已被价卡[%s]绑定",
                        conflictBinding.getReferenceId(), conflictPriceCardName));
            }
        }

        if (!conflictMessages.isEmpty()) {
            String errorMessage = "启用失败：" + String.join("；", conflictMessages);
            log.error("仓库绑定冲突检查失败 - {}", errorMessage);
            throw new IllegalArgumentException(errorMessage);
        }
    }

    /**
     * 根据仓库关键词（仓库编码或仓库名称）查询关联的价卡ID列表
     *
     * @param warehouseKeyword 仓库关键词（仓库编码或仓库名称）
     * @return 价卡ID列表
     */
    private List<Long> queryPriceCardIdsByWarehouseKeyword(String warehouseKeyword) {
        log.debug("根据仓库关键词查询价卡ID - keyword: {}", warehouseKeyword);

        // 1. 根据仓库编码或仓库名称查询仓库ID列表（模糊搜索）
        LambdaQueryWrapper<BaseWarehouse> warehouseWrapper = new LambdaQueryWrapper<>();
        warehouseWrapper.select(BaseWarehouse::getId)
                .and(w -> w.like(BaseWarehouse::getWarehouseCode, warehouseKeyword)
                        .or()
                        .like(BaseWarehouse::getWarehouseDesc, warehouseKeyword));

        List<BaseWarehouse> warehouses = baseWarehouseMapper.selectList(warehouseWrapper);

        if (warehouses == null || warehouses.isEmpty()) {
            log.debug("未找到匹配的仓库 - keyword: {}", warehouseKeyword);
            return new ArrayList<>();
        }

        List<Long> warehouseIds = warehouses.stream()
                .map(BaseWarehouse::getId)
                .collect(Collectors.toList());

        log.debug("找到{}个匹配的仓库", warehouseIds.size());

        // 2. 根据仓库ID列表查询价卡绑定关系
        LambdaQueryWrapper<PriceCardBinding> bindingWrapper = new LambdaQueryWrapper<>();
        bindingWrapper.select(PriceCardBinding::getPriceCardId)
                .in(PriceCardBinding::getReferenceId, warehouseIds)
                .eq(PriceCardBinding::getCardType, PriceCardConstants.CardType.WAREHOUSE);

        List<PriceCardBinding> bindings = priceCardBindingMapper.selectList(bindingWrapper);

        if (bindings == null || bindings.isEmpty()) {
            log.debug("未找到关联的价卡绑定 - warehouseIds: {}", warehouseIds);
            return new ArrayList<>();
        }

        // 3. 提取价卡ID列表（去重）
        List<Long> priceCardIds = bindings.stream()
                .map(PriceCardBinding::getPriceCardId)
                .distinct()
                .collect(Collectors.toList());

        log.debug("找到{}个关联的价卡", priceCardIds.size());

        return priceCardIds;
    }

    /**
     * 处理易仓价卡禁用和绑定记录软删除
     *
     * @param priceCardIds 价卡ID列表
     */
    @UseApiToken
    private void handleEccangPriceCardDisable(List<Long> priceCardIds) {
        log.info("开始处理易仓价卡禁用，价卡数量: {}", priceCardIds.size());
        
        for (Long priceCardId : priceCardIds) {
            try {
                // 查询该价卡的易仓绑定记录
                List<EccangPriceCardBindingLog> bindingLogs = eccangPriceCardBindingLogService.list(
                    new LambdaQueryWrapper<EccangPriceCardBindingLog>()
                        .eq(EccangPriceCardBindingLog::getPriceCardId, priceCardId)
                        .eq(EccangPriceCardBindingLog::getIsDeleted, 0)
                );
                
                if (bindingLogs == null || bindingLogs.isEmpty()) {
                    log.info("价卡ID: {} 没有找到易仓绑定记录，跳过处理", priceCardId);
                    continue;
                }
                
                log.info("价卡ID: {} 找到 {} 条易仓绑定记录，开始处理", priceCardId, bindingLogs.size());
                
                // 处理每个绑定记录
                for (EccangPriceCardBindingLog bindingLog : bindingLogs) {
                    if (Objects.isNull(bindingLog.getEcPriceCardId())) {
                        continue;
                    }

                    // mq发送消息 异步调用接口
                    PushDataRecordVO r = new PushDataRecordVO();
                    r.setPushData(JSON.toJSONString(bindingLog));
                    r.setTaskType(PriceCardConstants.EC_DISABLE_CONFIG_PUSH);
                    r.setExchange(MQConstants.EXCHANGE);
                    r.setRoutingKey(MQConstants.PUSH_EC_DISABLE_CONFIG_PUSH_QUEUE);
                    r.setBusinessId(priceCardId);
                    pushDataRecordService.create(r);
                }
                
            } catch (Exception e) {
                log.error("处理价卡易仓禁用失败，priceCardId: {}", priceCardId, e);
                // 单个价卡处理失败不影响其他价卡，继续处理
            }
        }
        
        log.info("易仓价卡禁用处理完成");
    }

    /**
     * 处理易仓价卡启用，当价卡从禁用状态改为启用状态时同步到易仓
     *
     * @param priceCardIds 价卡ID列表
     * @param priceCards   价卡对象列表（更新前的状态）
     */
    @UseApiToken
    private void handleEccangPriceCardEnable(List<Long> priceCardIds, List<PriceCard> priceCards) {
        log.info("开始处理易仓价卡启用，价卡数量: {}", priceCardIds.size());
        
        // 创建价卡ID到价卡对象的映射，便于快速查找
        Map<Long, PriceCard> priceCardMap = priceCards.stream()
                .collect(Collectors.toMap(PriceCard::getId, card -> card));
        
        for (Long priceCardId : priceCardIds) {
            try {
                PriceCard priceCard = priceCardMap.get(priceCardId);
                if (priceCard == null) {
                    log.warn("未找到价卡信息，跳过处理，priceCardId: {}", priceCardId);
                    continue;
                }
                
                // 检查是否从禁用状态改为启用状态
                if (PriceCardConstants.Status.DISABLED.equals(priceCard.getStatus()) || 
                    PriceCardConstants.Status.DEPRECATED.equals(priceCard.getStatus())) {
                    
                    log.info("价卡ID: {} 从状态 {} 改为启用，开始同步到易仓", priceCardId, priceCard.getStatus());
                    
                    // 调用同步方法
                    warehousePrcConfigService.syncPriceCardToEccang(priceCardId);
                    
                    log.info("价卡ID: {} 同步到易仓成功", priceCardId);
                } else {
                    log.info("价卡ID: {} 原状态为 {}，不需要同步到易仓", priceCardId, priceCard.getStatus());
                }
                
            } catch (Exception e) {
                log.error("处理价卡易仓启用失败，priceCardId: {}", priceCardId, e);
                // 发送飞书告警消息
                String title = "仓库价卡启用同步易仓失败";
                String body = String.format("价卡ID: %s，异常: %s", priceCardId, e.getMessage());
                FeishuUtil.sendErrorMessage(ecPrcWarnWebhookUrl, ecPrcWarnWebhookSign, title, body, null);
                // 单个价卡处理失败不影响其他价卡，继续处理
            }
        }
        
        log.info("易仓价卡启用处理完成");
    }
}

