package org.bsq.tms.fee.job;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.xxl.job.core.biz.model.ReturnT;
import com.xxl.job.core.handler.annotation.XxlJob;
import com.xxl.job.core.log.XxlJobLogger;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.bsq.tms.common.service.ICustomerJobTaskService;
import org.bsq.tms.common.service.IJobTaskInfoService;
import org.bsq.tms.common.task.entity.JobTaskInfo;
import org.bsq.tms.common.task.vo.JobTaskDefinition;
import org.bsq.tms.fee.common.enums.ManualEntryEnums;
import org.bsq.tms.fee.common.util.SmartStringUtil;
import org.bsq.tms.fee.modules.accrual.core.engine.UnifiedAccrualProcessingEngine;
import org.bsq.tms.fee.modules.accrual.core.normalize.DataNormalizer;
import org.bsq.tms.fee.modules.accrual.core.router.BusinessTypeRouter;
import org.bsq.tms.fee.modules.accrual.core.stage.DataStager;
import org.bsq.tms.fee.modules.accrual.domain.dto.AccrualTaskContext;
import org.bsq.tms.fee.modules.accrual.domain.dto.StandardizedRecord;
import org.bsq.tms.fee.modules.accrual.domain.entity.FeeAccrualManualEntry;
import org.bsq.tms.fee.modules.accrual.domain.entity.FeeAccrualManualEntryDetail;
import org.bsq.tms.fee.modules.accrual.enums.BusinessTypeEnum;
import org.bsq.tms.fee.modules.accrual.enums.SourceTypeEnum;
import org.bsq.tms.fee.modules.accrual.enums.TriggerModeEnum;
import org.bsq.tms.fee.modules.accrual.processor.rent.RentDataMapper;
import org.bsq.tms.fee.modules.accrual.schedule.AccrualScheduler;
import org.bsq.tms.fee.modules.accrual.service.FeeAccrualManualEntryDetailService;
import org.bsq.tms.fee.modules.accrual.service.FeeAccrualManualEntryService;
import org.bsq.tms.fee.modules.accrual.service.FeeWaitingAccrualDetailService;
import org.bsq.tms.fee.modules.accrual.service.FeeWaitingAccrualSnapshotService;
import org.bsq.tms.fee.modules.base.domain.entity.BaseCountry;
import org.bsq.tms.fee.modules.base.domain.entity.BaseSystemGoodsModelRelation;
import org.bsq.tms.fee.modules.base.domain.entity.BaseTransportMode;
import org.bsq.tms.fee.modules.base.domain.entity.BaseWarehouse;
import org.bsq.tms.fee.modules.base.mapper.BaseCountryMapper;
import org.bsq.tms.fee.modules.base.mapper.BaseSystemGoodsModelRelationMapper;
import org.bsq.tms.fee.modules.base.mapper.BaseTransportModeMapper;
import org.bsq.tms.fee.modules.base.mapper.BaseWarehouseMapper;
import org.jeecg.bestqi.UserContext;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * @author: William
 * @description:
 * @date: 2025/12/6
 */
@Component
@Slf4j
@RequiredArgsConstructor
public class FeeWaitingAccrualJob {

    private final IJobTaskInfoService jobTaskInfoService;

    private final DataStager dataStager;
    private final DataNormalizer dataNormalizer;
    private final FeeAccrualManualEntryService manualEntryService;
    private final FeeAccrualManualEntryDetailService manualEntryDetailService;
    private final UnifiedAccrualProcessingEngine unifiedAccrualProcessingEngine;
    private final BaseTransportModeMapper transportModeMapper;
    private final BaseWarehouseMapper warehouseMapper;
    private final BaseCountryMapper baseCountryMapper;

    private final RentDataMapper rentDataMapper;
    private final BusinessTypeRouter businessTypeRouter;
    private final FeeWaitingAccrualSnapshotService feeWaitingAccrualSnapshotService;
    private final FeeWaitingAccrualDetailService feeWaitingAccrualDetailService;

    private final BaseSystemGoodsModelRelationMapper baseSystemGoodsModelRelationMapper;

