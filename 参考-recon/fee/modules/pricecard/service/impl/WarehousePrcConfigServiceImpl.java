package org.bsq.tms.fee.modules.pricecard.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateTime;
import cn.hutool.core.date.DateUtil;
import com.alibaba.fastjson.JSON;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.common.collect.Lists;
import jakarta.annotation.Resource;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.bsq.tms.fee.common.annotation.UseApiToken;
import org.bsq.tms.common.service.IPushDataRecordService;
import org.bsq.tms.common.task.vo.PushDataRecordVO;
import org.bsq.tms.common.utils.FeishuUtil;
import org.bsq.tms.fee.common.constants.PriceCardConstants;
import org.bsq.tms.fee.common.enums.*;
import org.bsq.tms.fee.integration.consumer.MQConstants;
import org.bsq.tms.fee.modules.pricecard.domain.dto.*;
import org.bsq.tms.fee.modules.pricecard.validator.WarehousePriceCardValidator;
import org.bsq.tms.fee.modules.pricecard.domain.entity.PriceCardItemExpression;
import org.bsq.tms.fee.modules.pricecard.domain.entity.WarehousePriceCardItem;
import org.bsq.tms.fee.common.exception.LogisticsApiException;
import org.bsq.tms.fee.modules.pricecard.mapper.PriceCardItemExpressionMapper;
import org.bsq.tms.fee.modules.pricecard.mapper.PriceCardMapper;
import org.bsq.tms.fee.modules.pricecard.mapper.WarehousePriceCardItemMapper;
import org.bsq.tms.fee.modules.pricecard.service.IWarehousePrcConfigService;
import org.jeecg.bestqi.dict.DictHandler;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 仓库价卡配置服务实现类
 *
 * @author TMS Team
 * @since 2025-10-24
 */
@Slf4j
@Service
public class WarehousePrcConfigServiceImpl implements IWarehousePrcConfigService {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    /**
     * 带签名功能的RestTemplate（必须使用）
     */
    @Autowired
    private RestTemplate logisticsRestTemplate;

    @Resource
    private PriceCardMapper priceCardMapper;

    @Resource
    private WarehousePriceCardItemMapper warehousePriceCardItemMapper;

    @Resource
    private PriceCardItemExpressionMapper priceCardItemExpressionMapper;

    @Resource
    private IPushDataRecordService pushDataRecordService;

    /**
     * 费用项字典编码
     */
    private static final String DICT_CODE_FEE_ITEM = "price_card_fee_item";

    /**
     * 第三方仓库价卡添加接口地址（从配置文件读取）
     */
    @Value("${ecang.prcAddUrl:https://uat-api.saas.eccangtms.com/open-api/prc-warehouse/add}")
    private String addApiUrl;

    /**
     * 第三方仓库价卡禁用接口地址（从配置文件读取）
     */
    @Value("${ecang.prcDisableUrl:https://uat-api.saas.eccangtms.com/open-api/prc-warehouse/disable}")
    private String disableApiUrl;

    @Value("${ecang.warn.webhookUrl:https://open.feishu.cn/open-apis/bot/v2/hook/5c19fec3-38c9-48d7-a699-6f21ca534360}")
    private String ecPrcWarnWebhookUrl;

    @Value("${ecang.warn.webhookSign:zBOkdxImFLXaC7cJQiwbBf}")
    private String ecPrcWarnWebhookSign;

    @Resource
    private DictHandler dictHandler;

