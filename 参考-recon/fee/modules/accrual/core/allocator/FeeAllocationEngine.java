package org.bsq.tms.fee.modules.accrual.core.allocator;

import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.fee.modules.accrual.domain.dto.StandardizedRecord;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 费用分摊计算器
 * 根据不同的分摊规则（数量、体积、PCS）将费用分摊到明细行
 * 
 * <p>核心功能：
 * <ul>
 *   <li>按数量（qty）分摊费用</li>
 *   <li>按体积（volume）分摊费用</li>
 *   <li>按件数（pcs）分摊费用</li>
 *   <li>处理分摊余数，确保分摊总额等于原始总额</li>
 * </ul>
 * 
 * <p>适用场景：
 * <ul>
 *   <li>TOB尾程费按体积分摊</li>
 *   <li>易仓尾程费按件数分摊</li>
 *   <li>入库费按数量分摊</li>
 *   <li>出库费按数量分摊</li>
 * </ul>
 */
@Slf4j
@Component
public class FeeAllocationEngine {

    /**
     * 按数量（qty）分摊费用
     * 根据明细的数量占比分摊总费用
     *
     * @param totalFee     总费用
     * @param records      明细记录列表
     * @param allocateAttr 分摊属性（标识哪个字段存储分摊结果）
     * @return 分摊后的记录列表
     */
    public List<StandardizedRecord> allocateByQuantity(BigDecimal totalFee, 
                                                      List<StandardizedRecord> records, 
                                                      String allocateAttr) {
        log.debug("开始按数量分摊费用: totalFee={}, recordCount={}", totalFee, records.size());

        if (totalFee == null || totalFee.compareTo(BigDecimal.ZERO) <= 0) {
            log.warn("总费用为空或<=0，跳过分摊");
            return records;
        }

        if (records == null || records.isEmpty()) {
            log.warn("明细记录为空，跳过分摊");
            return records;
        }

        // 1. 计算总数量
        int totalQuantity = records.stream()
                .mapToInt(r -> r.getQuantity() != null ? r.getQuantity() : 0)
                .sum();

        if (totalQuantity == 0) {
            log.warn("总数量为0，无法按数量分摊");
            return records;
        }

        // 2. 计算每个明细的分摊费用
        BigDecimal allocatedTotal = BigDecimal.ZERO;
        List<StandardizedRecord> result = new ArrayList<>();

        for (int i = 0; i < records.size(); i++) {
            StandardizedRecord record = records.get(i);
            int quantity = record.getQuantity() != null ? record.getQuantity() : 0;

            BigDecimal allocatedFee;
            if (i == records.size() - 1) {
                // 最后一行：用总费用减去已分摊费用，确保分摊总额等于原始总额
                allocatedFee = totalFee.subtract(allocatedTotal);
            } else {
                // 计算分摊费用：总费用 * (数量 / 总数量)
                BigDecimal ratio = BigDecimal.valueOf(quantity)
                        .divide(BigDecimal.valueOf(totalQuantity), 6, RoundingMode.HALF_UP);
                allocatedFee = totalFee.multiply(ratio).setScale(10, RoundingMode.HALF_UP);
                allocatedTotal = allocatedTotal.add(allocatedFee);
            }

            // 存储分摊费用
            record.getExtFields().put(allocateAttr, allocatedFee);
            result.add(record);

            log.debug("按数量分摊: sourceDetailId={}, qty={}, allocatedFee={}", 
                    record.getSourceDetailId(), quantity, allocatedFee);
        }

        log.debug("按数量分摊完成: totalFee={}, allocatedTotal={}", 
                totalFee, result.stream()
                        .map(r -> (BigDecimal) r.getExtFields().get(allocateAttr))
                        .reduce(BigDecimal.ZERO, BigDecimal::add));

        return result;
    }

