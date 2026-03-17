package org.bsq.tms.fee.modules.accrual.service.impl;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.fee.common.enums.ArchiveStatusEnum;
import org.bsq.tms.fee.modules.accrual.domain.dto.AccrualTaskContext;
import org.bsq.tms.fee.modules.accrual.domain.dto.StandardizedRecord;
import org.bsq.tms.fee.modules.accrual.domain.entity.FeeAccrualSnapshot;
import org.bsq.tms.fee.modules.accrual.domain.entity.FeeWaitingAccrualSnapshot;
import org.bsq.tms.fee.modules.accrual.mapper.FeeWaitingAccrualSnapshotMapper;
import org.bsq.tms.fee.modules.accrual.service.FeeWaitingAccrualSnapshotService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 待计提数据宽表主表 Service实现类
 *
 * @author tms
 * @description 针对表【fee_waiting_accrual_snapshot(待计提数据宽表主表)】的数据库操作Service实现
 */
@Service
@Slf4j
public class FeeWaitingAccrualSnapshotServiceImpl extends ServiceImpl<FeeWaitingAccrualSnapshotMapper, FeeWaitingAccrualSnapshot>
        implements FeeWaitingAccrualSnapshotService {


    /**
     * 保存快照主表（按单据分组）
     *
     * <p>逻辑：
     * <ol>
     *   <li>按单据号（businessCode）分组</li>
     *   <li>每个单据生成一个快照主表</li>
     *   <li>合并同一单据的所有费用</li>
     *   <li>快照ID = 单据ID（从businessCode生成）</li>
     * </ol>
     *
     * @param processedRecords 处理后的记录
     * @param context          任务上下文
     * @return 快照ID到记录的映射
     */
    @Transactional(rollbackFor = Exception.class)
    public Map<Long, List<StandardizedRecord>> saveSnapshots(List<StandardizedRecord> processedRecords, AccrualTaskContext context) {
        log.info("开始保存快照主表: taskId={}, recordCount={}", context.getTaskId(), processedRecords.size());

        // 1. 按单据号分组
        Map<String, List<StandardizedRecord>> groupedByBusinessCode = processedRecords.stream()
                .collect(Collectors.groupingBy(r -> r.getBusinessCode() != null ?
                        r.getBusinessCode() + ":" + r.getBusinessType() : "UNKNOWN_" + System.nanoTime()));

        Map<Long, List<StandardizedRecord>> snapshotIdToRecords = new HashMap<>();
        int savedCount = 0;

        // 2. 逐单据生成快照
        for (Map.Entry<String, List<StandardizedRecord>> entry : groupedByBusinessCode.entrySet()) {
            String businessCode = entry.getKey();
            List<StandardizedRecord> records = entry.getValue();

            // 3. 归档标记
            archiveData(context, businessCode);

            try {
                // 4. 创建快照主表
                FeeWaitingAccrualSnapshot snapshot = createSnapshot(businessCode, records, context);
                Long snapshotId = 0L;
                // 5. 保存快照
                try {
                    this.baseMapper.insert(snapshot);
                    snapshotId = snapshot.getId();
                    savedCount++;
                    log.debug("快照保存成功: businessCode={}, snapshotId={}, totalAmount={}",
                            businessCode, snapshotId, snapshot.getTotalAmount());
                } catch (org.springframework.dao.DuplicateKeyException e) {
                    log.warn("快照已存在，跳过: businessCode={}, snapshotId={}", businessCode, snapshotId);
                }

                // 6. 记录映射关系
                snapshotIdToRecords.put(snapshotId, records);
            } catch (Exception e) {
                log.error("保存快照失败: businessCode={}", businessCode, e);
                // 继续处理下一个单据
            }
        }

        log.info("快照主表保存完成: totalSnapshots={}, savedCount={}",
                groupedByBusinessCode.size(), savedCount);

        return snapshotIdToRecords;
    }

    private void archiveData(AccrualTaskContext context, String businessCode) {
        boolean unknown = businessCode.contains("UNKNOWN");
        if (unknown) {
            this.baseMapper.update(new LambdaUpdateWrapper<FeeWaitingAccrualSnapshot>()
                    .like(FeeWaitingAccrualSnapshot::getBusinessCode, "UNKNOWN")
                    .eq(FeeWaitingAccrualSnapshot::getSourceType, context.getSourceType().getCode())
                    .ge(Objects.nonNull(context.getBillingDateStart()), FeeWaitingAccrualSnapshot::getBillingDate, context.getBillingDateStart())
                    .le(Objects.nonNull(context.getBillingDateEnd()), FeeWaitingAccrualSnapshot::getBillingDate, context.getBillingDateEnd())
                    .set(FeeWaitingAccrualSnapshot::getArchiveStatus, ArchiveStatusEnum.PENDING_ARCHIVE.getCode())
            );
        } else {
            String[] split = businessCode.split(":");
            this.baseMapper.update(new LambdaUpdateWrapper<FeeWaitingAccrualSnapshot>()
                    .eq(FeeWaitingAccrualSnapshot::getBusinessCode, split[0])
                    .eq(FeeWaitingAccrualSnapshot::getBusinessType, split[1])
                    .eq(FeeWaitingAccrualSnapshot::getSourceType, context.getSourceType().getCode())
                    .ge(Objects.nonNull(context.getBillingDateStart()), FeeWaitingAccrualSnapshot::getBillingDate, context.getBillingDateStart())
                    .le(Objects.nonNull(context.getBillingDateEnd()), FeeWaitingAccrualSnapshot::getBillingDate, context.getBillingDateEnd())
                    .set(FeeWaitingAccrualSnapshot::getArchiveStatus, ArchiveStatusEnum.PENDING_ARCHIVE.getCode())
            );
        }
    }

    /**
     * 创建快照主表
     * 合并同一单据的所有费用
     *
     * @param businessCode 单据号
     * @param records      该单据的所有记录
     * @param context      任务上下文
     * @return 快照对象
     */
    private FeeWaitingAccrualSnapshot createSnapshot(String businessCode,
                                                     List<StandardizedRecord> records,
                                                     AccrualTaskContext context) {
        FeeWaitingAccrualSnapshot snapshot = new FeeWaitingAccrualSnapshot();

        // 取第一条记录的基础信息
        StandardizedRecord firstRecord = records.get(0);

        // 快照基础信息
        String[] split = businessCode.split(":");
        snapshot.setBusinessCode(split[0]);
        snapshot.setTaskId(context.getTaskId());
        snapshot.setBillingDate(Date.from(firstRecord.getBillingDate().atStartOfDay(ZoneId.systemDefault()).toInstant()));
        snapshot.setBusinessType(firstRecord.getBusinessType());
        snapshot.setWarehouseCode(firstRecord.getWarehouseCode());
        snapshot.setSourceType(context.getSourceType().getCode());

        // 业务类型（取第一条的业务类型）
        snapshot.setBizTypeLevel1(firstRecord.getBizTypeLevel1());
        snapshot.setBizTypeLevel2(firstRecord.getBizTypeLevel2());
        snapshot.setBizTypeLevel3(firstRecord.getBizTypeLevel3());

        // 合并所有费用
        BigDecimal totalAmount = calculateTotalAmount(records);
        snapshot.setTotalAmount(totalAmount);

        // 币种（取第一条的币种）
        snapshot.setCurrency(firstRecord.getCurrency() != null ? firstRecord.getCurrency() : "USD");

        // 状态判断
        boolean hasIssues = records.stream().anyMatch(r -> !r.getQualityIssues().isEmpty());
        snapshot.setIssueFlag(hasIssues ? 1 : 0);

        // 完成时间
        snapshot.setCalcTime(Date.from(LocalDateTime.now().atZone(ZoneId.systemDefault()).toInstant()));

        // 备注
        snapshot.setRemark(String.format("单据号: %s, 明细数: %d", businessCode, records.size()));

        log.debug("创建快照: businessCode={}, totalAmount={}, currency={}, hasIssues={}",
                businessCode, totalAmount, snapshot.getCurrency(), hasIssues);

        return snapshot;
    }

    /**
     * 计算单据的总费用
     * 合并所有已分摊的费用
     *
     * @param records 单据的所有记录
     * @return 总费用
     */
    private BigDecimal calculateTotalAmount(List<StandardizedRecord> records) {
        BigDecimal totalAmount = BigDecimal.ZERO;

        for (StandardizedRecord record : records) {
            // 累加入库费
            if (record.getExtFields().containsKey("allocatedInboundFee")) {
                BigDecimal inboundFee = (BigDecimal) record.getExtFields().get("allocatedInboundFee");
                if (inboundFee != null) {
                    totalAmount = totalAmount.add(inboundFee);
                }
            }

            // 累加出库费
            if (record.getExtFields().containsKey("allocatedOutboundFee")) {
                BigDecimal outboundFee = (BigDecimal) record.getExtFields().get("allocatedOutboundFee");
                if (outboundFee != null) {
                    totalAmount = totalAmount.add(outboundFee);
                }
            }

            // 累加TOB尾程费
            if (record.getExtFields().containsKey("allocatedTobLogisticsFee")) {
                BigDecimal tobFee = (BigDecimal) record.getExtFields().get("allocatedTobLogisticsFee");
                if (tobFee != null) {
                    totalAmount = totalAmount.add(tobFee);
                }
            }

            // 累加易仓尾程费
            if (record.getExtFields().containsKey("allocatedEcangLogisticsFee")) {
                BigDecimal ecangLogisticsFee = (BigDecimal) record.getExtFields().get("allocatedEcangLogisticsFee");
                if (ecangLogisticsFee != null) {
                    totalAmount = totalAmount.add(ecangLogisticsFee);
                }
            }

            // 累加易仓履约费
            if (record.getExtFields().containsKey("allocatedEcangFulfillmentFee")) {
                BigDecimal ecangFulfillmentFee = (BigDecimal) record.getExtFields().get("allocatedEcangFulfillmentFee");
                if (ecangFulfillmentFee != null) {
                    totalAmount = totalAmount.add(ecangFulfillmentFee);
                }
            }
        }

        // 注意：这里只累加第一条记录的费用，避免重复累加
        // 如果多条明细共享同一笔费用（如整单费用），只在第一条记录累加

        // 实际上，应该累加每条记录的分摊费用
        // 上面的逻辑会累加所有记录的分摊费用，这是正确的

        return totalAmount;
    }
}