    @Override
    @UseApiToken
    public WarehousePrcAddResponseDTO addConfig(WarehousePrcAddRequestDTO requestDTO) {
        String requestParams = JSON.toJSONString(requestDTO);

        log.info("开始调用仓库价卡添加配置接口，URL：{}，参数：{}", addApiUrl, requestParams);

        // 构建HTTP请求头
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        // 构建HTTP请求体
        HttpEntity<String> requestEntity = new HttpEntity<>(requestParams, headers);

        // 使用带签名的RestTemplate调用接口（已配置连接池+签名拦截器）
        ResponseEntity<String> responseEntity = logisticsRestTemplate.postForEntity(
                addApiUrl, requestEntity, String.class
        );
        //ResponseEntity<String> responseEntity = null;
        // 检查HTTP状态码
        if (responseEntity.getStatusCode() != HttpStatus.OK) {
            throw LogisticsApiException.build(
                    responseEntity.getStatusCode().value(),
                    "HTTP状态码异常：" + responseEntity.getStatusCode(),
                    addApiUrl,
                    requestParams,
                    responseEntity.getBody(),
                    responseEntity.getStatusCode().value()
            );
        }

        String responseBody = responseEntity.getBody();
        log.info("仓库价卡添加配置接口调用成功，响应内容：{}", responseBody);

        // 解析响应结果
        WarehousePrcAddResponseDTO responseDTO = JSON.parseObject(responseBody, WarehousePrcAddResponseDTO.class);

        // 检查业务响应是否成功
        if (responseDTO.getSuccess() == null || !responseDTO.getSuccess()) {
            throw LogisticsApiException.build(
                    responseDTO.getCode(),
                    "业务响应失败：" + responseDTO.getMessage(),
                    addApiUrl,
                    requestParams,
                    responseBody,
                    200
            );
        }
        return responseDTO;
    }

    @Override
    @UseApiToken
    public void disableConfig(Long priceCardId) {
        if (Objects.isNull(priceCardId)) {
            log.warn("调用仓库价卡禁用配置接口, 价卡ID为空直接跳出");
            return;
        }
        WarehousePrcDisableRequestDTO requestDTO = new WarehousePrcDisableRequestDTO();
        requestDTO.setId(priceCardId);
        String requestParams = JSON.toJSONString(requestDTO);

        log.info("开始调用仓库价卡禁用配置接口，URL：{}，参数：{}", disableApiUrl, requestParams);

        // 构建HTTP请求头
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        // 构建HTTP请求体
        HttpEntity<String> requestEntity = new HttpEntity<>(requestParams, headers);

        // 使用带签名的RestTemplate调用接口（已配置连接池+签名拦截器）
        ResponseEntity<String> responseEntity = logisticsRestTemplate.postForEntity(
                disableApiUrl, requestEntity, String.class
        );

        // 检查HTTP状态码
        if (responseEntity.getStatusCode() != HttpStatus.OK) {
            // 发送飞书告警消息
            String title = "调用或处理仓库价卡添加配置接口失败";
            String body = String.format("易仓价卡禁用配置接口响应HTTP状态码异常: %s", responseEntity.getStatusCode());
            FeishuUtil.sendErrorMessage(ecPrcWarnWebhookUrl, ecPrcWarnWebhookSign, title, body, null);
        }

        String responseBody = responseEntity.getBody();
        log.info("仓库价卡禁用配置接口调用成功，响应内容：{}", responseBody);

        // 解析响应结果
        WarehousePrcDisableResponseDTO responseDTO = JSON.parseObject(responseBody, WarehousePrcDisableResponseDTO.class);

        // 检查业务响应是否成功
        if (responseDTO.getSuccess() == null || !responseDTO.getSuccess()) {
            // 发送飞书告警消息
            String title = "调用或处理仓库价卡添加配置接口失败";
            String body = String.format("易仓价卡禁用配置接口响应异常: %s", responseDTO.getMessage());
            FeishuUtil.sendErrorMessage(ecPrcWarnWebhookUrl, ecPrcWarnWebhookSign, title, body, null);
        }
    }

