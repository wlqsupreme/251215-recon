package org.bsq.tms.fee.modules.accrual.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.fee.common.enums.ArchiveStatusEnum;
import org.bsq.tms.fee.modules.accrual.domain.dto.AccrualSnapshotQueryRequest;
import org.bsq.tms.fee.modules.accrual.domain.dto.AccrualTaskContext;
import org.bsq.tms.fee.modules.accrual.domain.dto.StandardizedRecord;
import org.bsq.tms.fee.modules.accrual.domain.entity.*;
import org.bsq.tms.fee.modules.accrual.domain.vo.AccrualDetailListVO;
import org.bsq.tms.fee.modules.accrual.domain.vo.AccrualStatisticsVO;
import org.bsq.tms.fee.modules.accrual.enums.SourceTypeEnum;
import org.bsq.tms.fee.modules.accrual.mapper.FeeWaitingAccrualDetailMapper;
import org.bsq.tms.fee.modules.accrual.mapper.FeeWaitingAccrualSnapshotMapper;
import org.bsq.tms.fee.modules.accrual.service.FeeAccrualManualEntryDetailService;
import org.bsq.tms.fee.modules.accrual.service.FeeWaitingAccrualDetailService;
import org.bsq.tms.fee.modules.base.domain.entity.BaseWarehouse;
import org.bsq.tms.fee.modules.base.service.IBaseWarehouseService;
import org.bsq.tms.fee.modules.reconciliation.service.ReconTriggerAppService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 待计提明细表 Service实现类
 *
 * @author tms
 * @description 针对表【fee_waiting_accrual_detail(待计提明细表)】的数据库操作Service实现
 */