    /**
     * 按体积（volume）分摊费用
     * 根据明细的体积占比分摊总费用
     *
     * @param totalFee     总费用
     * @param itemRecordMap      明细记录列表
     * @param allocateAttr 分摊属性（标识哪个字段存储分摊结果）
     * @return 分摊后的记录列表
     */
    public List<StandardizedRecord> allocateByVolume(BigDecimal totalFee,
                                                     Map<String, List<StandardizedRecord>> itemRecordMap, StandardizedRecord merageRecord,
                                                     String allocateAttr) {
        log.debug("开始按体积分摊费用: totalFee={}, recordCount={}", totalFee, itemRecordMap.size());
        List<StandardizedRecord> results = new ArrayList<>();
        if (totalFee == null || totalFee.compareTo(BigDecimal.ZERO) <= 0) {
            log.warn("总费用为空或<=0，跳过分摊");
            return results;
        }

        if (itemRecordMap == null || itemRecordMap.isEmpty()) {
            log.warn("明细记录为空，跳过分摊");
            return results;
        }
        for (Map.Entry<String, List<StandardizedRecord>> entry : itemRecordMap.entrySet()) {
            String itemId = entry.getKey();
            List<StandardizedRecord> records = entry.getValue();
            StandardizedRecord standardizedRecord = records.get(0);
            StandardizedRecord newRecord = new StandardizedRecord();
            BeanUtils.copyProperties(standardizedRecord, newRecord);
            newRecord.setExtFields(new HashMap<>());
            newRecord.setQualityIssues(new ArrayList<>());

            // 1. 计算总体积
            BigDecimal totalVolume = standardizedRecord.getVolumeCbm().multiply(new BigDecimal(standardizedRecord.getQuantity()));

            if (totalVolume.compareTo(BigDecimal.ZERO) == 0) {
                log.warn("总体积为0，无法按体积分摊");
                return records;
            }

            BigDecimal allocatedFee;
            BigDecimal ratio = totalVolume.divide(merageRecord.getVolumeCbm(), 20, RoundingMode.HALF_UP);
            allocatedFee = totalFee.multiply(ratio).setScale(10, RoundingMode.HALF_UP);

            // 存储分摊费用
            newRecord.getExtFields().put(allocateAttr, allocatedFee);
            results.add(newRecord);

            log.debug("按体积分摊: sourceDetailId={}, volume={}, allocatedFee={}",
                    newRecord.getSourceDetailId(), totalVolume, allocatedFee);


        }
        return results;
    }

    /**
     * 按件数（pcs）分摊费用
     * 根据明细的件数占比分摊总费用
     *
     * @param totalFee     总费用
     * @param records      明细记录列表
     * @param allocateAttr 分摊属性（标识哪个字段存储分摊结果）
     * @return 分摊后的记录列表
     */
    public List<StandardizedRecord> allocateByPcs(BigDecimal totalFee, 
                                                 List<StandardizedRecord> records, 
                                                 String allocateAttr) {
        log.debug("开始按件数分摊费用: totalFee={}, recordCount={}", totalFee, records.size());

        if (totalFee == null || totalFee.compareTo(BigDecimal.ZERO) <= 0) {
            log.warn("总费用为空或<=0，跳过分摊");
            return records;
        }

        if (records == null || records.isEmpty()) {
            log.warn("明细记录为空，跳过分摊");
            return records;
        }

        // 1. 计算总件数
        int totalPcs = records.stream()
                .mapToInt(r -> r.getQuantity() != null ? r.getQuantity() : 0)
                .sum();

        if (totalPcs == 0) {
            log.warn("总件数为0，无法按件数分摊");
            return records;
        }

        // 2. 计算每个明细的分摊费用
        BigDecimal allocatedTotal = BigDecimal.ZERO;
        List<StandardizedRecord> result = new ArrayList<>();

        for (int i = 0; i < records.size(); i++) {
            StandardizedRecord record = records.get(i);
            int pcs = record.getQuantity() != null ? record.getQuantity() : 0;

            BigDecimal allocatedFee;
            if (i == records.size() - 1) {
                // 最后一行：用总费用减去已分摊费用
                allocatedFee = totalFee.subtract(allocatedTotal);
            } else {
                // 计算分摊费用：总费用 * (件数 / 总件数)
                BigDecimal ratio = BigDecimal.valueOf(pcs)
                        .divide(BigDecimal.valueOf(totalPcs), 6, RoundingMode.HALF_UP);
                allocatedFee = totalFee.multiply(ratio).setScale(10, RoundingMode.HALF_UP);
                allocatedTotal = allocatedTotal.add(allocatedFee);
            }

            // 存储分摊费用
            record.getExtFields().put(allocateAttr, allocatedFee);
            result.add(record);

            log.debug("按件数分摊: sourceDetailId={}, pcs={}, allocatedFee={}", 
                    record.getSourceDetailId(), pcs, allocatedFee);
        }

        log.debug("按件数分摊完成: totalFee={}, allocatedTotal={}", 
                totalFee, result.stream()
                        .map(r -> (BigDecimal) r.getExtFields().get(allocateAttr))
                        .reduce(BigDecimal.ZERO, BigDecimal::add));

        return result;
    }