    @Override
    @UseApiToken
    public void syncPriceCardToEccang(Long priceCardId) {
        log.info("开始同步价卡配置到易仓，priceCardId: {}", priceCardId);

        // 1. 查询价卡绑定的仓库信息
        List<WarehouseConfigDTO> warehouseConfigs = priceCardMapper.queryWarehouseConfigsByPriceCardId(priceCardId);
        if (CollUtil.isEmpty(warehouseConfigs)) {
            log.warn("价卡ID: {} 没有绑定仓库，跳过同步", priceCardId);
            return;
        }

        // 2. 查询符合条件的费用项（出库费，订单属性toc）（fee_category = 'outbound_fee' AND order_attr = 'to_c'）
        List<WarehousePriceCardItem> priceCardItems = warehousePriceCardItemMapper.selectList(
                new LambdaQueryWrapper<WarehousePriceCardItem>()
                        .eq(WarehousePriceCardItem::getPriceCardId, priceCardId)
                        .eq(WarehousePriceCardItem::getFeeCategory, FeeCategoryEnum.OUTBOUND.getCode())
                        .eq(WarehousePriceCardItem::getOrderAttr, OrderAttributeEnum.TO_C.getCode())
                        .eq(WarehousePriceCardItem::getParticipateAllocation, ParticipateAllocationEnum.YES.getValue())
        );

        if (CollUtil.isEmpty(priceCardItems)) {
            log.info("价卡ID: {} 没有符合条件的费用项，跳过同步易仓", priceCardId);
            return;
        }

        List<Long> priceCardItemIds = priceCardItems.stream().map(WarehousePriceCardItem::getId).collect(Collectors.toList());

        // 查询仓库价卡费用项中的表达式
        Map<Long, List<PriceCardItemExpression>> itemExpressionMap = priceCardItemExpressionMapper.selectList(
                new LambdaQueryWrapper<PriceCardItemExpression>()
                        .eq(PriceCardItemExpression::getCardType, PriceCardTypeEnum.WAREHOUSE.getCode())
                        .in(PriceCardItemExpression::getCardItemId, priceCardItemIds)
        ).stream().collect(Collectors.groupingBy(PriceCardItemExpression::getCardItemId));


        // 3. 遍历仓库，分别调用第三方接口
        for (WarehouseConfigDTO warehouseConfig : warehouseConfigs) {
            // 添加易仓价卡参数
            WarehousePrcAddRequestDTO requestDTO = buildWarehousePrcAddRequest(warehouseConfig, priceCardItems, itemExpressionMap);
            requestDTO.setWarehouseId(warehouseConfig.getWarehouseId());
            requestDTO.setPriceCardId(priceCardId);

            // mq发送消息 异步调用接口
            PushDataRecordVO r = new PushDataRecordVO();
            r.setPushData(JSON.toJSONString(requestDTO));
            r.setTaskType(PriceCardConstants.EC_ADD_CONFIG_PUSH);
            r.setExchange(MQConstants.EXCHANGE);
            r.setRoutingKey(MQConstants.PUSH_EC_ADD_CONFIG_PUSH_QUEUE);
            r.setBusinessId(priceCardId);
            pushDataRecordService.create(r);
        }

        log.info("价卡配置同步易仓完成，priceCardId: {}", priceCardId);
    }

    /**
     * 构建第三方接口请求参数
     *
     * @param warehouseConfig   仓库配置
     * @param priceCardItems    价卡费用项列表
     * @param itemExpressionMap 费用项表达式列表
     * @return 请求参数
     */
    private WarehousePrcAddRequestDTO buildWarehousePrcAddRequest(WarehouseConfigDTO warehouseConfig,
                                                                  List<WarehousePriceCardItem> priceCardItems, Map<Long, List<PriceCardItemExpression>> itemExpressionMap) {

        List<PriceCardItemExpression> itemExpressions = itemExpressionMap.values().stream().flatMap(Collection::stream).toList();

        long lbCount = itemExpressions.stream().filter(item ->
                (StringUtils.isNotBlank(item.getConditionExpressionName()) && item.getConditionExpressionName().contains(WeightUnitEnum.LB.getCode())) ||
                        (StringUtils.isNotBlank(item.getConditionExpressionName()) && item.getConditionExpressionName().contains(WeightUnitEnum.LB.getCode().toUpperCase()))
        ).count();

        int weightSizeUnit = 1;
        if (lbCount > 0) {
            weightSizeUnit = 2;
        }
        DateTime begin = DateUtil.beginOfDay(new Date());
        String beginTime = DateUtil.format(begin, "yyyy-MM-dd HH:mm:ss");

        WarehousePrcAddRequestDTO request = new WarehousePrcAddRequestDTO();
        request.setWarehouseCode(warehouseConfig.getWarehouseCode());
        request.setCurrencyCode(warehouseConfig.getCurrency());
        request.setWeightSizeUnit(weightSizeUnit);
        request.setBeginTime(beginTime);
        request.setEndTime("2100-01-01 00:00:00"); // 暂时固定
        request.setRemark("倍思奇价卡自动同步");

        // 构建费用项列表
        List<WarehousePrcExtraValueDTO> extraValueList = new ArrayList<>();
        for (WarehousePriceCardItem item : priceCardItems) {
            try {
                WarehousePrcExtraValueDTO extraValue = buildExtraValueDTO(item, itemExpressionMap);
                extraValueList.add(extraValue);
            } catch (Exception e) {
                log.error("构建费用项DTO失败，card_item_id: {}", item.getId(), e);
            }
        }
        request.setExtraValueList(extraValueList);

        return request;
    }