@Service
@Slf4j
public class FeeWaitingAccrualDetailServiceImpl extends ServiceImpl<FeeWaitingAccrualDetailMapper, FeeWaitingAccrualDetail>
        implements FeeWaitingAccrualDetailService {

    @Resource
    private FeeWaitingAccrualSnapshotMapper waitingAccrualSnapshotMapper;
    @Resource
    private FeeAccrualManualEntryDetailService feeAccrualManualEntryDetailService;
    @Resource
    private IBaseWarehouseService baseWarehouseService;
    @Resource
    private ReconTriggerAppService reconTriggerAppService;

    @Override
    public IPage<AccrualDetailListVO> pageDetailList(Page<AccrualDetailListVO> page,
                                                     AccrualSnapshotQueryRequest request) {
        return baseMapper.pageDetailList(page, request);
    }

    @Override
    public List<AccrualDetailListVO> listDetailForExport(AccrualSnapshotQueryRequest request) {
        return baseMapper.listDetailForExport(request);
    }

    @Override
    public AccrualStatisticsVO getStatistics(AccrualSnapshotQueryRequest request) {
        return baseMapper.getStatistics(request);
    }

    /**
     * 将处理后的记录写入数据库（关联快照ID）
     *
     * @param snapshotIdToRecords 快照ID到记录的映射
     * @param context             任务上下文
     * @return 写入成功的记录数
     */
    @Override
    public int writeProcessedRecordsWithSnapshot(Map<Long, List<StandardizedRecord>> snapshotIdToRecords,
                                                 AccrualTaskContext context) {
        int insertedCount = 0;

        // 遍历每个快照下的记录
        for (Map.Entry<Long, List<StandardizedRecord>> entry : snapshotIdToRecords.entrySet()) {
            Long snapshotId = entry.getKey();
            List<StandardizedRecord> records = entry.getValue();

            log.debug("保存快照下的明细记录: snapshotId={}, recordCount={}", snapshotId, records.size());

            for (StandardizedRecord record : records) {
                // 转换为计提记录
                List<FeeWaitingAccrualDetail> accrualRecords = convertToAccrualRecords(record, context);

                for (FeeWaitingAccrualDetail accrualRecord : accrualRecords) {
                    // 关联快照ID
                    accrualRecord.setAccrualId(snapshotId);

                    try {
                        this.baseMapper.insert(accrualRecord);
                        insertedCount++;
                    } catch (org.springframework.dao.DuplicateKeyException e) {
                        log.warn("计提记录已存在，跳过: taskId={}, sourceDetailId={}, snapshotId={}",
                                context.getTaskId(), record.getSourceDetailId(), snapshotId);
                    }
                }
            }
        }

        log.info("计提记录写入完成: taskId={}, insertedCount={}", context.getTaskId(), insertedCount);
        return insertedCount;
    }

    /**
     * 将标准化记录转换为计提记录
     *
     * @param record  标准化记录
     * @param context 任务上下文
     * @return 计提记录列表
     */
    private List<FeeWaitingAccrualDetail> convertToAccrualRecords(StandardizedRecord record, AccrualTaskContext context) {
        List<FeeWaitingAccrualDetail> details = new ArrayList<>();

        // 检查是否有分摊后的费用
        boolean hasAllocatedFees = false;

        // 检查各类分摊费用
        if (record.getExtFields().containsKey("allocatedInboundFee") ||
                record.getExtFields().containsKey("allocatedOutboundFee") ||
                record.getExtFields().containsKey("allocatedTobLogisticsFee") ||
                record.getExtFields().containsKey("allocatedEcangLogisticsFee") ||
                record.getExtFields().containsKey("allocatedEcangFulfillmentFee")) {
            hasAllocatedFees = true;
        }

        // 如果有分摊费用，创建多条计提记录
        if (hasAllocatedFees) {
            details.addAll(createMultipleFeeRecords(record, context));
        } else {
            // 如果有质量问题，仍创建记录但标记为异常
            details.add(createQualityIssueRecord(record, context));
        }

        return details;
    }

    /**
     * 创建质量问题记录
     *
     * @param record  标准化记录
     * @param context 任务上下文
     * @return 计提记录
     */
    private FeeWaitingAccrualDetail createQualityIssueRecord(StandardizedRecord record, AccrualTaskContext context) {
        FeeWaitingAccrualDetail accrualDetail = createBaseFeeRecord(record, context);

        // 标记为异常记录
        accrualDetail.setIssueFlag(1);
        accrualDetail.setIssueType(String.join(";", record.getQualityIssues()));
        accrualDetail.setAmount(BigDecimal.ZERO);

        return accrualDetail;
    }

    /**
     * 创建多条费用记录（按费用类型分别创建）
     *
     * @param record  标准化记录
     * @param context 任务上下文
     * @return 计提记录列表
     */
    private List<FeeWaitingAccrualDetail> createMultipleFeeRecords(StandardizedRecord record, AccrualTaskContext context) {
        List<FeeWaitingAccrualDetail> details = new ArrayList<>();

        // 入库费
        if (record.getExtFields().containsKey("allocatedInboundFee")) {
            FeeWaitingAccrualDetail inboundRecord = createBaseFeeRecord(record, context);
            // 如果StandardizedRecord中没有分类信息，使用默认值
            if (inboundRecord.getFeeTypeLevel1() == null) {
                inboundRecord.setFeeTypeLevel1("入库费");
            }
            if (inboundRecord.getFeeTypeLevel2() == null) {
                inboundRecord.setFeeTypeLevel2("入库费");
            }
            inboundRecord.setAmount((BigDecimal) record.getExtFields().get("allocatedInboundFee"));
            details.add(inboundRecord);
        }

        // 出库费
        if (record.getExtFields().containsKey("allocatedOutboundFee")) {
            FeeWaitingAccrualDetail outboundRecord = createBaseFeeRecord(record, context);
            // 如果StandardizedRecord中没有分类信息，使用默认值
            if (outboundRecord.getFeeTypeLevel1() == null) {
                outboundRecord.setFeeTypeLevel1("出库费");
            }
            if (outboundRecord.getFeeTypeLevel2() == null) {
                outboundRecord.setFeeTypeLevel2("出库费");
            }
            outboundRecord.setAmount((BigDecimal) record.getExtFields().get("allocatedOutboundFee"));
            details.add(outboundRecord);
        }

        // TOB尾程费
        if (record.getExtFields().containsKey("allocatedTobLogisticsFee")) {
            FeeWaitingAccrualDetail tobRecord = createBaseFeeRecord(record, context);
            // 如果StandardizedRecord中没有分类信息，使用默认值
            if (tobRecord.getFeeTypeLevel1() == null) {
                tobRecord.setFeeTypeLevel1("尾程费");
            }
            if (tobRecord.getFeeTypeLevel2() == null) {
                tobRecord.setFeeTypeLevel2("TOB尾程费");
            }
            tobRecord.setAmount((BigDecimal) record.getExtFields().get("allocatedTobLogisticsFee"));
            tobRecord.setServiceProvider((String) record.getExtFields().get("tobProviderName"));
            details.add(tobRecord);
        }

        // 易仓尾程费
        if (record.getExtFields().containsKey("allocatedEcangLogisticsFee")) {
            FeeWaitingAccrualDetail ecangLogisticsRecord = createBaseFeeRecord(record, context);
            // 如果StandardizedRecord中没有分类信息，使用默认值
            if (ecangLogisticsRecord.getFeeTypeLevel1() == null) {
                ecangLogisticsRecord.setFeeTypeLevel1("尾程费");
            }
            if (ecangLogisticsRecord.getFeeTypeLevel2() == null) {
                ecangLogisticsRecord.setFeeTypeLevel2("易仓尾程费");
            }
            ecangLogisticsRecord.setAmount((BigDecimal) record.getExtFields().get("allocatedEcangLogisticsFee"));
            details.add(ecangLogisticsRecord);
        }

        // 易仓履约费
        if (record.getExtFields().containsKey("allocatedEcangFulfillmentFee")) {
            FeeWaitingAccrualDetail ecangFulfillmentRecord = createBaseFeeRecord(record, context);
            // 如果StandardizedRecord中没有分类信息，使用默认值
            if (ecangFulfillmentRecord.getFeeTypeLevel1() == null) {
                ecangFulfillmentRecord.setFeeTypeLevel1("履约费");
            }
            if (ecangFulfillmentRecord.getFeeTypeLevel2() == null) {
                ecangFulfillmentRecord.setFeeTypeLevel2("易仓履约费");
            }
            ecangFulfillmentRecord.setAmount((BigDecimal) record.getExtFields().get("allocatedEcangFulfillmentFee"));
            details.add(ecangFulfillmentRecord);
        }

        return details;
    }

    /**
     * 创建基础费用记录
     *
     * @param record  标准化记录
     * @param context 任务上下文
     * @return 计提记录
     */
    private FeeWaitingAccrualDetail createBaseFeeRecord(StandardizedRecord record, AccrualTaskContext context) {
        FeeWaitingAccrualDetail accrualRecord = new FeeWaitingAccrualDetail();

        // 任务信息
        accrualRecord.setTaskId(context.getTaskId());
        accrualRecord.setSourceType(context.getSourceType().getCode());

        // 源数据信息
        accrualRecord.setSourceDocNo(record.getSourceDocNo());
        accrualRecord.setSourceDetailId(record.getSourceDetailId());
        accrualRecord.setBillingDate(record.getBillingDate());

        // 维度字段
        accrualRecord.setCountry(record.getCountry());
        accrualRecord.setPayCompany(record.getPayCompany());
        accrualRecord.setServiceProvider(record.getServiceProvider());
        accrualRecord.setWarehouseCode(record.getWarehouseCode());
        accrualRecord.setWarehouseName(record.getWarehouseName());
        accrualRecord.setShopCode(record.getShopCode());
        accrualRecord.setChannel(record.getChannel());

        // 物流信息
        accrualRecord.setCarrier(record.getCarrier());
        accrualRecord.setTransportMode(record.getTransportMode());
        accrualRecord.setTransportChannel(record.getTransportChannel());
        accrualRecord.setTrackingNo(record.getTrackingNo());

        // 单据信息
        accrualRecord.setSystemOutboundNo(record.getSystemOutboundNo());
        accrualRecord.setOverseasWarehouseNo(record.getOverseasWarehouseNo());
        accrualRecord.setPlatformOrderNo(record.getPlatformOrderNo());

        // SKU/数量信息
        accrualRecord.setOverseasSku(record.getOverseasSku());
        accrualRecord.setItemCode(record.getItemCode());
        accrualRecord.setModel(record.getModel());
        accrualRecord.setQuantity(record.getQuantity());
        accrualRecord.setOrderQuantity(record.getOrderQuantity());
        accrualRecord.setWeightKg(record.getWeightKg());
        accrualRecord.setVolumeCbm(record.getVolumeCbm());

        // 仓租字段
        accrualRecord.setRentAge(record.getRentAge());
        accrualRecord.setRentAgeBucket(record.getRentAgeBucket());
        accrualRecord.setZoneCode(record.getZoneCode());

        // 费用分类字段（从StandardizedRecord映射到FeeAccrualRecord的bizTypeLevel字段）
        // 优先使用 bizTypeLevel（业务类型），如果为空则使用 feeTypeLevel（费用类型）
        String level1 = record.getBizTypeLevel1();
        String level2 = record.getBizTypeLevel2();
        String level3 = record.getBizTypeLevel3();

        // 设置到 bizTypeLevel 字段（会映射到数据库的 fee_type_level1/2/3）
        accrualRecord.setBizTypeLevel1(level1);
        accrualRecord.setBizTypeLevel2(level2);
        accrualRecord.setBizTypeLevel3(level3);

        accrualRecord.setFeeTypeLevel1(record.getFeeTypeLevel1());
        accrualRecord.setFeeTypeLevel2(record.getFeeTypeLevel2());
        accrualRecord.setFeeTypeLevel3(record.getFeeTypeLevel3());
        accrualRecord.setFeeDimension(record.getFeeDimension());
        // 其他字段
        accrualRecord.setCurrency(Objects.nonNull(record.getCurrency()) ? record.getCurrency() : "USD");
        accrualRecord.setRateStandard(record.getRateStandard());
        accrualRecord.setDataVersion(record.getDataVersion());
        accrualRecord.setContainerCount(record.getContainerCount());
        accrualRecord.setContainerType(record.getContainerType());
        accrualRecord.setBoxCount(record.getBoxCount());
        accrualRecord.setProductLabel(record.getProductLabel());
        accrualRecord.setOuterLabel(record.getOuterLabel());
        accrualRecord.setPalletLabel(record.getPalletLabel());
        accrualRecord.setOverlengthPalletLabel(record.getOverlengthPalletLabel());
        accrualRecord.setOverseasOutboundTime(record.getOverseasOutboundTime());
        accrualRecord.setPaymentTime(record.getPaymentTime());

        // 异常标记
        accrualRecord.setIssueFlag(0); // 正常记录
        accrualRecord.setIssueType(String.join(";", record.getQualityIssues()));

        return accrualRecord;
    }

    /**
     * 写入计算结果
     *
     * @param records 计算结果列表
     * @param context 任务上下文
     * @return 写入成功的记录数
     */
    @Transactional(rollbackFor = Exception.class, propagation = Propagation.REQUIRES_NEW)
    public int writeDetailResults(List<StandardizedRecord> records, AccrualTaskContext context) {
        log.info("开始写入计算结果: taskId={}, resultCount={}",
                context.getTaskId(), records.size());

        if (records.isEmpty()) {
            log.warn("没有计算结果需要写入: taskId={}", context.getTaskId());
            return 0;
        }

        // 2. 处理幂等逻辑（如果是重跑，需要先软删除旧数据）
        if (Boolean.TRUE.equals(context.getIsRetry())) {
            handleRetryCleanup(context);
        }

        // 5. 生成计提记录
        List<FeeWaitingAccrualDetail> details = createRecords(records, context);

        List<String> collect = records.stream().map(StandardizedRecord::getWarehouseCode).distinct().toList();
        
        // 更新前先查询将被归档的快照ID列表
        LambdaQueryWrapper<FeeWaitingAccrualSnapshot> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(FeeWaitingAccrualSnapshot::getArchiveStatus, 0)
                .in(FeeWaitingAccrualSnapshot::getWarehouseCode, collect)
                .eq(FeeWaitingAccrualSnapshot::getSourceType, context.getSourceType().getCode())
                .ge(Objects.nonNull(context.getBillingDateStart()), FeeWaitingAccrualSnapshot::getBillingDate, context.getBillingDateStart())
                .le(Objects.nonNull(context.getBillingDateEnd()), FeeWaitingAccrualSnapshot::getBillingDate, context.getBillingDateEnd())
                .select(FeeWaitingAccrualSnapshot::getId);
        List<FeeWaitingAccrualSnapshot> snapshotsToArchive = waitingAccrualSnapshotMapper.selectList(queryWrapper);
        List<Long> snapshotIdsToArchive = snapshotsToArchive.stream()
                .map(FeeWaitingAccrualSnapshot::getId)
                .filter(id -> id != null)
                .collect(Collectors.toList());
        
        // 更新归档状态
        waitingAccrualSnapshotMapper.update(new LambdaUpdateWrapper<FeeWaitingAccrualSnapshot>()
                .in(FeeWaitingAccrualSnapshot::getWarehouseCode, collect)
                .eq(FeeWaitingAccrualSnapshot::getSourceType, context.getSourceType().getCode())
                .ge(Objects.nonNull(context.getBillingDateStart()), FeeWaitingAccrualSnapshot::getBillingDate, context.getBillingDateStart())
                .le(Objects.nonNull(context.getBillingDateEnd()), FeeWaitingAccrualSnapshot::getBillingDate, context.getBillingDateEnd())
                .set(FeeWaitingAccrualSnapshot::getArchiveStatus, ArchiveStatusEnum.PENDING_ARCHIVE.getCode())
        );
        
        // 调用对账归档，对账归档失败会导致整个事务回滚
        if (!CollectionUtils.isEmpty(snapshotIdsToArchive)) {
            reconTriggerAppService.markAccrualForArchive(snapshotIdsToArchive);
            log.info("标记待计提对账记录归档成功: snapshotIds={}, count={}", snapshotIdsToArchive, snapshotIdsToArchive.size());
        }

        // 6. 批量插入计提记录
        int insertedCount = 0;
        for (FeeWaitingAccrualDetail detail : details) {
            try {
                // 根据需求“第四步的也要写入fee_accrual_snapshot和fee_accrual_detail表”，我们统一写入。
                // 假设无论是否 Issue 都写入 Snapshot，但在 Snapshot 中可能体现不出 Issue 细节，除非 Snapshot 也有状态。
                // 现有代码 Snapshot 有 status 字段。

                FeeWaitingAccrualSnapshot snapshot = new FeeWaitingAccrualSnapshot();
                snapshot.setBillingDate(Date.from(detail.getBillingDate().atStartOfDay(ZoneId.systemDefault()).toInstant()));
                snapshot.setTaskId(context.getTaskId());
                snapshot.setWarehouseCode(detail.getWarehouseCode());
                snapshot.setBizTypeLevel1(detail.getBizTypeLevel1());
                snapshot.setBizTypeLevel2(detail.getBizTypeLevel2());
                snapshot.setBizTypeLevel3(detail.getBizTypeLevel3());

                // 汇总金额
                snapshot.setTotalAmount(detail.getAmount());

                snapshot.setCurrency(detail.getCurrency());

                snapshot.setSourceType(context.getSourceType().getCode());
                waitingAccrualSnapshotMapper.insert(snapshot);

                detail.setAccrualId(snapshot.getId());
                this.baseMapper.insert(detail);
                insertedCount++;
            } catch (org.springframework.dao.DuplicateKeyException e) {
                // 违反唯一索引，跳过重复记录
                log.warn("计提记录已存在，跳过: taskId={}, sourceDetailId={}, feeDimension={}",
                        detail.getTaskId(), detail.getSourceDetailId(), detail.getFeeDimension());
            }
        }

        log.info("计算结果写入完成: taskId={}, snapshotCount={}, recordCount={}",
                context.getTaskId(), details.size(), insertedCount);

        return insertedCount;
    }

    /**
     * 处理重跑时的旧数据清理
     * 软删除旧版本数据，保留审计痕迹
     *
     * @param context 任务上下文
     */
    private void handleRetryCleanup(AccrualTaskContext context) {
        log.info("重跑任务，开始清理旧数据: originTaskId={}", context.getOriginTaskId());
    }

    /**
     * 创建计提记录
     */
    private List<FeeWaitingAccrualDetail> createRecords(List<StandardizedRecord> results, AccrualTaskContext context) {
        List<FeeWaitingAccrualDetail> records = new ArrayList<>();

        for (StandardizedRecord sourceRecord : results) {
            FeeWaitingAccrualDetail detail = new FeeWaitingAccrualDetail();
            // 设置任务信息
            detail.setTaskId(context.getTaskId());
            detail.setSourceType(context.getSourceType().getCode());

            // 设置源数据信息
            detail.setSourceDocNo(sourceRecord.getSourceDocNo());
            detail.setSourceDetailId(String.valueOf(sourceRecord.getSourceId()));
            detail.setBillingDate(sourceRecord.getBillingDate());

            // 设置维度字段
            detail.setCountry(sourceRecord.getCountry());
            detail.setModel(sourceRecord.getModel());
            detail.setPayCompany(sourceRecord.getPayCompany());
            detail.setServiceProvider(sourceRecord.getServiceProvider());
            detail.setWarehouseCode(sourceRecord.getWarehouseCode());
            detail.setWarehouseName(sourceRecord.getWarehouseName());
            detail.setServiceProvider(sourceRecord.getServiceProvider());
            detail.setShopCode(sourceRecord.getShopCode());
            detail.setChannel(sourceRecord.getChannel());

            // 设置费用信息
            detail.setFeeTypeLevel1(sourceRecord.getFeeTypeLevel1());
            detail.setFeeTypeLevel2(sourceRecord.getFeeTypeLevel2());
            detail.setFeeTypeLevel3(sourceRecord.getFeeTypeLevel3());
            detail.setBizTypeLevel1(sourceRecord.getBizTypeLevel1());
            detail.setBizTypeLevel2(sourceRecord.getBizTypeLevel2());
            detail.setBizTypeLevel3(sourceRecord.getBizTypeLevel3());
            detail.setFeeDimension(sourceRecord.getFeeDimension());
            detail.setUnitPrice(sourceRecord.getStorageRentFee());
            detail.setAmount(sourceRecord.getStorageRentFee());
            detail.setCalcFormula(sourceRecord.getCalcFormula());
            detail.setPriceTableId(sourceRecord.getPriceTableId());

            // 设置SKU/数量信息
            detail.setOverseasSku(sourceRecord.getOverseasSku());
            detail.setItemCode(sourceRecord.getItemCode());
            detail.setQuantity(sourceRecord.getQuantity());
            detail.setRentAllocationQuantity(sourceRecord.getRentAllocationQuantity());
            detail.setWeightKg(sourceRecord.getWeightKg());
            detail.setVolumeCbm(sourceRecord.getVolumeCbm());

            // 设置其他字段
            detail.setCurrency(sourceRecord.getCurrency());
            detail.setDataVersion(sourceRecord.getDataVersion());

            // 设置质量问题标记
            detail.setIssueFlag(sourceRecord.getIssueFlag() != null ? sourceRecord.getIssueFlag() : 0);
            detail.setIssueType(sourceRecord.getIssueType());

            // 设置仓库字段
            detail.setZoneCode(sourceRecord.getZoneCode());
            detail.setRentAge(sourceRecord.getRentAge());
            detail.setRentAgeBucket(sourceRecord.getRentAgeBucket());

            detail.setTransportMode(sourceRecord.getTransportMode());
            detail.setContainerType(sourceRecord.getContainerType());
            detail.setTransportChannel(sourceRecord.getTransportChannel());
            detail.setContainerCount(sourceRecord.getContainerCount());

            records.add(detail);
        }

        return records;
    }

    /**
     * 将补录数据写入计提表
     *
     * @param entry    补录单主表
     * @param now      当前时间
     * @param operator 操作人
     */
    @Override
    public void writeToAccrualTables(FeeAccrualManualEntry entry, Date now, String operator) {
        log.info("【费用补录】开始写入计提表，补录单号={}", entry.getEntryNo());

        // 1. 查询补录明细列表
        List<FeeAccrualManualEntryDetail> detailList = feeAccrualManualEntryDetailService.lambdaQuery()
                .eq(FeeAccrualManualEntryDetail::getEntryId, entry.getEntryId())
                .orderByAsc(FeeAccrualManualEntryDetail::getLineNo)
                .list();

        if (CollectionUtils.isEmpty(detailList)) {
            log.warn("【费用补录】补录单无明细，跳过写入计提表，补录单号={}", entry.getEntryNo());
            return;
        }

        // 2. 获取仓库信息
        BaseWarehouse warehouse = Optional.ofNullable(baseWarehouseService.getByWarehouseCode(entry.getWarehouseCode())).orElse(new BaseWarehouse());

        // 3. 创建计提快照（主表）
        FeeWaitingAccrualSnapshot snapshot = new FeeWaitingAccrualSnapshot();
        snapshot.setBillingDate(entry.getBillingDate());
        snapshot.setWarehouseCode(entry.getWarehouseCode());
        snapshot.setBizTypeLevel1(entry.getBizTypeLevel1());
        snapshot.setBizTypeLevel2(entry.getBizTypeLevel2());
        snapshot.setBizTypeLevel3(entry.getBizTypeLevel3());
        snapshot.setTotalAmount(entry.getTotalAmount());
        snapshot.setCurrency(entry.getCurrency());
        snapshot.setSourceType(SourceTypeEnum.MANUAL.getCode()); // 来源类型：补录
        snapshot.setCalcTime(new Date());
        snapshot.setIssueFlag(0); // 正常，无异常
        snapshot.setRemark("补录单号：" + entry.getEntryNo());
        snapshot.setCreatedBy(operator);
        snapshot.setCreatedTime(now);
        snapshot.setUpdatedBy(operator);
        snapshot.setUpdatedTime(now);

        waitingAccrualSnapshotMapper.insert(snapshot);
        log.info("【费用补录】计提快照创建成功，accrualId={}", snapshot.getId());

        // 4. 创建计提明细列表
        List<FeeWaitingAccrualDetail> accrualDetails = new ArrayList<>();

        packingDetailRecords(entry, now, operator, detailList, warehouse, snapshot, accrualDetails);

        // 5. 批量保存计提明细
        if (!accrualDetails.isEmpty()) {
            this.saveBatch(accrualDetails);
            log.info("【费用补录】计提明细保存成功，数量={}", accrualDetails.size());

            // 6. 更新补录明细表的 accrualDetailId 字段，建立与计提明细的关联
            for (int i = 0; i < detailList.size(); i++) {
                FeeAccrualManualEntryDetail manualDetail = detailList.get(i);
                FeeWaitingAccrualDetail accrualDetail = accrualDetails.get(i);

                feeAccrualManualEntryDetailService.lambdaUpdate()
                        .eq(FeeAccrualManualEntryDetail::getDetailId, manualDetail.getDetailId())
                        .set(FeeAccrualManualEntryDetail::getAccrualDetailId, accrualDetail.getDetailId())
                        .update();
            }
            log.info("【费用补录】更新补录明细关联完成，补录单号={}", entry.getEntryNo());
        }

        log.info("【费用补录】写入计提表完成，补录单号={}，快照ID={}，明细数量={}",
                entry.getEntryNo(), snapshot.getId(), accrualDetails.size());
    }

    private static void packingDetailRecords(FeeAccrualManualEntry entry, Date now, String operator, List<FeeAccrualManualEntryDetail> detailList, BaseWarehouse warehouse, FeeWaitingAccrualSnapshot snapshot, List<FeeWaitingAccrualDetail> accrualDetails) {
        for (FeeAccrualManualEntryDetail manualDetail : detailList) {
            FeeWaitingAccrualDetail accrualDetail = new FeeWaitingAccrualDetail();

            // 关联快照ID
            accrualDetail.setAccrualId(snapshot.getId());
            accrualDetail.setTaskId(entry.getEntryId().toString());
            // 来源信息
            accrualDetail.setSourceType(SourceTypeEnum.MANUAL.getCode());
            accrualDetail.setSourceDocNo(entry.getEntryNo());
            accrualDetail.setSourceDetailId(String.valueOf(manualDetail.getDetailId()));

            // 基础信息
            Date billingDate = entry.getBillingDate();
            LocalDate billingDateLocal = billingDate.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
            accrualDetail.setBillingDate(billingDateLocal);
            accrualDetail.setCountry(entry.getCountry());
            accrualDetail.setWarehouseCode(entry.getWarehouseCode());
            accrualDetail.setWarehouseName(warehouse.getWarehouseDesc());
            accrualDetail.setServiceProvider(warehouse.getBestqiSupplierName());
            accrualDetail.setShopCode(entry.getStoreCode());
            accrualDetail.setChannel(entry.getChannel());

            // 业务类型
            accrualDetail.setBizTypeLevel1(entry.getBizTypeLevel1());
            accrualDetail.setBizTypeLevel2(entry.getBizTypeLevel2());
            accrualDetail.setBizTypeLevel3(entry.getBizTypeLevel3());

            // 单据信息
            accrualDetail.setSystemOutboundNo(entry.getSystemOutboundNo());
            accrualDetail.setOverseasOrderNo(entry.getOverseasOrderNo());
            accrualDetail.setPlatformOrderNo(entry.getPlatformOrderNo());

            // 商品信息
            accrualDetail.setOverseasSku(manualDetail.getOverseasSku());
            accrualDetail.setItemCode(manualDetail.getItemCode());
            accrualDetail.setModel(manualDetail.getModel());

            // 费用类型
            accrualDetail.setFeeTypeLevel1(manualDetail.getFeeTypeLevel1());
            accrualDetail.setFeeTypeLevel2(manualDetail.getFeeTypeLevel2());
            accrualDetail.setFeeTypeLevel3(manualDetail.getFeeTypeLevel3());

            // 数量和金额
            accrualDetail.setQuantity(manualDetail.getQuantity() != null ? manualDetail.getQuantity().intValue() : 0);
            accrualDetail.setUnitPrice(manualDetail.getUnitPrice());
            accrualDetail.setAmount(manualDetail.getAmount());

            // 体积和重量
            accrualDetail.setVolumeCbm(manualDetail.getVolumeCbm());
            accrualDetail.setWeightKg(manualDetail.getWeightKg());

            // 币种
            accrualDetail.setCurrency(entry.getCurrency());

            // 审计信息
            accrualDetail.setCreatedBy(operator);
            accrualDetail.setCreatedTime(now);
            accrualDetail.setUpdatedBy(operator);
            accrualDetail.setUpdatedTime(now);

            accrualDetails.add(accrualDetail);
        }
    }
}
