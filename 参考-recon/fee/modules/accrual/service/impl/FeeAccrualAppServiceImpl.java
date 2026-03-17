package org.bsq.tms.fee.modules.accrual.service.impl;

import static org.bsq.tms.fee.common.enums.AccrualStatusEnum.SUCCESS;
import static org.bsq.tms.fee.common.enums.BusinessLogTypeEnum.FEE_ACCRUAL;
import static org.bsq.tms.fee.common.enums.OperateTypeEnum.STATUS_UPDATE;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;
import org.apache.commons.lang3.StringUtils;
import org.bsq.tms.common.service.ICommonTaskInfoService;
import org.bsq.tms.common.service.IOperationLogSaveService;
import org.bsq.tms.common.task.vo.TaskCreateVO;
import org.bsq.tms.common.utils.GsonUtils;
import org.bsq.tms.fee.common.constants.task.FeeCommonTaskEnum;
import org.bsq.tms.fee.common.util.AssembleParamUtils;
import org.bsq.tms.fee.common.util.DateUtils;
import org.bsq.tms.fee.modules.accrual.domain.dto.*;
import org.bsq.tms.fee.modules.accrual.domain.entity.FeeAccrualDetail;
import org.bsq.tms.fee.modules.accrual.domain.entity.FeeAccrualSnapshot;
import org.bsq.tms.fee.modules.accrual.domain.enums.FeeAccrualStatus;
import org.bsq.tms.fee.modules.accrual.domain.vo.*;
import org.bsq.tms.fee.modules.accrual.service.*;
import org.bsq.tms.fee.modules.accrual.service.handler.AccrualDetailEnrichmentHandler;
import org.bsq.tms.fee.modules.pricecard.domain.entity.PriceCard;
import org.bsq.tms.fee.modules.pricecard.service.IPriceCardService;
import org.jeecg.bestqi.UserContext;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * 费用计提应用服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FeeAccrualAppServiceImpl implements FeeAccrualAppService {

    private static final String LOG_MODULE = "FEE_ACCRUAL";
    private static final int MAX_TASK_DAYS = 31;
    private static final int MAX_REACCRUAL_DAYS = 90;

    private final FeeAccrualSnapshotService feeAccrualSnapshotService;
    private final FeeAccrualDetailService feeAccrualDetailService;
    private final FeeWaitingAccrualDetailService feeWaitingAccrualDetailService;
    private final ICommonTaskInfoService commonTaskInfoService;
    private final IOperationLogSaveService operationLogSaveService;
    private final IPriceCardService priceCardService;
    private final AccrualDetailEnrichmentHandler accrualDetailEnrichmentHandler;

    @Override
    @Transactional(rollbackFor = Exception.class, timeout = 30)
    public String createTask(AccrualTaskCreateRequest request) {
        validateTaskRequest(request);
        String operator = getOperator();
        LocalDate start = request.getStartBillingDate();
        LocalDate end = request.getEndBillingDate();
        List<String> warehouseCodes = request.getWarehouseCodes();

        List<FeeAccrualSnapshot> snapshots = new ArrayList<>();
        for (String warehouseCode : warehouseCodes) {
            List<FeeAccrualSnapshot> exist = feeAccrualSnapshotService.list(new LambdaQueryWrapper<FeeAccrualSnapshot>()
                    .eq(FeeAccrualSnapshot::getWarehouseCode, warehouseCode)
                    .eq(StrUtil.isNotBlank(request.getBizTypeLevel1()), FeeAccrualSnapshot::getBizTypeLevel1, request.getBizTypeLevel1())
                    .eq(StrUtil.isNotBlank(request.getBizTypeLevel2()), FeeAccrualSnapshot::getBizTypeLevel2, request.getBizTypeLevel2())
                    .eq(StrUtil.isNotBlank(request.getBizTypeLevel3()), FeeAccrualSnapshot::getBizTypeLevel3, request.getBizTypeLevel3())
                    .between(FeeAccrualSnapshot::getBillingDate, toDate(start.minusDays(1)), toDate(end.plusDays(1)))
                    .in(FeeAccrualSnapshot::getStatus, List.of(FeeAccrualStatus.PENDING.name(), FeeAccrualStatus.RUNNING.name())));
            if (!CollectionUtils.isEmpty(exist)) {
                throw new IllegalArgumentException(StrUtil.format("仓库{}在所选日期范围内已有待处理的计提任务", warehouseCode));
            }
            FeeAccrualSnapshot snapshot = new FeeAccrualSnapshot();

            snapshot.setBillingDate(toDate(start));
            snapshot.setWarehouseCode(warehouseCode);
            snapshot.setBizTypeLevel1(request.getBizTypeLevel1());
            snapshot.setBizTypeLevel2(request.getBizTypeLevel2());
            snapshot.setBizTypeLevel3(request.getBizTypeLevel3());
            snapshot.setSourceType(request.getSourceType());
            snapshot.setStatus(FeeAccrualStatus.PENDING.name());
            snapshot.setRemark(buildRemark(request));
            snapshot.setCreatedBy(operator);
            snapshot.setCreatedTime(new Date());
            snapshot.setUpdatedBy(operator);
            snapshot.setUpdatedTime(new Date());
            feeAccrualSnapshotService.save(snapshot);
            saveOperateLog(snapshot.getId(), "创建计提任务", null, snapshot);
            snapshots.add(snapshot);
        }

        log.info("{}", JSONUtil.createObj()
                .set("module", LOG_MODULE)
                .set("event", "createTask")
                .set("operator", operator)
                .set("snapshotCount", snapshots.size()));
        return "";
    }

    @Override
    @Transactional(rollbackFor = Exception.class, timeout = 30)
    public void updateTaskStatus(AccrualTaskStatusCallbackRequest request) {
        if (!FeeAccrualStatus.contains(request.getStatus())) {
            throw new IllegalArgumentException("任务状态非法");
        }
        List<FeeAccrualSnapshot> snapshots = feeAccrualSnapshotService.list(new LambdaQueryWrapper<FeeAccrualSnapshot>()
            .eq(FeeAccrualSnapshot::getTaskId, request.getTaskId()));
        if (CollectionUtils.isEmpty(snapshots)) {
            throw new IllegalArgumentException("任务不存在");
        }
        Date now = new Date();
        for (FeeAccrualSnapshot snapshot : snapshots) {
            // 旧数据
            AccrualSnapshotCompareStatusDTO beforeDTO = new AccrualSnapshotCompareStatusDTO();
            beforeDTO.setId(snapshot.getId());
            beforeDTO.setStatus(getStatusDisplayName(snapshot.getStatus()));

            FeeAccrualSnapshot update = new FeeAccrualSnapshot();
            update.setId(snapshot.getId());
            update.setStatus(request.getStatus().toUpperCase());
            update.setTotalAmount(Optional.ofNullable(request.getTotalAmount()).orElse(BigDecimal.ZERO));
            update.setCalcTime(now);
            update.setRemark(request.getRemark());
            update.setUpdatedTime(now);
            update.setUpdatedBy("SYSTEM");
            feeAccrualSnapshotService.updateById(update);

            // 新数据
            AccrualSnapshotCompareStatusDTO nowDTO = new AccrualSnapshotCompareStatusDTO();
            nowDTO.setId(snapshot.getId());
            nowDTO.setStatus(getStatusDisplayName(request.getStatus().toUpperCase()));

            // 保存操作日志
            operationLogSaveService.saveOperationLog(FEE_ACCRUAL.getDescription(), snapshot.getId(),
                STATUS_UPDATE.getOperateType(), beforeDTO, nowDTO);
        }
        log.info("{}", JSONUtil.createObj()
                .set("module", LOG_MODULE)
                .set("event", "updateTaskStatus")
                .set("taskId", request.getTaskId())
                .set("status", request.getStatus())
                .set("detailCount", request.getDetailCount()));
    }

    @Override
    public AccrualPageVO pageSnapshots(AccrualSnapshotQueryRequest request) {
        AccrualPageVO pageResult = new AccrualPageVO();
        settingParam(request);
        Page<AccrualDetailListVO> page = new Page<>(
                Optional.ofNullable(request.getPageNo()).orElse(1),
                Optional.ofNullable(request.getPageSize()).orElse(20));
        IPage<AccrualDetailListVO> detailPage = new Page<>();

        // 计提成功的查 fee_accrual_detail(明细维度,detail做主表),fee_accrual_snapshot 从表
        if (CollUtil.isNotEmpty(request.getStatusList()) && request.getStatusList().contains(SUCCESS.getCode())) {
            detailPage = feeAccrualDetailService.pageDetailList(page, request);
        } else {
            // 待计提查 fee_waiting_accrual_detail(明细维度,detail做主表),fee_waiting_accrual_snapshot从表
            detailPage = feeWaitingAccrualDetailService.pageDetailList(page, request);
        }
        List<AccrualDetailListVO> detailVOList = detailPage.getRecords();

        // 使用公共服务丰富化明细数据（批量查询各种映射关系并填充到VO中）
        accrualDetailEnrichmentHandler.enrichAccrualDetails(detailVOList);
        List<AccrualSnapshotListVO> vos =
                detailVOList.stream().map(this::convertDetailToListVO).collect(Collectors.toList());

        Page<AccrualSnapshotListVO> result = new Page<>();
        result.setRecords(vos);
        result.setCurrent(detailPage.getCurrent());
        result.setSize(detailPage.getSize());
        result.setTotal(detailPage.getTotal());
        pageResult.setPage(result);

        // 查询所有满足条件的记录的统计信息（不受分页限制）
        AccrualStatisticsVO statistics = new AccrualStatisticsVO();
        if (CollUtil.isNotEmpty(request.getStatusList()) && request.getStatusList().contains(SUCCESS.getCode())) {
            statistics = feeAccrualDetailService.getStatistics(request);
        } else {
            statistics = feeWaitingAccrualDetailService.getStatistics(request);
        }
        LinkedHashMap<String, Object> map = new LinkedHashMap<>();
        map.put("quantity", statistics.getTotalQuantity());
        map.put("amount", statistics.getTotalAmount());
        map.put("orderQuantity", statistics.getTotalOrderQuantity());

        pageResult.setSummaryResult(map);
        return pageResult;
    }

    private static void settingParam(AccrualSnapshotQueryRequest request) {
        // 分页参数
        AssembleParamUtils.assembleParam(request::getOverseasOrderNo, request::setOverseasOrderNoList);
        AssembleParamUtils.assembleParam(request::getPlatformOrderNo, request::setPlatformOrderNoList);
        AssembleParamUtils.assembleParam(request::getBusinessCode, request::setBusinessCodeList);

        // 默认查询3天内的
        if (StringUtils.isBlank(request.getStartBillingDate()) && StringUtils.isBlank(request.getEndBillingDate())) {
            Date start = DateUtils.getStartOfDay1(LocalDateTime.now().minusDays(3));
            Date end = DateUtils.getEndOfDay1(LocalDateTime.now());
            request.setStartTime(start);
            request.setEndTime(end);
        } else {
            request.setStartTime(DateUtils.getStartOfDay(request.getStartBillingDate()));
            request.setEndTime(DateUtils.getEndOfDay(request.getEndBillingDate()));
        }
    }

    /**
     * 将明细 VO 转换为列表 VO（明细行维度，但复用原返回类型）
     */
    private AccrualSnapshotListVO convertDetailToListVO(AccrualDetailListVO detailVO) {
        AccrualSnapshotListVO snapshotListVO = new AccrualSnapshotListVO();
        // 复制属性，忽略需要特殊处理的字段
        BeanUtil.copyProperties(detailVO, snapshotListVO);
        snapshotListVO.setBillingDate(DateUtils.formatDate(detailVO.getBillingDate()));
        return snapshotListVO;
    }

    @Override
    public AccrualSnapshotDetailVO querySnapshotDetail(Long accrualId) {
        FeeAccrualSnapshot snapshot = feeAccrualSnapshotService.getById(accrualId);
        if (snapshot == null) {
            throw new IllegalArgumentException("计提快照不存在");
        }
        AccrualSnapshotDetailVO vo = new AccrualSnapshotDetailVO();
        List<FeeAccrualDetail> list = feeAccrualDetailService.list(
            new LambdaQueryWrapper<FeeAccrualDetail>().eq(FeeAccrualDetail::getSnapshotId, snapshot.getId()));
        if (CollUtil.isEmpty(list)) {
            return vo;
        }
        Map<String, BigDecimal> feeDetailMap = new HashMap<>();
        Map<String, BigDecimal> feeTotalMap = new HashMap<>();

        // 收集所有费用分类代码
        // List<String> feeTypeList = new ArrayList<>();
        // feeTypeList.addAll(list.stream().map(FeeAccrualDetail::getFeeTypeLevel1).toList());
        // feeTypeList.addAll(list.stream().map(FeeAccrualDetail::getFeeTypeLevel2).toList());
        // feeTypeList.addAll(list.stream().map(FeeAccrualDetail::getFeeTypeLevel3).toList());
        // feeTypeList = feeTypeList.stream().filter(StringUtils::isNotBlank).distinct().toList();
        //
        // List<FeeAccrualFeeMappingCategory> categories = feeMappingCategoryAppService.getCategoryList(feeTypeList);
        // Map<String, FeeAccrualFeeMappingCategory> categoryMap = categories.stream().collect(Collectors
        // .toMap(FeeAccrualFeeMappingCategory::getCategoryCode, Function.identity(), (left, right) -> left));

        // 统计各级费用分类的金额（使用Map避免重复计算）
        // Map<String, BigDecimal> level1AmountMap = new HashMap<>();
        // Map<String, BigDecimal> level3AmountMap = new HashMap<>();

        // 一次遍历同时处理一级和三级分类的金额统计
        // list.forEach(detail -> {
        // BigDecimal amount = detail.getAmount();
        // if (amount != null) {
        // // 统计一级分类金额（放入汇总Map）
        // if (StringUtils.isNotBlank(detail.getFeeTypeLevel1())) {
        // level1AmountMap.merge(detail.getFeeTypeLevel1(), amount, BigDecimal::add);
        // }
        //
        // // 统计三级分类金额（放入明细Map）
        // if (StringUtils.isNotBlank(detail.getFeeTypeLevel3())) {
        // level3AmountMap.merge(detail.getFeeTypeLevel3(), amount, BigDecimal::add);
        // }
        // }
        // });
        //
        // // 一级分类金额放入费用汇总Map
        // level1AmountMap.forEach((feeTypeCode, totalAmount) -> {
        // FeeAccrualFeeMappingCategory category = categoryMap.get(feeTypeCode);
        // if (category != null) {
        // feeTotalMap.put(category.getCategoryName(), totalAmount);
        // }
        // });
        //
        // // 三级分类金额放入费用明细Map
        // level3AmountMap.forEach((feeTypeCode, totalAmount) -> {
        // FeeAccrualFeeMappingCategory category = categoryMap.get(feeTypeCode);
        // if (category != null) {
        // feeDetailMap.put(category.getCategoryName(), totalAmount);
        // }
        // });

        // 直接使用中文费用分类名称进行汇总
        list.forEach(detail -> {
            BigDecimal amount = detail.getAmount();
            if (amount != null) {
                // 1级分类汇总（放入feeTotalMap）
                if (StringUtils.isNotBlank(detail.getFeeTypeLevel1())) {
                    feeTotalMap.merge(detail.getFeeTypeLevel1(), amount, BigDecimal::add);
                }

                // 3级分类汇总（放入feeDetailMap）
                if (StringUtils.isNotBlank(detail.getFeeTypeLevel3())) {
                    feeDetailMap.merge(detail.getFeeTypeLevel3(), amount, BigDecimal::add);
                }
            }
        });

        vo.setAccrualId(snapshot.getId());
        vo.setFeeDetailMap(feeDetailMap);
        vo.setFeeTotalMap(feeTotalMap);
        // 价格表
        Set<String> priceIds =
            list.stream().map(FeeAccrualDetail::getPriceTableId).filter(Objects::nonNull).collect(Collectors.toSet());
        if (CollUtil.isNotEmpty(priceIds)) {
            List<PriceCard> priceCards = priceCardService.getListByVersion(priceIds);
            if (CollUtil.isNotEmpty(priceCards)) {
                List<String> collect = priceCards.stream().map(PriceCard::getPriceCardName).toList();
                vo.setPriceName(collect.toString());
            }
        }
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class, timeout = 30)
    public void reaccrual(AccrualReAccrualRequest request) {

        List<Long> accrualIds = new ArrayList<>();
        // 按时间查询明细表
        if (StrUtil.isNotBlank(request.getBillingDate())) {
            // str时间转成data类型
            Date startOfDay = DateUtils.getStartOfDay(request.getBillingDate());
            Date endOfDay = DateUtils.getEndOfDay(request.getBillingDate());

            List<FeeAccrualSnapshot> list = feeAccrualSnapshotService.getListByBillingDate(startOfDay, endOfDay);
            accrualIds.addAll(list.stream().map(FeeAccrualSnapshot::getId).toList());
        }
        // 按单号查询
        if (CollUtil.isNotEmpty(request.getOrderNoS())) {
            List<FeeAccrualDetail> list = feeAccrualDetailService.getListByOrderNos(request.getOrderNoS());
            accrualIds.addAll(list.stream().map(FeeAccrualDetail::getSnapshotId).distinct().toList());
        }

        if (CollUtil.isEmpty(accrualIds)) {
           return;
        }
        String operator = getOperator();
        Date now = new Date();
        
        for (Long accrualId : accrualIds) {
            FeeAccrualSnapshot snapshot = feeAccrualSnapshotService.getById(accrualId);
            if (snapshot == null) {
                throw new IllegalArgumentException("计提快照不存在: " + accrualId);
            }
            if (snapshot.getBillingDate() == null) {
                throw new IllegalArgumentException("计提快照缺少计费日期");
            }
            LocalDate billingDate = snapshot.getBillingDate().toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
            if (ChronoUnit.DAYS.between(billingDate, LocalDate.now()) > MAX_REACCRUAL_DAYS) {
                // throw new IllegalArgumentException(StrUtil.format("计提快照{}超出重新计提窗口", accrualId));
                log.info("【计提快照】超出重新计提窗口,操作人={}", operator);
                continue;
            }

            // 封装重新计提前的状态数据
            FeeAccrualReAccrualCompareDTO beforeStatusDTO = new FeeAccrualReAccrualCompareDTO();
            beforeStatusDTO.setAccrualId(snapshot.getId());
            beforeStatusDTO.setStatus(snapshot.getStatus());
            beforeStatusDTO.setCreatedBy(snapshot.getCreatedBy());
            beforeStatusDTO.setCreatedTime(snapshot.getCreatedTime());
            beforeStatusDTO.setUpdatedBy(snapshot.getUpdatedBy());
            beforeStatusDTO.setUpdatedTime(snapshot.getUpdatedTime());

            // 更新数据
            snapshot.setStatus(FeeAccrualStatus.PENDING.name());
            snapshot.setCreatedBy(operator);
            snapshot.setCreatedTime(now);
            snapshot.setUpdatedBy(operator);
            snapshot.setUpdatedTime(now);
            feeAccrualSnapshotService.updateById(snapshot);

            // 封装重新计提后的状态数据
            FeeAccrualReAccrualCompareDTO afterStatusDTO = new FeeAccrualReAccrualCompareDTO();
            afterStatusDTO.setAccrualId(snapshot.getId());
            afterStatusDTO.setStatus(FeeAccrualStatus.PENDING.name());
            afterStatusDTO.setCreatedBy(operator);
            afterStatusDTO.setCreatedTime(now);
            afterStatusDTO.setUpdatedBy(operator);
            afterStatusDTO.setUpdatedTime(now);

            // 保存操作日志
            operationLogSaveService.saveOperationLog(FEE_ACCRUAL.getCode(), snapshot.getId(), "重新计提",
                    beforeStatusDTO, afterStatusDTO);

        }
        log.info("{}", JSONUtil.createObj()
               .set("module", LOG_MODULE)
           .set("event", "reAccrual")
               .set("operator", operator)
            .set("originAccrualIds", accrualIds));
    }

    @Override
    public Long submitExportTask(AccrualExportRequest request) {
        settingParam(request);
        TaskCreateVO taskCreateVO = new TaskCreateVO();
        taskCreateVO.setTaskDefinition(FeeCommonTaskEnum.FEE_ACCRUAL_EXPORT.build());
        taskCreateVO.setOriginName("费用计提导出.xlsx");
        taskCreateVO.setParamJson(GsonUtils.toJson(request));
        return commonTaskInfoService.createTask(taskCreateVO);
    }

    @Override
    public String queryLastUpdateTime() {
        return feeAccrualSnapshotService.getLastUpdateTime();
    }

    private void validateTaskRequest(AccrualTaskCreateRequest request) {
        LocalDate start = request.getStartBillingDate();
        LocalDate end = request.getEndBillingDate();
        if (start.isAfter(end)) {
            throw new IllegalArgumentException("计费开始日期不能晚于结束日期");
        }
        long days = ChronoUnit.DAYS.between(start, end) + 1;
        if (days > MAX_TASK_DAYS) {
            throw new IllegalArgumentException("计费日期跨度不能超过" + MAX_TASK_DAYS + "天");
        }
        if (!CollectionUtils.isEmpty(request.getChannels()) && request.getChannels().size() > 1) {
            throw new IllegalArgumentException("当前仅支持单渠道创建计提任务");
        }
    }


    private Date toDate(LocalDate localDate) {
        return Date.from(localDate.atStartOfDay(ZoneId.systemDefault()).toInstant());
    }

    private String getOperator() {
        return Optional.ofNullable(UserContext.getCurrentFeiShuUserId()).orElse("SYSTEM");
    }

    private String generateTaskId() {
        return UUID.randomUUID().toString().replace("-", "");
    }

    private String extractFirst(List<String> values) {
        if (CollectionUtils.isEmpty(values)) {
            return null;
        }
        return values.get(0);
    }

    private String buildRemark(AccrualTaskCreateRequest request) {
        StringBuilder sb = new StringBuilder(Optional.ofNullable(request.getRemark()).orElse(""));
        if (sb.length() > 0) {
            sb.append(" | ");
        }
        sb.append("billingRange=").append(request.getStartBillingDate()).append("~").append(request.getEndBillingDate());
        if (!CollectionUtils.isEmpty(request.getChannels())) {
            sb.append(",channel=").append(String.join(",", request.getChannels()));
        }
        return sb.toString();
    }

    private void saveOperateLog(Long id, String operationType, FeeAccrualSnapshot before, FeeAccrualSnapshot now) {
        AccrualSnapshotCompareDTO beforeDTO = null;
        if (before != null) {
            beforeDTO = new AccrualSnapshotCompareDTO();
            BeanUtils.copyProperties(before, beforeDTO);
        }
        AccrualSnapshotCompareDTO nowDTO = new AccrualSnapshotCompareDTO();
        BeanUtils.copyProperties(now, nowDTO);

        // 保存操作日志
        operationLogSaveService.saveOperationLog(FEE_ACCRUAL.getCode(), id, operationType, beforeDTO, nowDTO);
    }

    /**
     * 获取状态显示名称
     */
    private String getStatusDisplayName(String status) {
        if (status == null) {
            return "";
        }
        return switch (status.toUpperCase()) {
            case "PENDING" -> "待处理";
            // case "RUNNING" -> "处理中";
            case "SUCCESS" -> "成功";
            case "FAILED" -> "失败";
            default -> status;
        };
    }

    @Override
    public Long submitWaitingAccrualExportTask(FeeWaitingAccrualExportQueryRequest request) {
        TaskCreateVO taskCreateVO = new TaskCreateVO();
        taskCreateVO.setTaskDefinition(FeeCommonTaskEnum.FEE_WAITING_ACCRUAL_EXPORT.build());
        taskCreateVO.setOriginName("费用待计提导出.xlsx");
        taskCreateVO.setParamJson(GsonUtils.toJson(request));
        return commonTaskInfoService.createTask(taskCreateVO);
    }
}