    /**
     * 构建费用项DTO
     *
     * @param item              价卡费用项
     * @param itemExpressionMap 费用项表达式列表
     * @return 费用项DTO
     */
    @SneakyThrows
    private WarehousePrcExtraValueDTO buildExtraValueDTO(WarehousePriceCardItem item, Map<Long, List<PriceCardItemExpression>> itemExpressionMap) {
        WarehousePrcExtraValueDTO dto = new WarehousePrcExtraValueDTO();

        Map<String, Map<String, String>> dictTextMap = dictHandler.queryDictCodeToItemValueToTextByCodeList(WarehousePriceCardValidator.DICT_CODES_WITH_BILLING_UNIT);
        Map<String, String> feeItemTextMap = dictTextMap.getOrDefault(DICT_CODE_FEE_ITEM, new HashMap<>());
        String extraCode = feeItemTextMap.getOrDefault(item.getFeeItem(), StringUtils.EMPTY);
        if (StringUtils.isBlank(extraCode)) {
            log.warn("fee_item: {} 不存在", item.getFeeItem());
            return dto;
        }

        // 查询所有条件表达式（支持多条件）
        List<PriceCardItemExpression> expressions = itemExpressionMap.getOrDefault(item.getId(), Lists.newArrayList());
        if (CollUtil.isEmpty(expressions)) {
            log.warn("card_item_id: {} 没有有效的条件表达式", item.getId());
            return dto;
        }

        // 基本信息
        dto.setExtraCode(extraCode); // 费项项
        dto.setBillingUnit(convertBillUnit(item, expressions, extraCode)); // 默认为件
        dto.setUnitPrice(item.getChargedAmount1());
        dto.setUnitNumber(BigDecimal.ONE);

        // 处理自提标签
        long pickupFlag = expressions.stream().filter(expression -> StringUtils.equals(expression.getConditionCode(), "selfPickupFlag")).count();
        if (pickupFlag > 0) {
            dto.setServiceExtraCode("自提");
        }
        // 处理条件表达式
        processExpressions(dto, expressions, item);
        return dto;
    }

    /**
     * 处理条件表达式，根据表达式类型决定处理方式
     *
     * @param dto         费用项DTO
     * @param expressions 条件表达式列表
     * @param item        价卡费用项
     */
    @SneakyThrows
    private void processExpressions(WarehousePrcExtraValueDTO dto, List<PriceCardItemExpression> expressions, WarehousePriceCardItem item) {
        List<WarehousePrcOverRuleConditionDTO> overRuleConditionList = new ArrayList<>();

        for (PriceCardItemExpression expression : expressions) {
            // 跳过自提标签条件
            if (StringUtils.equals(expression.getConditionCode(), "selfPickupFlag")) {
                continue;
            }

            // 判断是否为左开右闭区间（用于setWeightRange）
            if (StringUtils.equals(expression.getConditionCode(), BillingUnitEnum.PARAM_WEIGHT) && (expression.getConditionExpressionName().contains(PriceCardConstants.EXCEED)) || BillingUnitEnum.ORDER.getUnit().equals(item.getBillingUnit1())) {
                setWeightRange(dto, expression, item);
            } else if (StringUtils.equals(expression.getConditionCode(), BillingUnitEnum.PARAM_PCS_COUNT) && expression.getConditionExpressionName().contains(PriceCardConstants.EXCEED)) {
                setPcsRange(dto, expression, item);
            } else {
                // 构建WarehousePrcOverRuleConditionDTO
                List<WarehousePrcOverRuleConditionDTO> conditions = buildOverRuleConditionsFromExpression(expression);
                overRuleConditionList.addAll(conditions);
            }
        }

        // 设置条件规则列表
        if (!overRuleConditionList.isEmpty()) {
            dto.setOverRuleConditionList(overRuleConditionList);
        }
    }