    @XxlJob("execFeeWaitingAccrualJob")
    public ReturnT<String> execFeeWaitingAccrualJob(String param) {
        XxlJobLogger.log("开始执行待计提数据同步任务");
        jobTaskInfoService.invoke(new JobTaskDefinition("fee_waiting_accrual_task", "待计提数据同步任务"),
                param, new FeeWaitingAccrualJobTask());
        XxlJobLogger.log("开始执行待计提数据同步任务");
        return ReturnT.SUCCESS;
    }

    class FeeWaitingAccrualJobTask implements ICustomerJobTaskService {
        @Override
        public void invoke(JobTaskDefinition taskDefinition, String json, JobTaskInfo taskInfo) {
            // 解析参数：计费日期（可选，默认为前一天）
            LocalDate billingDate;
            if (StringUtils.isNotBlank(json)) {
                // 支持手动指定日期，格式：yyyy-MM-dd
                billingDate = LocalDate.parse(json.trim());
                XxlJobLogger.log("使用指定计费日期: {}", billingDate);
            } else {
                // 默认计提前一天的数据
                billingDate = LocalDate.now().minusDays(1);
                XxlJobLogger.log("使用默认计费日期（前一天）: {}", billingDate);
            }

            //Arrays.stream(SourceTypeEnum.values()).filter(sourceType -> sourceType == SourceTypeEnum.RENT).forEach(sourceType -> {
            Arrays.stream(SourceTypeEnum.values()).forEach(sourceType -> {
                AccrualTaskContext context = new AccrualTaskContext();
                // 构建任务内容
                buildTaskContent(billingDate, context, sourceType);

                log.info("========== 开始执行待计提任务 ==========");
                log.info("待计提计提 - 计费日期: {} 计提类型: {}", billingDate, sourceType.getName());
                XxlJobLogger.log("待计提 - 计费日期: {}", billingDate);

                // 执行任务
                executeTask(context);

                log.info("========== 结束执行待计提任务 ==========");
            });
        }


    }

    public void executeTask(AccrualTaskContext context) {
        // 1. 数据抽取
        log.info("[{}] 步骤1/5: 数据抽取", context.getTaskId());
        List<Map<String, Object>> rawData = dataStager.extractData(context);

        // 2. 字段标准化
        log.info("[{}] 步骤2/5: 字段标准化", context.getTaskId());

        SourceTypeEnum sourceType = context.getSourceType();
        if (sourceType == SourceTypeEnum.OUTBOUND) {
            inboundAndOutbound(context, rawData);
        } else if (sourceType == SourceTypeEnum.RENT) {
            List<StandardizedRecord> standardizedRecords = rentDataMapper.mapToCalculationResults(rawData, context);
            int recordCount = feeWaitingAccrualDetailService.writeDetailResults(standardizedRecords, context);
            log.info("[{}] 步骤5/5: 批量处理完成，记录数: {}", context.getTaskId(), recordCount);
        } else if (sourceType == SourceTypeEnum.MANUAL) {
            manualProcess(context);
        }
    }

    private void manualProcess(AccrualTaskContext context) {
        List<FeeAccrualManualEntry> entries = manualEntryService.lambdaQuery()
                .eq(FeeAccrualManualEntry::getAccrualFlag, ManualEntryEnums.AccrualFlag.NO.getCode())
                .eq(FeeAccrualManualEntry::getInvalidFlag, ManualEntryEnums.InvalidFlag.VALID.getCode())
                .ge(Objects.nonNull(context.getBillingDateStart()), FeeAccrualManualEntry::getBillingDate, context.getBillingDateStart())
                .le(Objects.nonNull(context.getBillingDateEnd()), FeeAccrualManualEntry::getBillingDate, context.getBillingDateEnd())
                .list();
        log.info("开始查询补录数据: taskId={}, recordCount={}",
                context.getTaskId(), entries.size());

        Date now = new Date();
        entries.forEach(entry -> {
            LocalDate billingDate = Optional.ofNullable(entry.getBillingDate())
                    .map(date -> date.toInstant()
                            .atZone(ZoneId.systemDefault())
                            .toLocalDate())
                    .orElse(null);
            if (billingDate == null) {
                log.warn("补录单计费日期缺失，无法参与计提: {}", entry.getEntryNo());
                return;
            }
            if (billingDate.isBefore(LocalDate.now().minusMonths(2))) {
                log.warn("补录单已失效，无法参与计提: {}", entry.getEntryNo());
                return;
            }

            // 先将补录数据写入计提表（如果失败会抛出异常，避免状态被错误更新）
            feeWaitingAccrualDetailService.writeToAccrualTables(entry, now, context.getOperator());

            // 写入计提表成功后，再更新补录主表和明细表状态为已计提
            entry.setAccrualFlag(ManualEntryEnums.AccrualFlag.YES.getCode());
            entry.setAccrualTime(now);
            manualEntryService.updateById(entry);

            manualEntryDetailService.lambdaUpdate()
                    .eq(FeeAccrualManualEntryDetail::getEntryId, entry.getEntryId())
                    .set(FeeAccrualManualEntryDetail::getAccrualFlag, ManualEntryEnums.AccrualFlag.YES.getCode())
                    .set(FeeAccrualManualEntryDetail::getAccrualTime, now)
                    .update();

        });
        log.info("[{}] 步骤5/5: 批量处理完成，记录数: {}", context.getTaskId(), entries.size());
    }

