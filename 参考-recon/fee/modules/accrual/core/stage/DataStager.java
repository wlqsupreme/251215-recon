package org.bsq.tms.fee.modules.accrual.core.stage;

import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.bsq.tms.fee.modules.accrual.enums.TriggerModeEnum;
import org.bsq.tms.fee.modules.accrual.processor.rent.RentDataExtractor;
import org.bsq.tms.fee.modules.warehouseOrder.mapper.WarehouseOrderMapper;
import org.bsq.tms.fee.modules.accrual.domain.dto.AccrualTaskContext;
import org.bsq.tms.fee.modules.accrual.enums.SourceTypeEnum;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

/**
 * 数据抽取器
 * 负责从上游系统抽取原始数据
 * 
 * <p>支持三种场景：
 * <ul>
 *   <li>OUTBOUND - 出入库场景（warehouse_order + warehouse_order_detail）</li>
 *   <li>RENT - 仓租场景（inventory_age_daily_report + storage_bill_rent_wide）</li>
 *   <li>MANUAL - 补录场景（fee_accrual_manual_entry + detail）</li>
 * </ul>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DataStager {

    private final WarehouseOrderMapper warehouseOrderMapper;
    private final RentDataExtractor rentDataExtractor;

    /**
     * 分批抽取上下文，保存分批抽取所需的状态信息
     */
    @Data
    public static class BatchExtractContext {
        /**
         * 计费日期
         */
        private LocalDate billingDate;
        /**
         * 最早计提时间
         */
        private LocalDateTime earliestAccrualTime;
        /**
         * 结束时间
         */
        private LocalDateTime endTime;
        /**
         * 仓库编码
         */
        private String warehouseCode;
        /**
         * 业务编号列表
         */
        private List<String> businessCodeList;
        /**
         * 总订单数（按 business_code 去重）
         */
        private int totalOrders;
        /**
         * 当前批次偏移量
         */
        private int currentOffset;
        /**
         * 每批数量
         */
        private int batchSize;
        /**
         * 是否还有更多数据
         */
        private boolean hasMore;

        public BatchExtractContext() {
            this.currentOffset = 0;
            this.batchSize = 500;
            this.hasMore = true;
        }
    }

    /**
     * 抽取数据
     *
     * @param context 任务上下文
     * @return 原始数据记录列表
     */
    public List<Map<String, Object>> extractData(AccrualTaskContext context) {
        log.info("开始抽取数据: taskId={}, sourceType={}, dateRange={}~{}",
                context.getTaskId(),
                context.getSourceType().getCode(),
                context.getBillingDateStart(),
                context.getBillingDateEnd());

        List<Map<String, Object>> rawData;

        // 根据来源类型选择不同的抽取策略
        SourceTypeEnum sourceType = context.getSourceType();
        if (sourceType == SourceTypeEnum.OUTBOUND) {
            rawData = extractOutboundData(context);
        } else if (sourceType == SourceTypeEnum.RENT) {
            rawData = rentDataExtractor.extractRentData(context);
        } else if (sourceType == SourceTypeEnum.MANUAL) {
            rawData = extractManualData(context);
        } else {
            throw new IllegalArgumentException("不支持的数据来源类型: " + sourceType);
        }

        log.info("数据抽取完成: taskId={}, recordCount={}", context.getTaskId(), rawData.size());
        return rawData;
    }

    /**
     * 初始化分批抽取上下文
     * 用于出入库场景的分批数据抽取
     *
     * @param context 任务上下文
     * @param batchSize 每批订单数量（按 business_code 维度）
     * @return 分批抽取上下文
     */
    public BatchExtractContext initBatchExtractContext(AccrualTaskContext context, int batchSize) {
        log.info("初始化分批抽取上下文: taskId={}, batchSize={}", context.getTaskId(), batchSize);

        BatchExtractContext batchContext = new BatchExtractContext();
        batchContext.setWarehouseCode(context.getWarehouseCode());
        batchContext.setBatchSize(batchSize);
        batchContext.setCurrentOffset(0);

        if (Objects.equals(TriggerModeEnum.CRON.getCode(), context.getTriggerMode().getCode())) {
            // 1. 定时任务 根据更新时间，查询当天最早计提时间
            LocalDateTime earliestAccrualTime = LocalDateTime.now().minusDays(1);
            batchContext.setEarliestAccrualTime(earliestAccrualTime);
            batchContext.setEndTime(LocalDateTime.now());
        } else {
            if (StringUtils.isNotBlank(context.getBusinessCodes())) {
                List<String> businessCodeList = Arrays.asList(context.getBusinessCodes().split(","));
                batchContext.setBusinessCodeList(businessCodeList);
            } else {
                batchContext.setBillingDate(context.getBillingDateStart());
            }
        }

        try {
            // 2. 统计总订单数（按 business_code 去重）
            int totalOrders = warehouseOrderMapper.countDistinctBusinessOrders(
                    batchContext.getBillingDate(),
                    batchContext.getEarliestAccrualTime(),
                    batchContext.getEndTime(),
                    batchContext.getWarehouseCode(),
                    batchContext.getBusinessCodeList()
            );
            batchContext.setTotalOrders(totalOrders);
            batchContext.setHasMore(totalOrders > 0);

            log.info("分批抽取上下文初始化完成: totalOrders={}, batchSize={}", totalOrders, batchSize);

        } catch (Exception e) {
            log.error("初始化分批抽取上下文失败: taskId={}", context.getTaskId(), e);
            throw new RuntimeException("初始化分批抽取上下文失败: " + e.getMessage(), e);
        }

        return batchContext;
    }

    /**
     * 分批抽取出入库数据
     * 每次抽取指定数量的订单（按 business_code 维度）
     *
     * @param batchContext 分批抽取上下文
     * @return 当前批次的原始数据列表（关联明细后数据条数可能大于 batchSize）
     */
    public List<Map<String, Object>> extractDataBatch(BatchExtractContext batchContext) {
        if (!batchContext.isHasMore()) {
            log.info("没有更多数据需要抽取");
            return new ArrayList<>();
        }

        log.info("开始分批抽取数据: billingDate={}, offset={}, batchSize={}",
                batchContext.getBillingDate(),
                batchContext.getCurrentOffset(),
                batchContext.getBatchSize());

        List<Map<String, Object>> rawData;

        try {
            // 执行分批查询
            rawData = warehouseOrderMapper.queryOutboundDataForAccrualBatch(
                    batchContext.getBillingDate(),
                    batchContext.getEarliestAccrualTime(),
                    batchContext.getEndTime(),
                    batchContext.getWarehouseCode(),
                    batchContext.getBusinessCodeList(),
                    batchContext.getCurrentOffset(),
                    batchContext.getBatchSize()
            );

            // 更新偏移量
            batchContext.setCurrentOffset(batchContext.getCurrentOffset() + batchContext.getBatchSize());

            // 判断是否还有更多数据
            batchContext.setHasMore(batchContext.getCurrentOffset() < batchContext.getTotalOrders());

            log.info("分批抽取完成: offset={}, recordCount={}, hasMore={}",
                    batchContext.getCurrentOffset() - batchContext.getBatchSize(),
                    rawData.size(),
                    batchContext.isHasMore());

        } catch (Exception e) {
            log.error("分批抽取数据失败: billingDate={}, offset={}",
                    batchContext.getBillingDate(), batchContext.getCurrentOffset(), e);
            throw new RuntimeException("分批抽取数据失败: " + e.getMessage(), e);
        }

        return rawData;
    }

    /**
     * 获取总订单数
     *
     * @param batchContext 分批抽取上下文
     * @return 总订单数
     */
    public int getTotalOrders(BatchExtractContext batchContext) {
        return batchContext.getTotalOrders();
    }

    /**
     * 判断是否还有更多数据
     *
     * @param batchContext 分批抽取上下文
     * @return 是否还有更多数据
     */
    public boolean hasMoreData(BatchExtractContext batchContext) {
        return batchContext.isHasMore();
    }

    /**
     * 抽取出入库费用数据
     * 
     * <p>抽取逻辑：
     * <ul>
     *   <li>查询更新时间在当天的最早计提时间到当前时间的所有数据</li>
     *   <li>包含已计提和未计提的数据（支持重新计提）</li>
     *   <li>支持按仓库过滤</li>
     * </ul>
     * 
     * @param context 任务上下文
     * @return 原始数据列表
     */
    private List<Map<String, Object>> extractOutboundData(AccrualTaskContext context) {
        log.info("开始抽取出入库数据: billingDate={}, warehouse={}",
                context.getBillingDateStart(), context.getWarehouseCode());

        List<Map<String, Object>> rawData = new ArrayList<>();
        
        try {
            // 1. 查询当天最早计提时间
            LocalDateTime earliestAccrualTime = getEarliestAccrualTime(context.getBillingDateStart());
            if (earliestAccrualTime == null) {
                // 当天没有计提记录，查询从00:00:00开始的数据
                earliestAccrualTime = context.getBillingDateStart().atStartOfDay();
                log.info("当天无计提记录，从00:00:00开始抽取数据");
            } else {
                log.info("当天最早计提时间: {}", earliestAccrualTime);
            }
            
            // 2. 构建查询参数
            Map<String, Object> queryParams = new HashMap<>();
            queryParams.put("billingDate", context.getBillingDateStart());
            queryParams.put("startTime", earliestAccrualTime);
            queryParams.put("endTime", LocalDateTime.now());
            queryParams.put("warehouseCode", context.getWarehouseCode());
            
            // 3. 执行数据抽取查询
            rawData = warehouseOrderMapper.queryOutboundDataForAccrual(
                    context.getBillingDateStart(),
                    earliestAccrualTime,
                    LocalDateTime.now(),
                    context.getWarehouseCode()
            );
            
            log.info("出入库数据抽取完成: billingDate={}, 数据量={}", 
                    context.getBillingDateStart(), rawData.size());
            
        } catch (Exception e) {
            log.error("抽取出入库数据失败: billingDate={}", context.getBillingDateStart(), e);
            throw new RuntimeException("抽取出入库数据失败: " + e.getMessage(), e);
        }

        return rawData;
    }
    
    
    /**
     * 获取指定日期的最早计提时间
     * 用于确定数据抽取的起始时间点
     * 
     * @param billingDate 计费日期
     * @return 最早计提时间，如果当天没有计提记录则返回null
     */
    private LocalDateTime getEarliestAccrualTime(LocalDate billingDate) {
        try {
            return warehouseOrderMapper.getEarliestAccrualTime(billingDate);
        } catch (Exception e) {
            log.warn("查询最早计提时间失败: billingDate={}", billingDate, e);
            return null;
        }
    }

    /**
     * 抽取补录数据
     *
     * @param context 任务上下文
     * @return 原始数据列表
     */
    private List<Map<String, Object>> extractManualData(AccrualTaskContext context) {
        log.info("抽取补录数据: dateRange={}~{}, warehouse={}",
                context.getBillingDateStart(),
                context.getBillingDateEnd(),
                context.getWarehouseCode());

        // TODO: 实现补录数据抽取逻辑
        // 1. 查询 fee_accrual_manual_entry（补录单头）
        // 2. 关联 fee_accrual_manual_entry_detail（补录明细）
        // 3. 过滤条件：accrual_flag='N' AND invalid_flag=0
        // 4. 按计费日期、仓库等条件过滤
        // 5. 返回统一格式的 Map 列表

        /*
         * SELECT
         *   me.id, me.entry_no, me.billing_date,
         *   me.warehouse_code, me.warehouse_name,
         *   me.country, me.currency,
         *   me.channel, me.store_code, me.store_name,
         *   me.biz_type_level1, me.biz_type_level2,
         *   me.system_outbound_no, me.overseas_order_no,
         *   me.platform_order_no, me.biz_doc_no,
         *   med.line_no, med.overseas_sku, med.item_code,
         *   med.model, med.fee_type_level1, med.fee_type_level2,
         *   med.fee_type_level3, med.quantity, med.unit,
         *   med.unit_price, med.amount,
         *   med.weight_kg, med.volume_cbm,
         *   med.length_cm, med.width_cm, med.height_cm
         * FROM fee_accrual_manual_entry me
         * INNER JOIN fee_accrual_manual_entry_detail med ON me.id = med.entry_id
         * WHERE me.billing_date BETWEEN #{startDate} AND #{endDate}
         *   AND me.accrual_flag = 'N'
         *   AND me.invalid_flag = 0
         *   AND (#{warehouseCode} IS NULL OR me.warehouse_code = #{warehouseCode})
         */

        // 示例返回空列表，实际应调用Mapper查询
        return new java.util.ArrayList<>();
    }
}

