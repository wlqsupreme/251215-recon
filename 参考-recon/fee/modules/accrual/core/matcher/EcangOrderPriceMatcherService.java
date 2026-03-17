package org.bsq.tms.fee.modules.accrual.core.matcher;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.fee.modules.accrual.domain.dto.OrderFeeDetailMatchDTO;
import org.bsq.tms.fee.modules.accrual.domain.dto.OrderFeeQueryKey;
import org.bsq.tms.fee.modules.accrual.domain.dto.StandardizedRecord;
import org.bsq.tms.fee.modules.base.domain.entity.OrderPriceAnalysis;
import org.bsq.tms.fee.modules.base.mapper.OrderPriceAnalysisMapper;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 易仓订单数据匹配服务
 * 匹配 order_price_analysis 表中的易仓履约费数据
 * 
 * <p>核心功能：
 * <ul>
 *   <li>根据订单号匹配订单价格分析数据</li>
 *   <li>提取易仓履约费（操作费、试算费用）</li>
 *   <li>支持多种订单号匹配（平台订单号、系统订单号、仓库单号）</li>
 * </ul>
 * 
 * <p>适用场景：
 * <ul>
 *   <li>VCPO、VC-DF 易仓履约费匹配</li>
 *   <li>一件代发、客服补发 易仓履约费匹配</li>
 *   <li>2B贸易出库 易仓履约费匹配</li>
 * </ul>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class EcangOrderPriceMatcherService {

    private final OrderPriceAnalysisMapper orderPriceAnalysisMapper;

    /**
     * 匹配易仓订单价格数据
     * 根据订单号（平台订单号、系统订单号、仓库单号）匹配订单价格分析数据
     *
     * @param record 标准化记录
     * @return 匹配的订单价格分析数据，如果未匹配到则返回null
     */
    public OrderPriceAnalysis matchOrderPriceData(StandardizedRecord record) {
        log.debug("开始匹配易仓订单价格数据: sourceDetailId={}", record.getSourceDetailId());

        try {
            // 1. 尝试通过平台订单号匹配
            if (StringUtils.hasText(record.getPlatformOrderNo())) {
                OrderPriceAnalysis matched = matchByPlatformOrderNo(record.getPlatformOrderNo());
                if (matched != null) {
                    log.debug("通过平台订单号匹配成功: platformOrderNo={}, id={}", 
                            record.getPlatformOrderNo(), matched.getId());
                    return matched;
                }
            }

            // 2. 尝试通过系统订单号匹配
            if (StringUtils.hasText(record.getSystemOutboundNo())) {
                OrderPriceAnalysis matched = matchByOrderCode(record.getSystemOutboundNo());
                if (matched != null) {
                    log.debug("通过系统订单号匹配成功: orderCode={}, id={}", 
                            record.getSystemOutboundNo(), matched.getId());
                    return matched;
                }
            }

            // 3. 尝试通过海外仓订单号匹配
            if (StringUtils.hasText(record.getOverseasWarehouseNo())) {
                OrderPriceAnalysis matched = matchByWarehouseOrderCode(record.getOverseasWarehouseNo());
                if (matched != null) {
                    log.debug("通过海外仓订单号匹配成功: warehouseOrderCode={}, id={}", 
                            record.getOverseasWarehouseNo(), matched.getId());
                    return matched;
                }
            }

            log.debug("未匹配到易仓订单价格数据: sourceDetailId={}", record.getSourceDetailId());
            return null;

        } catch (Exception e) {
            log.error("匹配易仓订单价格数据失败: sourceDetailId={}, error={}", 
                    record.getSourceDetailId(), e.getMessage(), e);
            return null;
        }
    }

    /**
     * 批量匹配易仓订单价格数据
     *
     * @param records 标准化记录列表
     * @return 匹配结果列表（未匹配的为null）
     */
    public List<OrderPriceAnalysis> batchMatchOrderPriceData(List<StandardizedRecord> records) {
        log.info("开始批量匹配易仓订单价格数据: recordCount={}", records.size());

        List<OrderPriceAnalysis> matchedResults = new ArrayList<>();
        int matchedCount = 0;
        int unmatchedCount = 0;

        for (StandardizedRecord record : records) {
            OrderPriceAnalysis matched = matchOrderPriceData(record);
            matchedResults.add(matched);

            if (matched != null) {
                matchedCount++;
            } else {
                unmatchedCount++;
            }
        }

        log.info("批量匹配易仓订单价格数据完成: totalRecords={}, matched={}, unmatched={}, matchRate={}%",
                records.size(), matchedCount, unmatchedCount,
                records.size() > 0 ? (matchedCount * 100.0 / records.size()) : 0);

        return matchedResults;
    }

    /**
     * 批量查询订单费用明细（三表关联）
     * 性能优化：一次性查询所有订单的费用明细，在内存中匹配
     *
     * @param records 标准化记录列表
     * @return 订单费用明细Map，Key=订单号_商品编码，Value=费用明细列表
     */
    public Map<String, List<OrderFeeDetailMatchDTO>> batchQueryOrderFeeDetails(List<StandardizedRecord> records) {
        log.info("开始批量查询订单费用明细: recordCount={}", records.size());

        if (CollectionUtils.isEmpty(records)) {
            return new HashMap<>();
        }

        try {
            // 1. 构建查询键列表（去重）
            List<OrderFeeQueryKey> queryKeys = records.stream()
                    .filter(r -> StringUtils.hasText(r.getBusinessCode()) && StringUtils.hasText(r.getItemCode()))
                    .map(r -> new OrderFeeQueryKey(r.getBusinessCode(), r.getItemCode()))
                    .distinct()
                    .collect(Collectors.toList());

            if (CollectionUtils.isEmpty(queryKeys)) {
                log.warn("未找到有效的查询键（businessCode和itemCode为空）");
                return new HashMap<>();
            }

            log.debug("构建查询键: queryKeyCount={}", queryKeys.size());

            // 2. 批量查询费用明细
            List<OrderFeeDetailMatchDTO> feeDetails = orderPriceAnalysisMapper.batchQueryOrderFeeDetails(queryKeys);

            if (CollectionUtils.isEmpty(feeDetails)) {
                log.warn("批量查询订单费用明细为空");
                return new HashMap<>();
            }

            log.info("批量查询订单费用明细成功: feeDetailCount={}", feeDetails.size());

            // 3. 按订单号+商品编码分组
            Map<String, List<OrderFeeDetailMatchDTO>> resultMap = new HashMap<>();
            for (OrderFeeDetailMatchDTO detail : feeDetails) {
                // 构建多个可能的key（因为订单号可能是platformOrderNo/orderCode/warehouseOrderCode）
                Set<String> possibleKeys = new HashSet<>();
                
                if (StringUtils.hasText(detail.getPlatformOrderNo()) && StringUtils.hasText(detail.getItemCode())) {
                    possibleKeys.add(buildMapKey(detail.getPlatformOrderNo(), detail.getItemCode()));
                }
                if (StringUtils.hasText(detail.getOrderCode()) && StringUtils.hasText(detail.getItemCode())) {
                    possibleKeys.add(buildMapKey(detail.getOrderCode(), detail.getItemCode()));
                }
                if (StringUtils.hasText(detail.getWarehouseOrderCode()) && StringUtils.hasText(detail.getItemCode())) {
                    possibleKeys.add(buildMapKey(detail.getWarehouseOrderCode(), detail.getItemCode()));
                }

                // 将费用明细添加到所有可能的key下
                for (String key : possibleKeys) {
                    resultMap.computeIfAbsent(key, k -> new ArrayList<>()).add(detail);
                }
            }

            log.info("批量查询订单费用明细完成: resultMapSize={}, totalFeeDetails={}", 
                    resultMap.size(), feeDetails.size());

            return resultMap;

        } catch (Exception e) {
            log.error("批量查询订单费用明细失败", e);
            return new HashMap<>();
        }
    }

    /**
     * 构建Map的Key：订单号_商品编码
     */
    private String buildMapKey(String businessCode, String itemCode) {
        return businessCode + "_" + itemCode;
    }

    /**
     * 根据StandardizedRecord构建Map的Key
     */
    public String buildMapKey(StandardizedRecord record) {
        return buildMapKey(record.getBusinessCode(), record.getItemCode());
    }

    /**
     * 通过平台订单号匹配
     *
     * @param platformOrderNo 平台订单号
     * @return 匹配的订单价格分析数据
     */
    private OrderPriceAnalysis matchByPlatformOrderNo(String platformOrderNo) {
        LambdaQueryWrapper<OrderPriceAnalysis> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(OrderPriceAnalysis::getPlatformOrderNo, platformOrderNo)
                    .orderByDesc(OrderPriceAnalysis::getVerifyDate)
                    .last("LIMIT 1");

        return orderPriceAnalysisMapper.selectOne(queryWrapper);
    }

    /**
     * 通过系统订单号匹配
     *
     * @param orderCode 系统订单号
     * @return 匹配的订单价格分析数据
     */
    private OrderPriceAnalysis matchByOrderCode(String orderCode) {
        LambdaQueryWrapper<OrderPriceAnalysis> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(OrderPriceAnalysis::getOrderCode, orderCode)
                    .orderByDesc(OrderPriceAnalysis::getVerifyDate)
                    .last("LIMIT 1");

        return orderPriceAnalysisMapper.selectOne(queryWrapper);
    }

    /**
     * 通过仓库单号匹配
     *
     * @param warehouseOrderCode 仓库单号
     * @return 匹配的订单价格分析数据
     */
    private OrderPriceAnalysis matchByWarehouseOrderCode(String warehouseOrderCode) {
        LambdaQueryWrapper<OrderPriceAnalysis> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(OrderPriceAnalysis::getWarehouseOrderCode, warehouseOrderCode)
                    .orderByDesc(OrderPriceAnalysis::getVerifyDate)
                    .last("LIMIT 1");

        return orderPriceAnalysisMapper.selectOne(queryWrapper);
    }
}