    private void inboundAndOutbound(AccrualTaskContext context, List<Map<String, Object>> rawData) {
        if (rawData.isEmpty()) {
            log.warn("未抽取到数据，任务结束: taskId={}", context.getTaskId());
            return;
        }

        List<StandardizedRecord> standardizedRecords;
        List<BaseTransportMode> baseTransportModes = transportModeMapper.selectList(new QueryWrapper<BaseTransportMode>().eq("status", 1));
        List<BaseWarehouse> baseWarehouses = warehouseMapper.selectList(new QueryWrapper<BaseWarehouse>().eq("is_deleted", 0));
        List<BaseCountry> baseCountries = baseCountryMapper.selectList(
                new QueryWrapper<BaseCountry>().eq("is_active", 1));
        Map<String, BaseSystemGoodsModelRelation> modelRelationMap = baseSystemGoodsModelRelationMapper.selectList(new LambdaQueryWrapper<>()).stream().collect(Collectors.toMap(e -> SmartStringUtil.getRowUnionKey(e.getSystemSku(), e.getCountry()), Function.identity(), (a, b) -> a));
        standardizedRecords = dataNormalizer.normalize(rawData, context, baseTransportModes, baseWarehouses, modelRelationMap, baseCountries);

        if (CollUtil.isEmpty(standardizedRecords)) {
            log.warn("未抽取到数据，任务结束: taskId={}", context.getTaskId());
            return;
        }

        // 业务类型处理
        settingBusinessType(standardizedRecords);

        Map<Long, List<StandardizedRecord>> snapshotIdToRecords = feeWaitingAccrualSnapshotService.saveSnapshots(standardizedRecords, context);

        // 5.2 再保存明细记录（关联快照ID）
        int recordCount = feeWaitingAccrualDetailService.writeProcessedRecordsWithSnapshot(snapshotIdToRecords, context);

        log.info("[{}] 步骤5/5: 批量处理完成，记录数: {}", context.getTaskId(), recordCount);
    }

    private void settingBusinessType(List<StandardizedRecord> standardizedRecords) {
        StandardizedRecord record = standardizedRecords.get(0);
        if (Objects.isNull(record)) {
            return;
        }
        BusinessTypeEnum businessType = businessTypeRouter.determineBusinessType(record);

        if (businessType == null || businessType == BusinessTypeEnum.OTHER) {
            return;
        }
        log.debug("识别到业务类型: businessType={}, businessCode={}",
                businessType, record.getBusinessCode());
        // 映射业务分类到三级分类（bizTypeLevel1/2/3）
        unifiedAccrualProcessingEngine.mapBusinessTypeCategories(standardizedRecords, businessType);
    }

    private void buildTaskContent(LocalDate billingDate, AccrualTaskContext context, SourceTypeEnum sourceType) {
        context.setTaskId(AccrualScheduler.generateTaskId());
        context.setSourceType(sourceType);
        context.setBillingDateStart(billingDate);
        context.setBillingDateEnd(billingDate);
        context.setOperator(UserContext.SYSTEM);
        context.setIsRetry(false);
        context.setStartedAt(LocalDateTime.now());
        context.setTraceId(UUID.randomUUID().toString());
        context.setTriggerMode(TriggerModeEnum.CRON);
    }
}