    /**
     * 按平均值分摊费用
     * 每条明细平均分摊总费用
     *
     * @param totalFee     总费用
     * @param records      明细记录列表
     * @param allocateAttr 分摊属性（标识哪个字段存储分摊结果）
     * @return 分摊后的记录列表
     */
    public List<StandardizedRecord> allocateEvenly(BigDecimal totalFee, 
                                                  List<StandardizedRecord> records, 
                                                  String allocateAttr) {
        log.debug("开始按平均值分摊费用: totalFee={}, recordCount={}", totalFee, records.size());

        if (totalFee == null || totalFee.compareTo(BigDecimal.ZERO) <= 0) {
            log.warn("总费用为空或<=0，跳过分摊");
            return records;
        }

        if (records == null || records.isEmpty()) {
            log.warn("明细记录为空，跳过分摊");
            return records;
        }

        // 计算平均费用
        BigDecimal avgFee = totalFee.divide(BigDecimal.valueOf(records.size()), 2, RoundingMode.HALF_UP);
        BigDecimal allocatedTotal = BigDecimal.ZERO;
        List<StandardizedRecord> result = new ArrayList<>();

        for (int i = 0; i < records.size(); i++) {
            StandardizedRecord record = records.get(i);

            BigDecimal allocatedFee;
            if (i == records.size() - 1) {
                // 最后一行：用总费用减去已分摊费用
                allocatedFee = totalFee.subtract(allocatedTotal);
            } else {
                allocatedFee = avgFee;
                allocatedTotal = allocatedTotal.add(allocatedFee);
            }

            // 存储分摊费用
            record.getExtFields().put(allocateAttr, allocatedFee);
            result.add(record);

            log.debug("按平均值分摊: sourceDetailId={}, allocatedFee={}", 
                    record.getSourceDetailId(), allocatedFee);
        }

        log.debug("按平均值分摊完成: totalFee={}, allocatedTotal={}", 
                totalFee, result.stream()
                        .map(r -> (BigDecimal) r.getExtFields().get(allocateAttr))
                        .reduce(BigDecimal.ZERO, BigDecimal::add));

        return result;
    }

    /**
     * 分摊规则枚举
     */
    public enum AllocationRule {
        BY_QUANTITY("按数量"),
        BY_VOLUME("按体积"),
        BY_PCS("按件数"),
        EVENLY("平均分摊");

        private final String description;

        AllocationRule(String description) {
            this.description = description;
        }

        public String getDescription() {
            return description;
        }
    }

    /**
     * 根据分摊规则执行分摊
     * 统一入口，根据分摊规则调用对应的分摊方法
     *
     * @param totalFee        总费用
     * @param records         明细记录列表
     * @param allocationRule  分摊规则
     * @param allocateAttr    分摊属性
     * @return 分摊后的记录列表
     */
    public List<StandardizedRecord> allocate(BigDecimal totalFee, 
                                            List<StandardizedRecord> records, 
                                            AllocationRule allocationRule, 
                                            String allocateAttr) {
        log.debug("执行费用分摊: totalFee={}, recordCount={}, rule={}", 
                totalFee, records.size(), allocationRule);

        switch (allocationRule) {
            case BY_QUANTITY:
                return allocateByQuantity(totalFee, records, allocateAttr);
            case BY_VOLUME:
                return allocateByVolume(totalFee, null, null, allocateAttr);
            case BY_PCS:
                return allocateByPcs(totalFee, records, allocateAttr);
            case EVENLY:
                return allocateEvenly(totalFee, records, allocateAttr);
            default:
                log.warn("未知的分摊规则: {}, 使用按数量分摊", allocationRule);
                return allocateByQuantity(totalFee, records, allocateAttr);
        }
    }
}