    /**
     * 判断是否为左开右闭区间
     *
     * @param expression 条件表达式
     * @return true-左开右闭，false-其他类型
     */
    @SneakyThrows
    private boolean isLeftOpenRightClosedInterval(PriceCardItemExpression expression) {
        String conditionParam = expression.getConditionParam();
        String conditionExpressionText = expression.getConditionExpressionText();

        if (StringUtils.isBlank(conditionParam) || StringUtils.isBlank(conditionExpressionText)) {
            return false;
        }

        try {
            Map<String, Object> params = OBJECT_MAPPER.readValue(conditionParam, Map.class);

            // 检查是否为双边范围
            if (params.containsKey("minValue") && params.containsKey("maxValue")) {
                String operator = (String) params.get("operator");
                String operator2 = (String) params.get("operator2");

                // 左开右闭：minValue < X <= maxValue
                return ">".equals(operator) && "<=".equals(operator2);
            }
        } catch (Exception e) {
            log.warn("解析条件参数失败，expression_id: {}, conditionParam: {}", expression.getId(), conditionParam, e);
        }

        return false;
    }

    /**
     * 从条件表达式构建WarehousePrcOverRuleConditionDTO列表
     *
     * @param expression 条件表达式
     * @return 条件规则列表
     */
    @SneakyThrows
    private List<WarehousePrcOverRuleConditionDTO> buildOverRuleConditionsFromExpression(PriceCardItemExpression expression) {
        List<WarehousePrcOverRuleConditionDTO> conditions = new ArrayList<>();

        String conditionCode = expression.getConditionCode();
        String conditionParam = expression.getConditionParam();

        if (StringUtils.isBlank(conditionParam)) {
            log.warn("条件参数为空，跳过处理，expression_id: {}", expression.getId());
            return conditions;
        }

        try {
            Map<String, Object> params = OBJECT_MAPPER.readValue(conditionParam, Map.class);

            // 获取overType
            String overType = getOverTypeByConditionCode(conditionCode);
            if (StringUtils.isBlank(overType)) {
                log.warn("未找到对应的overType，conditionCode: {}", conditionCode);
                return conditions;
            }

            // 双边范围：minValue operator X operator2 maxValue
            if (params.containsKey("minValue") && params.containsKey("maxValue")) {
                String operator = (String) params.get("operator");
                String operator2 = (String) params.get("operator2");
                Object minValue = params.get("minValue");
                Object maxValue = params.get("maxValue");

                // 第一个条件（最小值）
                WarehousePrcOverRuleConditionDTO condition1 = new WarehousePrcOverRuleConditionDTO();
                condition1.setOverIndex(1);
                condition1.setOverType(overType);
                condition1.setOverSign(convertOperatorToSign(operator));
                condition1.setOverValue(new BigDecimal(minValue.toString()));
                conditions.add(condition1);

                // 第二个条件（最大值）
                WarehousePrcOverRuleConditionDTO condition2 = new WarehousePrcOverRuleConditionDTO();
                condition2.setOverIndex(1);
                condition2.setOverType(overType);
                condition2.setOverSign(convertOperatorToSign(operator2));
                condition2.setOverValue(new BigDecimal(maxValue.toString()));
                conditions.add(condition2);
            }
            // 单边范围：X operator value 或 value operator X
            else if (params.containsKey("value")) {
                String operator = (String) params.get("operator");
                Object value = params.get("value");

                WarehousePrcOverRuleConditionDTO condition = new WarehousePrcOverRuleConditionDTO();
                condition.setOverIndex(1);
                condition.setOverType(overType);
                condition.setOverSign(convertOperatorToSign(operator));
                condition.setOverValue(new BigDecimal(value.toString()));
                conditions.add(condition);
            }

        } catch (Exception e) {
            log.error("构建WarehousePrcOverRuleConditionDTO失败，expression_id: {}, conditionCode: {}",
                    expression.getId(), conditionCode, e);
        }

        return conditions;
    }

    /**
     * 根据conditionCode获取对应的overType
     *
     * @param conditionCode 条件代码
     * @return overType
     */
    private String getOverTypeByConditionCode(String conditionCode) {
        if (StringUtils.isBlank(conditionCode)) {
            return null;
        }

        for (EcOverTypeEnum ecOverType : EcOverTypeEnum.values()) {
            if (conditionCode.equals(ecOverType.getType())) {
                return ecOverType.getCode();
            }
        }

        log.warn("未找到匹配的EcOverTypeEnum，conditionCode: {}", conditionCode);
        return null;
    }

