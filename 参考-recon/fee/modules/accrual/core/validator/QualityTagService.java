package org.bsq.tms.fee.modules.accrual.core.validator;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.fee.modules.accrual.domain.dto.StandardizedRecord;
import org.bsq.tms.fee.modules.accrual.domain.entity.FeeAccrualQualityIssue;
import org.bsq.tms.fee.modules.accrual.enums.IssueTypeEnum;
import org.bsq.tms.fee.modules.accrual.mapper.FeeAccrualQualityIssueMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 质量打标服务
 * 统一管理质量问题打标，处理参数缺失和数据质量问题
 * 
 * <p>核心功能：
 * <ul>
 *   <li>质量问题打标（多个问题用分号拼接）</li>
 *   <li>质量问题持久化</li>
 *   <li>更新计提状态为"待计提"，等待下一批次</li>
 *   <li>质量问题统计和分析</li>
 * </ul>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class QualityTagService {

    private final FeeAccrualQualityIssueMapper qualityIssueMapper;

    /**
     * 对标准化记录进行质量打标
     * 将质量问题列表转换为打标字符串（多个问题用分号拼接）
     *
     * @param record 标准化记录
     * @return 打标字符串
     */
    public String tagQualityIssues(StandardizedRecord record) {
        List<String> issues = record.getQualityIssues();
        
        if (issues == null || issues.isEmpty()) {
            return null;
        }

        // 去重
        List<String> uniqueIssues = issues.stream()
                .distinct()
                .collect(Collectors.toList());

        // 用分号拼接
        String taggedIssues = String.join(";", uniqueIssues);
        
        log.debug("质量打标: sourceDetailId={}, issueCount={}, tag={}", 
                record.getSourceDetailId(), uniqueIssues.size(), taggedIssues);

        return taggedIssues;
    }

    /**
     * 批量打标
     * 对多个标准化记录进行批量质量打标
     *
     * @param records 标准化记录列表
     * @return 有质量问题的记录数量
     */
    public int batchTag(List<StandardizedRecord> records) {
        log.info("开始批量质量打标: recordCount={}", records.size());

        int issueCount = 0;
        for (StandardizedRecord record : records) {
            if (record.getQualityIssues() != null && !record.getQualityIssues().isEmpty()) {
                String tag = tagQualityIssues(record);
                // 将打标结果存储到扩展字段中
                record.getExtFields().put("qualityTag", tag);
                issueCount++;
            }
        }

        log.info("批量质量打标完成: totalRecords={}, issueRecords={}, issueRate={}%",
                records.size(), issueCount,
                records.size() > 0 ? (issueCount * 100.0 / records.size()) : 0);

        return issueCount;
    }

    /**
     * 保存质量问题到数据库
     * 持久化质量问题记录，便于后续分析和处理
     *
     * @param taskId        任务ID
     * @param sourceType    源类型
     * @param record        标准化记录
     * @param issueType     问题类型
     * @return 保存的质量问题记录
     */
    @Transactional(rollbackFor = Exception.class)
    public FeeAccrualQualityIssue saveQualityIssue(String taskId, 
                                                    String sourceType, 
                                                    StandardizedRecord record, 
                                                    IssueTypeEnum issueType) {
        
        String qualityTag = tagQualityIssues(record);
        
        if (qualityTag == null) {
            log.debug("无质量问题，跳过保存: sourceDetailId={}", record.getSourceDetailId());
            return null;
        }

        FeeAccrualQualityIssue qualityIssue = new FeeAccrualQualityIssue();
        /*qualityIssue.setTaskId(taskId);
        qualityIssue.setSourceType(sourceType);
        qualityIssue.setSourceDetailId(record.getSourceDetailId());
        qualityIssue.setWarehouseCode(record.getWarehouseCode());
        qualityIssue.setBillingDate(record.getBillingDate());
        qualityIssue.setIssueType(issueType.getCode());
        qualityIssue.setIssueDescription(qualityTag);
        qualityIssue.setBusinessType(record.getBusinessType());
        qualityIssue.setOverseasSku(record.getOverseasSku());
        qualityIssue.setItemCode(record.getItemCode());
        qualityIssue.setCreatedTime(LocalDateTime.now());
        qualityIssue.setUpdatedTime(LocalDateTime.now());
        qualityIssue.setIsDeleted(0);*/

        qualityIssueMapper.insert(qualityIssue);
        
        log.debug("质量问题已保存: sourceDetailId={}, issueType={}, description={}", 
                record.getSourceDetailId(), issueType, qualityTag);

        return qualityIssue;
    }

    /**
     * 批量保存质量问题
     *
     * @param taskId     任务ID
     * @param sourceType 源类型
     * @param records    标准化记录列表
     * @param issueType  问题类型
     * @return 保存的质量问题记录数量
     */
    @Transactional(rollbackFor = Exception.class)
    public int batchSaveQualityIssues(String taskId, 
                                      String sourceType, 
                                      List<StandardizedRecord> records, 
                                      IssueTypeEnum issueType) {
        log.info("开始批量保存质量问题: taskId={}, recordCount={}", taskId, records.size());

        int savedCount = 0;
        for (StandardizedRecord record : records) {
            if (record.getQualityIssues() != null && !record.getQualityIssues().isEmpty()) {
                FeeAccrualQualityIssue saved = saveQualityIssue(taskId, sourceType, record, issueType);
                if (saved != null) {
                    savedCount++;
                }
            }
        }

        log.info("批量保存质量问题完成: taskId={}, savedCount={}", taskId, savedCount);
        return savedCount;
    }

    /**
     * 统计质量问题
     * 按问题类型统计质量问题分布
     *
     * @param records 标准化记录列表
     * @return 问题统计信息
     */
    public QualityStatistics analyzeQualityIssues(List<StandardizedRecord> records) {
        log.debug("开始统计质量问题: recordCount={}", records.size());

        QualityStatistics statistics = new QualityStatistics();
        statistics.setTotalRecords(records.size());

        int recordsWithIssues = 0;
        int totalIssueCount = 0;

        for (StandardizedRecord record : records) {
            List<String> issues = record.getQualityIssues();
            if (issues != null && !issues.isEmpty()) {
                recordsWithIssues++;
                totalIssueCount += issues.size();
            }
        }

        statistics.setRecordsWithIssues(recordsWithIssues);
        statistics.setTotalIssueCount(totalIssueCount);
        statistics.setIssueRate(records.size() > 0 ? (recordsWithIssues * 100.0 / records.size()) : 0);

        log.debug("质量问题统计完成: total={}, withIssues={}, issueRate={}%",
                records.size(), recordsWithIssues, statistics.getIssueRate());

        return statistics;
    }

    /**
     * 质量统计信息
     */
    public static class QualityStatistics {
        private int totalRecords;          // 总记录数
        private int recordsWithIssues;     // 有问题的记录数
        private int totalIssueCount;       // 总问题数
        private double issueRate;          // 问题率（%）

        // Getters and Setters
        public int getTotalRecords() { return totalRecords; }
        public void setTotalRecords(int totalRecords) { this.totalRecords = totalRecords; }

        public int getRecordsWithIssues() { return recordsWithIssues; }
        public void setRecordsWithIssues(int recordsWithIssues) { this.recordsWithIssues = recordsWithIssues; }

        public int getTotalIssueCount() { return totalIssueCount; }
        public void setTotalIssueCount(int totalIssueCount) { this.totalIssueCount = totalIssueCount; }

        public double getIssueRate() { return issueRate; }
        public void setIssueRate(double issueRate) { this.issueRate = issueRate; }

        @Override
        public String toString() {
            return String.format("QualityStatistics{totalRecords=%d, recordsWithIssues=%d, totalIssueCount=%d, issueRate=%.2f%%}",
                    totalRecords, recordsWithIssues, totalIssueCount, issueRate);
        }
    }
}
