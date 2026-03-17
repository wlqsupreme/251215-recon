package org.bsq.tms.fee.modules.storage.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.core.toolkit.support.SFunction;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Calendar;
import java.util.Collection;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.fee.common.constants.task.FeeCommonTaskEnum;
import org.bsq.tms.fee.common.enums.StorageBillImportEnums.ProcessStatus;
import org.bsq.tms.fee.common.enums.StorageBillImportEnums.Status;
import org.bsq.tms.fee.common.enums.StorageBillImportEnums.Type;
import org.bsq.tms.common.service.ICommonTaskInfoService;
import org.bsq.tms.common.service.IOperationLogSaveService;
import org.bsq.tms.common.task.entity.CommonTaskInfo;
import org.bsq.tms.common.task.vo.TaskCreateVO;
import org.bsq.tms.fee.integration.consumer.MQConstants;
import org.bsq.tms.fee.modules.accrual.domain.assembler.StorageBillImportAssembler;
import org.bsq.tms.fee.modules.accrual.domain.dto.StorageBillImportDeleteRequest;
import org.bsq.tms.fee.modules.accrual.domain.dto.StorageBillImportListQueryRequest;
import org.bsq.tms.fee.modules.accrual.domain.dto.StorageBillImportUploadRequest;
import org.bsq.tms.fee.modules.storage.domain.entity.StorageBillImportRecord;
import org.bsq.tms.fee.modules.accrual.domain.vo.StorageBillImportRecordVO;
import org.bsq.tms.fee.modules.accrual.service.StorageBillImportRecordAppService;
import org.bsq.tms.fee.modules.storage.service.StorageBillImportRecordService;
import org.jeecg.bestqi.UserContext;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 仓租/账单导入记录应用服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class StorageBillImportRecordAppServiceImpl implements StorageBillImportRecordAppService {

    private static final String LOG_MODULE = "STORAGE_BILL_IMPORT";
    private static final ZoneId ZONE_ID = ZoneId.systemDefault();

    private static final Map<String, SFunction<StorageBillImportRecord, ?>> ORDER_COLUMN_MAP = initOrderColumnMap();

    private final StorageBillImportRecordService recordService;
    private final ICommonTaskInfoService commonTaskInfoService;
    private final IOperationLogSaveService operationLogSaveService;
    private final RabbitTemplate rabbitTemplate;

    @Override
    public IPage<StorageBillImportRecordVO> pageRecords(StorageBillImportListQueryRequest request) {
        log.info("【仓租账单导入】分页查询开始，请求={}", JSON.toJSONString(request));

        Page<StorageBillImportRecord> page = new Page<>(request.resolvedPageNo(), request.resolvedPageSize());
        LambdaQueryWrapper<StorageBillImportRecord> wrapper = buildListQueryWrapper(request);

        IPage<StorageBillImportRecord> entityPage = recordService.page(page, wrapper);
        List<StorageBillImportRecord> records = entityPage.getRecords();
        if (CollUtil.isEmpty(records)) {
            return new Page<>(entityPage.getCurrent(), entityPage.getSize(), entityPage.getTotal());
        }

        Map<Long, CommonTaskInfo> taskInfoMap = loadTaskInfo(records);
        List<StorageBillImportRecordVO> voList = records.stream()
                .map(item -> StorageBillImportAssembler.toRecordVO(item, taskInfoMap.get(item.getTaskId())))
                .collect(Collectors.toList());

        Page<StorageBillImportRecordVO> result = new Page<>(entityPage.getCurrent(), entityPage.getSize(), entityPage.getTotal());
        result.setRecords(voList);
        log.info("【仓租账单导入】分页查询结束，返回 {} 条", voList.size());
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class, timeout = 30)
    public Long submitImportTask(StorageBillImportUploadRequest request) {
        validateUploadRequest(request);

        TaskCreateVO taskCreateVO = new TaskCreateVO();
        taskCreateVO.setTaskDefinition(resolveTaskEnum(request.getImportType()).build());
        taskCreateVO.setOriginPath(request.getFileKey());
        taskCreateVO.setOriginName(request.getFileName());
        taskCreateVO.setParamJson(JSON.toJSONString(request));

        Long taskId = commonTaskInfoService.createTask(taskCreateVO);
        log.info("【仓租账单导入】已创建导入任务，taskId={}", taskId);

        String operator = currentUserId();
        Date now = new Date();

        invalidateExistingRecords(request.getInvoiceNo(), operator, now);

        StorageBillImportRecord entity = buildRecordEntity(request, taskId);

        recordService.save(entity);
        operationLogSaveService.saveOperationLog(LOG_MODULE, entity.getId(), "导入仓租/账单", null, entity);
        log.info("【仓租账单导入】记录已落库，recordId={}, taskId={}", entity.getId(), taskId);

        // 发送MQ消息触发异步处理
        try {
            sendMqMessage(taskId, request.getImportType());
            log.info("【仓租账单导入】MQ消息已发送，taskId={}, importType={}", taskId, request.getImportType());
        } catch (Exception e) {
            log.error("【仓租账单导入】发送MQ消息失败，taskId={}", taskId, e);
            // MQ发送失败不影响任务创建，记录日志即可
        }

        return taskId;
    }

    /**
     * 发送MQ消息触发异步处理
     *
     * @param taskId     任务ID
     * @param importType 导入类型
     */
    private void sendMqMessage(Long taskId, Type importType) {
        // 1. 查询任务信息
        CommonTaskInfo taskInfo = commonTaskInfoService.selectById(taskId);
        if (taskInfo == null) {
            throw new IllegalArgumentException("任务不存在，taskId: " + taskId);
        }

        // 2. 根据导入类型确定路由键
        String routingKey;
        if (importType == Type.RENT) {
            routingKey = MQConstants.STORAGE_RENT_IMPORT_ROUTING_KEY;
        } else {
            routingKey = MQConstants.STORAGE_BILL_IMPORT_ROUTING_KEY;
        }

        // 3. 发送MQ消息
        rabbitTemplate.convertAndSend(MQConstants.EXCHANGE, routingKey, taskInfo);
        log.info("【仓租账单导入】MQ消息已发送 - taskId: {}, routingKey: {}", taskId, routingKey);
    }

    @Override
    @Transactional(rollbackFor = Exception.class, timeout = 30)
    public void deleteRecords(StorageBillImportDeleteRequest request) {
        if (request == null || CollUtil.isEmpty(request.getRecordIds())) {
            throw new IllegalArgumentException("请选择需要删除的记录");
        }
        List<Long> recordIds = request.getRecordIds();
        List<StorageBillImportRecord> records = recordService.listByIds(recordIds);
        if (records.size() != recordIds.size()) {
            Set<Long> existIds = records.stream().map(StorageBillImportRecord::getId).collect(Collectors.toSet());
            recordIds.stream().filter(id -> !existIds.contains(id)).findFirst()
                    .ifPresent(id -> {
                        throw new IllegalArgumentException("导入记录不存在: " + id);
                    });
        }
        String operator = currentUserId();
        Date now = new Date();
        recordService.update(new LambdaUpdateWrapper<StorageBillImportRecord>()
                .in(StorageBillImportRecord::getId, recordIds)
                .set(StorageBillImportRecord::getStatus, Status.DELETED.getCode())
                .set(StorageBillImportRecord::getIsDeleted, 1)
                .set(StorageBillImportRecord::getUpdatedTime, now)
                .set(StorageBillImportRecord::getUpdatedBy, operator));

        for (StorageBillImportRecord record : records) {
            operationLogSaveService.saveOperationLog(LOG_MODULE, record.getId(), "删除导入记录", record, null);
        }
        log.info("【仓租账单导入】已删除记录 {}", recordIds);
    }

    @Override
    public StorageBillImportRecordVO queryDetail(Long recordId) {
        if (recordId == null) {
            throw new IllegalArgumentException("记录ID不能为空");
        }
        StorageBillImportRecord record = recordService.getById(recordId);
        if (record == null) {
            throw new IllegalArgumentException("导入记录不存在");
        }
        CommonTaskInfo taskInfo = null;
        if (record.getTaskId() != null) {
            taskInfo = commonTaskInfoService.selectById(record.getTaskId());
        }
        return StorageBillImportAssembler.toRecordVO(record, taskInfo);
    }

    private LambdaQueryWrapper<StorageBillImportRecord> buildListQueryWrapper(StorageBillImportListQueryRequest request) {
        LambdaQueryWrapper<StorageBillImportRecord> wrapper = Wrappers.lambdaQuery();
        wrapper.eq(StorageBillImportRecord::getIsDeleted, 0);
        
        // 处理状态列表查询
        if (CollUtil.isNotEmpty(request.processStatusList())) {
            List<String> processStatusCodes = request.processStatusList().stream()
                    .map(ProcessStatus::getCode)
                    .collect(Collectors.toList());
            wrapper.in(StorageBillImportRecord::getProcessStatus, processStatusCodes);
        }
        
        if (request.importType() != null) {
            wrapper.eq(StorageBillImportRecord::getImportType, request.importType().getCode());
        }
        if (request.status() != null && !request.status().isDeleted()) {
            wrapper.eq(StorageBillImportRecord::getStatus, request.status().getCode());
        }
        if (StrUtil.isNotBlank(request.invoiceNo())) {
            wrapper.eq(StorageBillImportRecord::getInvoiceNo, request.invoiceNo().trim());
        }
        
        // 国家代码列表查询
        if (CollUtil.isNotEmpty(request.countryCodes())) {
            wrapper.in(StorageBillImportRecord::getCountryCode, request.countryCodes());
        }
        
        if (CollUtil.isNotEmpty(request.vendorCodes())) {
            wrapper.in(StorageBillImportRecord::getVendorCode, request.vendorCodes());
        }
        if (request.startDate() != null) {
            wrapper.ge(StorageBillImportRecord::getStartDate, toDate(request.startDate(), false));
        }
        if (request.endDate() != null) {
            wrapper.le(StorageBillImportRecord::getEndDate, toDate(request.endDate(), true));
        }
        
        // 年月范围查询（基于 importYearMonth 字段，格式：YYYY-MM）
        if (StrUtil.isNotBlank(request.yearMonthStart())) {
            Date yearMonthStartDate = parseYearMonthToDate(request.yearMonthStart());
            if (yearMonthStartDate != null) {
                wrapper.ge(StorageBillImportRecord::getImportYearMonth, yearMonthStartDate);
            }
        }
        if (StrUtil.isNotBlank(request.yearMonthEnd())) {
            Date yearMonthEndDate = parseYearMonthToDateEndOfMonth(request.yearMonthEnd());
            if (yearMonthEndDate != null) {
                wrapper.le(StorageBillImportRecord::getImportYearMonth, yearMonthEndDate);
            }
        }
        
        boolean asc = "asc".equals(request.resolvedOrderType());
        SFunction<StorageBillImportRecord, ?> orderColumn =
                ORDER_COLUMN_MAP.getOrDefault(request.resolvedOrderColumn(), StorageBillImportRecord::getId);
        wrapper.orderBy(true, asc, orderColumn);
        wrapper.orderByDesc(StorageBillImportRecord::getCreatedTime);
        return wrapper;
    }

    private Map<Long, CommonTaskInfo> loadTaskInfo(List<StorageBillImportRecord> records) {
        Set<Long> taskIds = records.stream()
                .map(StorageBillImportRecord::getTaskId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        if (CollUtil.isEmpty(taskIds)) {
            return Collections.emptyMap();
        }
        Collection<CommonTaskInfo> tasks = commonTaskInfoService.selectByIds(taskIds);
        if (CollUtil.isEmpty(tasks)) {
            return Collections.emptyMap();
        }
        Map<Long, CommonTaskInfo> result = new HashMap<>(tasks.size());
        for (CommonTaskInfo task : tasks) {
            result.put(task.getId(), task);
        }
        return result;
    }

    private void validateUploadRequest(StorageBillImportUploadRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("请求参数不能为空");
        }
        if (request.getImportType() == null) {
            throw new IllegalArgumentException("导入类型不能为空");
        }
        if (StrUtil.isBlank(request.getInvoiceNo())) {
            throw new IllegalArgumentException("发票号不能为空");
        }
        if (StrUtil.isBlank(request.getFileKey())) {
            throw new IllegalArgumentException("上传文件不能为空");
        }
    }

    private void invalidateExistingRecords(String invoiceNo, String operator, Date now) {
        if (StrUtil.isBlank(invoiceNo)) {
            return;
        }
        LambdaUpdateWrapper<StorageBillImportRecord> updateWrapper = new LambdaUpdateWrapper<StorageBillImportRecord>()
                .eq(StorageBillImportRecord::getInvoiceNo, invoiceNo.trim())
                .eq(StorageBillImportRecord::getIsDeleted, 0)
                .eq(StorageBillImportRecord::getStatus, Status.VALID.getCode())
                .set(StorageBillImportRecord::getStatus, Status.INVALID.getCode());
        recordService.update(updateWrapper);
        // TODO 触发将底层记录失效
    }

    private JSONObject buildExtJson(StorageBillImportUploadRequest request) {
        JSONObject ext = new JSONObject();
        ext.put("fileKey", request.getFileKey());
        ext.put("importType", request.getImportType().getCode());
        ext.put("vendorCode", request.getVendorCode());
        ext.put("invoiceNo", request.getInvoiceNo());
        ext.put("countryCode", request.getCountryCode());
        return ext;
    }

    private FeeCommonTaskEnum resolveTaskEnum(Type type) {
        if (type == Type.RENT) {
            return FeeCommonTaskEnum.STORAGE_RENT_IMPORT;
        }
        return FeeCommonTaskEnum.STORAGE_BILL_IMPORT;
    }

    private String currentUserId() {
        return Optional.ofNullable(UserContext.getCurrentFeiShuUserId()).orElse("SYSTEM");
    }

    private Date toDate(LocalDate localDate, boolean endOfDay) {
        if (localDate == null) {
            return null;
        }
        LocalTime time = endOfDay ? LocalTime.MAX : LocalTime.MIN;
        return Date.from(localDate.atTime(time).atZone(ZONE_ID).toInstant());
    }

    private StorageBillImportRecord buildRecordEntity(StorageBillImportUploadRequest request, Long taskId) {
        StorageBillImportRecord entity = new StorageBillImportRecord();
        BeanUtils.copyProperties(request, entity, "importType", "fileKey", "importYearMonth");
        entity.setTaskId(taskId);
        entity.setImportType(request.getImportType().getCode());
        entity.setInvoiceNo(request.getInvoiceNo());
        entity.setFileName(request.getFileName());
        entity.setStatus(Status.VALID.getCode());
        // 将 String (YYYY-MM) 转换为 Date
        entity.setImportYearMonth(parseYearMonthToDate(request.getImportYearMonth()));
        entity.setProcessStatus(ProcessStatus.PENDING.getCode());
        entity.setExtJson(JSON.toJSONString(buildExtJson(request)));
        return entity;
    }

    /**
     * 将 YYYY-MM 格式的字符串转换为 Date（月份的第一天）
     */
    private Date parseYearMonthToDate(String yearMonth) {
        if (StrUtil.isBlank(yearMonth)) {
            return null;
        }
        try {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM");
            return sdf.parse(yearMonth.trim());
        } catch (ParseException e) {
            log.warn("【仓租账单导入】年月格式转换失败，yearMonth={}", yearMonth, e);
            return null;
        }
    }

    /**
     * 将 YYYY-MM 格式的字符串转换为 Date（月份的最后一天）
     */
    private Date parseYearMonthToDateEndOfMonth(String yearMonth) {
        if (StrUtil.isBlank(yearMonth)) {
            return null;
        }
        try {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM");
            Date firstDay = sdf.parse(yearMonth.trim());
            // 获取该月的最后一天
            java.util.Calendar cal = java.util.Calendar.getInstance();
            cal.setTime(firstDay);
            cal.set(Calendar.DAY_OF_MONTH, cal.getActualMaximum(Calendar.DAY_OF_MONTH));
            cal.set(Calendar.HOUR_OF_DAY, 23);
            cal.set(Calendar.MINUTE, 59);
            cal.set(Calendar.SECOND, 59);
            cal.set(Calendar.MILLISECOND, 999);
            return cal.getTime();
        } catch (ParseException e) {
            log.warn("【仓租账单导入】年月格式转换失败，yearMonth={}", yearMonth, e);
            return null;
        }
    }

    private static Map<String, SFunction<StorageBillImportRecord, ?>> initOrderColumnMap() {
        Map<String, SFunction<StorageBillImportRecord, ?>> map = new HashMap<>(5);
        map.put("id", StorageBillImportRecord::getId);
        map.put("created_time", StorageBillImportRecord::getCreatedTime);
        map.put("updated_time", StorageBillImportRecord::getUpdatedTime);
        map.put("start_date", StorageBillImportRecord::getStartDate);
        map.put("invoice_no", StorageBillImportRecord::getInvoiceNo);
        return map;
    }
}