    /**
     * 设置重量范围（beginWeight 和 endWeight）
     *
     * @param dto        费用项DTO
     * @param expression 条件表达式
     * @param item
     */
    @SneakyThrows
    private void setWeightRange(WarehousePrcExtraValueDTO dto, PriceCardItemExpression expression, WarehousePriceCardItem item) {
        Map<String, Object> params = OBJECT_MAPPER.readValue(expression.getConditionParam(), Map.class);

        // 双边范围
        if (params.containsKey("minValue") && params.containsKey("maxValue")) {
            Object minValue = params.get("minValue");
            Object maxValue = params.get("maxValue");
            if (minValue != null && maxValue != null) {
                dto.setBeginWeight(new BigDecimal(minValue.toString()));
                dto.setEndWeight(new BigDecimal(maxValue.toString()));
            }
        }
        // 单边范围
        else if (params.containsKey("value")) {
            Object value = params.get("value");
            if (value != null) {
                BigDecimal bdValue = new BigDecimal(value.toString());
                dto.setBeginWeight(bdValue);
            }
            if (expression.getConditionExpressionName().contains(PriceCardConstants.EXCEED)) {
                dto.setBaseValue(item.getChargedAmount1());
                if (Objects.nonNull(item.getChargedAmount2()) && item.getChargedAmount2().compareTo(BigDecimal.ZERO) > 0) {
                    dto.setUnitPrice(item.getChargedAmount2());
                } else {
                    dto.setUnitPrice(item.getChargedAmount1());
                    dto.setBaseValue(BigDecimal.ZERO);
                }
            }
        }
    }

    /**
     * 设置重量范围（beginWeight 和 endWeight）
     *
     * @param dto        费用项DTO
     * @param expression 条件表达式
     * @param item
     */
    @SneakyThrows
    private void setPcsRange(WarehousePrcExtraValueDTO dto, PriceCardItemExpression expression, WarehousePriceCardItem item) {
        Map<String, Object> params = OBJECT_MAPPER.readValue(expression.getConditionParam(), Map.class);

        if (params.containsKey("value")) {
            Object value = params.get("value");
            if (value != null) {
                BigDecimal bdValue = new BigDecimal(value.toString());
                dto.setBeginBoxNum(bdValue);
            }
            dto.setBaseValue(item.getChargedAmount1());
            if (Objects.nonNull(item.getChargedAmount2()) && item.getChargedAmount2().compareTo(BigDecimal.ZERO) > 0) {
                dto.setUnitPrice(item.getChargedAmount2());
            } else {
                dto.setUnitPrice(item.getChargedAmount1());
                dto.setBaseValue(BigDecimal.ZERO);
            }
        }
    }

    /**
     * 将运算符转换为符号
     *
     * @param operator 运算符（>, >=, <, <=）
     * @return 符号（gt, gte, lt, lte）
     */
    private String convertOperatorToSign(String operator) {
        if (StringUtils.isBlank(operator)) {
            return "gt";
        }
        return switch (operator) {
            case ">" -> "gt";
            case ">=" -> "gte";
            case "<" -> "lt";
            case "<=" -> "lte";
            default -> "gt";
        };
    }

    private String convertBillUnit(WarehousePriceCardItem item, List<PriceCardItemExpression> expressions, String extraCode) {
        String unit = getUnitMapping(item);
        long exCount = expressions.stream().map(PriceCardItemExpression::getConditionExpressionName).filter(e -> e.contains(PriceCardConstants.EXCEED)).count();
        if ("KG".equals(unit) && exCount > 0) {
            return "续重(SKU)";
        }
        return unit;
    }

    private static String getUnitMapping(WarehousePriceCardItem item) {
        return switch (item.getBillingUnit1()) {
            case "/PCS(SKU)" -> "PCS(SKU)";
            case "/PCS(单)" -> "PCS";
            case "/lb(单)" -> "KG";
            case "/LB(单)" -> "KG";
            case "/KG(单)" -> "KG";
            case "/kg(单)" -> "KG";
            case "/lb(SKU)" -> "KG";
            case "/LB(SKU)" -> "KG";
            case "/KG(SKU)" -> "KG";
            case "/kg(SKU)" -> "KG";
            case "/单" -> "票";
            default -> "件";
        };
    }
}

