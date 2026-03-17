package org.bsq.tms.fee.modules.accrual.service.impl;

import static org.bsq.tms.fee.common.enums.BusinessLogTypeEnum.FEE_ACCRUAL;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.apache.commons.lang3.StringUtils;
import org.bsq.tms.common.service.ICommonTaskInfoService;
import org.bsq.tms.common.service.IOperationLogSaveService;
import org.bsq.tms.common.task.vo.TaskCreateVO;
import org.bsq.tms.fee.common.config.FeeManualEntryProperties;
import org.bsq.tms.fee.common.constants.task.FeeCommonTaskEnum;
import org.bsq.tms.fee.common.enums.InvalidStatusEnum;
import org.bsq.tms.fee.common.enums.ManualEntryEnums;
import org.bsq.tms.fee.common.util.DateUtils;
import org.bsq.tms.fee.common.util.SmartStringUtil;
import org.bsq.tms.fee.modules.accrual.core.router.BusinessTypeRouter;
import org.bsq.tms.fee.modules.accrual.domain.assembler.ManualEntryAssembler;
import org.bsq.tms.fee.modules.accrual.domain.dto.*;
import org.bsq.tms.fee.modules.accrual.domain.entity.*;
import org.bsq.tms.fee.modules.accrual.domain.validator.ManualEntryValidator;
import org.bsq.tms.fee.modules.accrual.domain.vo.ManualEntryDetailVO;
import org.bsq.tms.fee.modules.accrual.domain.vo.ManualEntryListConfigVO;
import org.bsq.tms.fee.modules.accrual.domain.vo.ManualEntryListVO;
import org.bsq.tms.fee.modules.accrual.domain.vo.ManualEntryBizInfoVO;
import org.bsq.tms.fee.modules.accrual.enums.BusinessTypeEnum;
import org.bsq.tms.fee.modules.accrual.enums.SourceTypeEnum;
import org.bsq.tms.fee.modules.accrual.mapper.FeeAccrualManualEntryMapper;
import org.bsq.tms.fee.modules.accrual.service.*;
import org.bsq.tms.fee.modules.base.domain.entity.BaseChannelShop;
import org.bsq.tms.fee.modules.base.domain.entity.BasePlatformChannel;
import org.bsq.tms.fee.modules.base.domain.entity.BaseWarehouse;
import org.bsq.tms.fee.modules.base.service.IBaseChannelShopService;
import org.bsq.tms.fee.modules.base.service.IBasePlatformChannelService;
import org.bsq.tms.fee.modules.base.service.IBaseWarehouseService;
import org.bsq.tms.fee.modules.reconciliation.domain.dto.ReconTaskMessage;
import org.bsq.tms.fee.modules.reconciliation.service.ReconTriggerAppService;
import org.bsq.tms.fee.modules.warehouseOrder.mapper.WarehouseOrderDetailMapper;
import org.bsq.tms.fee.modules.warehouseOrder.vo.WarehouseOrderDetailInfoVO;
import org.jeecg.bestqi.UserContext;
import org.slf4j.MDC;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;

import com.alibaba.fastjson.JSON;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;


/**
 * 费用补录应用服务
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FeeAccrualManualEntryAppServiceImpl implements FeeAccrualManualEntryAppService {

    private static final String LOG_MODULE = "FEE_MANUAL_ENTRY";
    private static final DateTimeFormatter ENTRY_NO_PREFIX_FORMATTER = DateTimeFormatter.BASIC_ISO_DATE;

    private final FeeAccrualManualEntryMapper manualEntryMapper;
    private final FeeAccrualManualEntryService manualEntryService;
    private final FeeAccrualManualEntryDetailService manualEntryDetailService;
    private final FeeAccrualManualEntryAttachmentService manualEntryAttachmentService;
    private final ManualEntryValidator manualEntryValidator;
    private final IFeeAccrualFeeMappingCategoryService feeAccrualFeeMappingCategoryService;
    private final IOperationLogSaveService operationLogSaveService;
    private final ICommonTaskInfoService commonTaskInfoService;
    private final BusinessTypeRouter businessTypeRouter;
    private final IBasePlatformChannelService channelService;
    private final IBaseChannelShopService shopService;
    private final FeeMappingCategoryAppService feeMappingCategoryAppService;
    private final FeeAccrualSnapshotService feeAccrualSnapshotService;
    private final FeeAccrualDetailService feeAccrualDetailService;

    private final IBaseWarehouseService baseWarehouseService;
    private final WarehouseOrderDetailMapper warehouseOrderDetailMapper;
    private final ReconTriggerAppService reconTriggerAppService;

    private static final Map<String, String> COLUMN_MAPPING = Map.of(
            "entry_id", "e.entry_id",
            "entryId", "e.entry_id",
            "entry_no", "e.entry_no",
            "entryNo", "e.entry_no",
            "billingDate", "e.billing_date",
            "createdTime", "e.created_time"
    );
    private static final int MAX_REACCRUAL_DAYS = 30;
    private static final List<String> DEFAULT_COLUMNS = List.of(
            "entryNo", "billingDate", "accrualMonth", "warehouseName",
            "channel", "storeCode", "accrualFlag", "totalAmount"
    );
    private static final Set<String> ALLOWED_COLUMNS = Set.of(
            "entryNo", "billingDate", "accrualMonth", "warehouseCode",
            "warehouseName", "country", "currency", "channel",
            "storeCode", "accrualFlag", "invalidFlag", "detailCount",
            "totalAmount", "attachmentFlag", "createdBy", "createdTime"
    );

    /**
     * 分页查询补录单
     */
    @Override
    public IPage<ManualEntryListVO> pageManualEntries(ManualEntryQueryRequest request) {
        validateQueryRequest(request);
        String traceId = Optional.ofNullable(MDC.get("traceId")).orElse("");
        log.info("【费用补录】分页查询开始，traceId={}，请求参数={}", traceId, JSONUtil.toJsonStr(request));

        Page<ManualEntryListVO> page = new Page<>(Optional.ofNullable(request.getPageNo()).orElse(1),
                Optional.ofNullable(request.getPageSize()).orElse(20));
        String orderColumn = COLUMN_MAPPING.getOrDefault(request.getColumn(), "e.billing_date");
        String orderType = "asc".equalsIgnoreCase(request.getOrder()) ? "ASC" : "DESC";
        IPage<ManualEntryListVO> result = manualEntryMapper.selectManualEntryPage(page, request, orderColumn, orderType);

        LambdaQueryWrapper<BaseWarehouse> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(BaseWarehouse::getWarehouseStatus, 1); // 1=可用
        Map<String, String> warehouseMap = baseWarehouseService.list(queryWrapper).stream().collect(Collectors.toMap(BaseWarehouse::getWarehouseCode, BaseWarehouse::getWarehouseDesc, (k1, k2) -> k1));
        result.getRecords().forEach(vo -> {
            vo.setInvalidFlagShow(InvalidStatusEnum.fromCode(vo.getInvalidFlag()).getDescription());
            Optional.ofNullable(warehouseMap.get(vo.getWarehouseCode())).ifPresent(vo::setWarehouseName);
        });
        log.info("【费用补录】分页查询完成，traceId={}，返回记录数={}", traceId, result.getRecords() == null ? 0 : result.getRecords().size());
        return result;
    }

    /**
     * 新建补录单
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createManualEntry(ManualEntrySaveRequest request) {
        manualEntryValidator.validateForSave(request);
        String traceId = Optional.ofNullable(MDC.get("traceId")).orElse("");
        log.info("【费用补录】开始新建补录单，traceId={}，请求参数={}", traceId, JSONUtil.toJsonStr(request));

        String operator = getOperator();
        String entryNo = generateEntryNo(request.getBillingDate());
        FeeAccrualManualEntry entry = ManualEntryAssembler.toEntryEntity(request);
        entry.setEntryNo(entryNo);
        entry.setAccrualFlag(ManualEntryEnums.AccrualFlag.NO.getCode());
        entry.setInvalidFlag(ManualEntryEnums.InvalidFlag.VALID.getCode());
        entry.setAttachmentFlag(ManualEntryEnums.AttachmentFlag.NO_ATTACHMENT.getCode());

        BigDecimal totalAmount = calculateTotalAmount(request.getDetails());
        entry.setTotalAmount(totalAmount);

        manualEntryService.save(entry);

        List<FeeAccrualManualEntryDetail> detailEntities = ManualEntryAssembler
                .toDetailEntities(entry.getEntryId(), request.getDetails());
        if (!CollectionUtils.isEmpty(detailEntities)) {
            manualEntryDetailService.saveBatch(detailEntities);
        }

        List<FeeAccrualManualEntryAttachment> attachmentEntities =
                ManualEntryAssembler.toAttachmentEntities(detailEntities, request.getDetails());
        if (!CollectionUtils.isEmpty(attachmentEntities)) {
            manualEntryAttachmentService.saveBatch(attachmentEntities);
            manualEntryService.update(Wrappers.<FeeAccrualManualEntry>lambdaUpdate()
                    .eq(FeeAccrualManualEntry::getEntryId, entry.getEntryId())
                    .set(FeeAccrualManualEntry::getAttachmentFlag, ManualEntryEnums.AttachmentFlag.HAS_ATTACHMENT.getCode()));
        }


        // 封装主表日志
        ManualEntryCompareDTO compareDTO = createCompareDTO(entry, request);

        saveFeeAccrualManualEntryOperationLog(LOG_MODULE, entry.getEntryId(), "新建补录单", null, compareDTO);

        log.info("【费用补录】补录单创建完成，traceId={}，补录单号={}，操作人={}", traceId, entryNo, operator);
        return entry.getEntryId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class, timeout = 30)
    public void updateManualEntry(ManualEntrySaveRequest request) {
        if (request.getEntryId() == null) {
            throw new IllegalArgumentException("补录单ID不能为空");
        }
        manualEntryValidator.validateForSave(request);

        FeeAccrualManualEntry exist = manualEntryService.getById(request.getEntryId());
        if (exist == null) {
            throw new IllegalArgumentException("补录单不存在");
        }
        if (Objects.equals(ManualEntryEnums.AccrualFlag.YES.getCode(), exist.getAccrualFlag())) {
            throw new IllegalArgumentException("补录单已参与计提，禁止编辑");
        }

        String traceId = Optional.ofNullable(MDC.get("traceId")).orElse("");
        log.info("【费用补录】开始编辑补录单，traceId={}，请求参数={}", traceId, JSONUtil.toJsonStr(request));
        String operator = getOperator();

        ManualEntryDetailVO beforeVO = queryDetail(exist.getEntryId());

        FeeAccrualManualEntry entry = new FeeAccrualManualEntry();
        BeanUtils.copyProperties(exist, entry);
        FeeAccrualManualEntry newData = ManualEntryAssembler.toEntryEntity(request);
        BeanUtils.copyProperties(newData, entry, "entryId", "entryNo", "accrualFlag", "invalidFlag",
                "attachmentFlag", "status");
        entry.setEntryId(exist.getEntryId());
        entry.setEntryNo(exist.getEntryNo());
        entry.setAccrualFlag(exist.getAccrualFlag());
        entry.setInvalidFlag(exist.getInvalidFlag());
        entry.setAttachmentFlag(exist.getAttachmentFlag());
        entry.setTotalAmount(calculateTotalAmount(request.getDetails()));

        manualEntryService.updateById(entry);

        removeExistingDetailsAndAttachments(exist.getEntryId());

        List<FeeAccrualManualEntryDetail> detailEntities = ManualEntryAssembler
                .toDetailEntities(entry.getEntryId(), request.getDetails());
        if (!CollectionUtils.isEmpty(detailEntities)) {
            manualEntryDetailService.saveBatch(detailEntities);
        }

        List<FeeAccrualManualEntryAttachment> attachmentEntities =
                ManualEntryAssembler.toAttachmentEntities(detailEntities, request.getDetails());
        int attachmentFlag = ManualEntryEnums.AttachmentFlag.NO_ATTACHMENT.getCode();
        if (!CollectionUtils.isEmpty(attachmentEntities)) {
            manualEntryAttachmentService.saveBatch(attachmentEntities);
            attachmentFlag = ManualEntryEnums.AttachmentFlag.HAS_ATTACHMENT.getCode();
        }

        manualEntryService.update(Wrappers.<FeeAccrualManualEntry>lambdaUpdate()
                .eq(FeeAccrualManualEntry::getEntryId, entry.getEntryId())
                .set(FeeAccrualManualEntry::getAttachmentFlag, attachmentFlag)
                .set(FeeAccrualManualEntry::getTotalAmount, entry.getTotalAmount()));

        // 封装编辑前的数据为 ManualEntryCompareDTO
        ManualEntryCompareDTO beforeCompareDTO = convertToBeforeCompareDTO(beforeVO);

        ManualEntryDetailVO after = queryDetail(exist.getEntryId());

        // 封装编辑后的数据为 ManualEntryCompareDTO
        ManualEntryCompareDTO afterCompareDTO = updateAfterCompareDTO(entry, after);

        saveFeeAccrualManualEntryOperationLog(LOG_MODULE, entry.getEntryId(), "编辑补录单", beforeCompareDTO,
                afterCompareDTO);
        log.info("【费用补录】编辑补录单完成，traceId={}，补录单号={}，操作人={}", traceId, entry.getEntryNo(), operator);
    }

    /**
     * 查询补录单详情
     */
    @Override
    public ManualEntryDetailVO queryDetail(Long entryId) {
        if (entryId == null) {
            throw new IllegalArgumentException("补录单ID不能为空");
        }
        FeeAccrualManualEntry entry = manualEntryService.getById(entryId);
        if (entry == null) {
            throw new IllegalArgumentException("补录单不存在");
        }
        List<FeeAccrualManualEntryDetail> details = manualEntryDetailService.lambdaQuery()
                .eq(FeeAccrualManualEntryDetail::getEntryId, entryId)
                .orderByAsc(FeeAccrualManualEntryDetail::getLineNo)
                .list();
        List<Long> detailIds = details.stream().map(FeeAccrualManualEntryDetail::getDetailId).collect(Collectors.toList());
        List<FeeAccrualManualEntryAttachment> attachments = new ArrayList<>();
        if (!detailIds.isEmpty()) {
            attachments = manualEntryAttachmentService.lambdaQuery()
                    .in(FeeAccrualManualEntryAttachment::getDetailId, detailIds)
                    .list();
        }
        return ManualEntryAssembler.toDetailVO(entry, details, attachments);
    }

    /**
     * 参与计提
     */
    @Override
    @Transactional(rollbackFor = Exception.class, timeout = 30)
    public void participateAccrual(ManualEntryParticipateRequest request) {
        if (CollUtil.isEmpty(request.getEntryIds())) {
            throw new IllegalArgumentException("请选择至少一条补录单");
        }
        String operator = getOperator();
        Date now = new Date();
        log.info("【费用补录】执行参与计提，traceId={}，补录单IDs={}", MDC.get("traceId"), JSONUtil.toJsonStr(request.getEntryIds()));
        for (Long entryId : request.getEntryIds()) {
            FeeAccrualManualEntry entry = manualEntryService.getById(entryId);
            if (entry == null) {
                throw new IllegalArgumentException("补录单不存在: " + entryId);
            }
            if (Objects.equals(entry.getInvalidFlag(), ManualEntryEnums.InvalidFlag.INVALID.getCode())) {
                throw new IllegalArgumentException("补录单已失效，无法参与计提: " + entry.getEntryNo());
            }
            if (Objects.equals(ManualEntryEnums.AccrualFlag.YES.getCode(), entry.getAccrualFlag())) {
                continue;
            }
            LocalDate billingDate = Optional.ofNullable(entry.getBillingDate())
                    .map(date -> date.toInstant()
                            .atZone(ZoneId.systemDefault())
                            .toLocalDate())
                    .orElse(null);
            if (billingDate.isBefore(LocalDate.now().minusMonths(2))) {
                throw new IllegalArgumentException("补录单计费时间超过2个月，无法参与计提: " + entry.getEntryNo());
            }
            // 封装参与计提前的状态数据
            ManualEntryAccrualCompareDTO beforeStatusDTO = new ManualEntryAccrualCompareDTO();
            beforeStatusDTO.setEntryId(entryId);
            beforeStatusDTO.setAccrualFlag(entry.getAccrualFlag() != null &&
                    Objects.equals(ManualEntryEnums.AccrualFlag.YES.getCode(), entry.getAccrualFlag())
                    ? ManualEntryEnums.AccrualFlag.YES.getDesc()
                    : ManualEntryEnums.AccrualFlag.NO.getDesc());

            // 先将补录数据写入计提表（如果失败会抛出异常，避免状态被错误更新）
            writeToAccrualTables(entry, now, operator);

            // 写入计提表成功后，再更新补录主表和明细表状态为已计提
            entry.setAccrualFlag(ManualEntryEnums.AccrualFlag.YES.getCode());
            entry.setAccrualTime(now);
            manualEntryService.updateById(entry);

            manualEntryDetailService.lambdaUpdate()
                    .eq(FeeAccrualManualEntryDetail::getEntryId, entryId)
                    .set(FeeAccrualManualEntryDetail::getAccrualFlag, ManualEntryEnums.AccrualFlag.YES.getCode())
                    .set(FeeAccrualManualEntryDetail::getAccrualTime, now)
                    .update();

            // 封装参与计提后的状态数据
            ManualEntryAccrualCompareDTO afterStatusDTO = new ManualEntryAccrualCompareDTO();
            afterStatusDTO.setEntryId(entryId);
            afterStatusDTO.setAccrualFlag(ManualEntryEnums.AccrualFlag.YES.getDesc());

            // 保存操作日志（使用带 HTML 渲染的方法）
            operationLogSaveService.saveOperationLog(LOG_MODULE, entryId, "参与计提", beforeStatusDTO, afterStatusDTO);
            log.info("【费用补录】补录单参与计提完成，补录单号={}，操作人={}", entry.getEntryNo(), operator);
        }
    }

    /**
     * 失效补录单
     */
    @Override
    @Transactional(rollbackFor = Exception.class, timeout = 30)
    public void invalidManualEntry(ManualEntryInvalidRequest request) {
        FeeAccrualManualEntry entry = manualEntryService.getById(request.getEntryId());
        if (entry == null) {
            throw new IllegalArgumentException("补录单不存在");
        }
        if (Objects.equals(entry.getInvalidFlag(), ManualEntryEnums.InvalidFlag.INVALID.getCode())) {
            throw new IllegalArgumentException("补录单已失效");
        }
        if (Objects.equals(ManualEntryEnums.AccrualFlag.YES.getCode(), entry.getAccrualFlag())) {
            throw new IllegalArgumentException("补录单已参与计提，无法失效");
        }
        String operator = getOperator();
        Date now = new Date();

        // 封装失效前的状态数据
        ManualEntryInvalidCompareDTO beforeStatusDTO = new ManualEntryInvalidCompareDTO();
        beforeStatusDTO.setEntryId(entry.getEntryId());
        beforeStatusDTO.setInvalidFlag(InvalidStatusEnum.fromCode(entry.getInvalidFlag()) != null
                ? InvalidStatusEnum.fromCode(entry.getInvalidFlag()).getDescription()
                : String.valueOf(entry.getInvalidFlag()));

        // 更新数据
        manualEntryService.lambdaUpdate()
                .eq(FeeAccrualManualEntry::getEntryId, entry.getEntryId())
                .set(FeeAccrualManualEntry::getInvalidFlag, ManualEntryEnums.InvalidFlag.INVALID.getCode())
                .set(FeeAccrualManualEntry::getInvalidTime, now)
                .set(FeeAccrualManualEntry::getInvalidBy, operator)
                .update();

        // 封装失效后的状态数据
        ManualEntryInvalidCompareDTO afterStatusDTO = new ManualEntryInvalidCompareDTO();
        afterStatusDTO.setEntryId(entry.getEntryId());
        afterStatusDTO.setInvalidFlag(InvalidStatusEnum.INVALID.getDescription());

        // 保存操作日志（使用带 HTML 渲染的方法）
        operationLogSaveService.saveOperationLog(LOG_MODULE, entry.getEntryId(), "失效补录单", beforeStatusDTO, afterStatusDTO);
        log.info("【费用补录】补录单已失效，补录单号={}，操作人={}", entry.getEntryNo(), operator);
    }

    /**
     * 提交导入任务
     */
    @Override
    public Long submitImportTask(ManualEntryImportRequest request) {
        String traceId = Optional.ofNullable(MDC.get("traceId")).orElse("");
        log.info("【费用补录】导入任务提交，traceId={}，请求参数={}", traceId, JSONUtil.toJsonStr(request));

        if (StrUtil.isBlank(request.getOssFilePath())) {
            throw new IllegalArgumentException("上传文件不能为空");
        }

        ManualEntryImportRequest payload = new ManualEntryImportRequest();
        payload.setOssFilePath(request.getOssFilePath());
        payload.setOriginFileName(request.getOriginFileName());

        TaskCreateVO taskCreateVO = new TaskCreateVO();
        taskCreateVO.setTaskDefinition(FeeCommonTaskEnum.FEE_MANUAL_ENTRY_IMPORT.build());
        taskCreateVO.setOriginPath(request.getOssFilePath());
        taskCreateVO.setOriginName(Optional.ofNullable(request.getOriginFileName()).orElse("费用补录导入.xlsx"));
        taskCreateVO.setParamJson(JSON.toJSONString(payload));

        return commonTaskInfoService.createTask(taskCreateVO);
    }

    /**
     * 提交导出任务
     */
    @Override
    public Long submitExportTask(ManualEntryExportRequest request) {
        String traceId = Optional.ofNullable(MDC.get("traceId")).orElse("");
        log.info("【费用补录】导出任务提交，traceId={}，请求参数={}", traceId, JSONUtil.toJsonStr(request));
        ManualEntryExportRequest payload = new ManualEntryExportRequest();
        payload.setSelectedEntryIds(request.getSelectedEntryIds());
        payload.setQueryCondition(request.getQueryCondition());

        TaskCreateVO taskCreateVO = new TaskCreateVO();
        taskCreateVO.setTaskDefinition(FeeCommonTaskEnum.FEE_MANUAL_ENTRY_EXPORT.build());
        taskCreateVO.setOriginPath("");
        taskCreateVO.setOriginName("manual-entry-export");
        taskCreateVO.setParamJson(JSON.toJSONString(payload));
        return commonTaskInfoService.createTask(taskCreateVO);
    }

    @Override
    public void reaccrual(ManualEntryReaccrualRequest request) {
        if (request == null || CollUtil.isEmpty(request.getEntryIds())) {
            throw new IllegalArgumentException("请选择至少一条补录单");
        }
        List<Long> entryIds = request.getEntryIds();
        List<FeeAccrualManualEntry> entries = manualEntryService.listByIds(entryIds);
        if (entries.size() != entryIds.size()) {
            Set<Long> existIds = entries.stream()
                    .map(FeeAccrualManualEntry::getEntryId)
                    .collect(Collectors.toSet());
            entryIds.stream()
                    .filter(id -> !existIds.contains(id))
                    .findFirst()
                    .ifPresent(id -> {
                        throw new IllegalArgumentException("补录单不存在: " + id);
                    });
        }
        String operator = getOperator();
        LocalDate today = LocalDate.now();
        for (FeeAccrualManualEntry entry : entries) {
            if (Objects.equals(entry.getInvalidFlag(), ManualEntryEnums.InvalidFlag.INVALID.getCode())) {
                throw new IllegalArgumentException("补录单已失效，无法重新计提: " + entry.getEntryNo());
            }
            LocalDate billingDate = Optional.ofNullable(entry.getBillingDate())
                    .map(date -> date.toInstant().atZone(ZoneId.systemDefault()).toLocalDate())
                    .orElseThrow(() -> new IllegalArgumentException("补录单计费日期缺失，无法重新计提: " + entry.getEntryNo()));
            long days = ChronoUnit.DAYS.between(billingDate, today);
            if (days > MAX_REACCRUAL_DAYS) {
                throw new IllegalArgumentException("补录单计费时间超过" + MAX_REACCRUAL_DAYS + "天，无法重新计提: " + entry.getEntryNo());
            }
            ManualEntryDetailVO beforeVO = queryDetail(entry.getEntryId());
            // TODO FEE-ACC-RECALC: 与费用计提重算任务联动
            operationLogSaveService.saveOperationLog(LOG_MODULE, entry.getEntryId(), "重新计提", beforeVO, request);
            log.info("【费用补录】重新计提占位，补录单号={}，操作人={}", entry.getEntryNo(), operator);
        }
    }

    @Override
    public ManualEntryBizInfoVO queryBizInfo(String businessCode) {
        ManualEntryBizInfoVO info = new ManualEntryBizInfoVO();
        if (StrUtil.isBlank(businessCode)) {
            return info;
        }

        LambdaQueryWrapper<FeeAccrualFeeMappingCategory> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(FeeAccrualFeeMappingCategory::getCategoryType, "BIZ")
                .eq(FeeAccrualFeeMappingCategory::getStatus, 1)
                .eq(FeeAccrualFeeMappingCategory::getIsDeleted, 0);
        List<FeeAccrualFeeMappingCategory> categories = feeAccrualFeeMappingCategoryService.list(queryWrapper);
        Map<String, String> categoryPathMap = categories.stream().collect(Collectors.toMap(FeeAccrualFeeMappingCategory::getCategoryCode, FeeAccrualFeeMappingCategory::getCategoryPath));
        Map<String, String> nameMap = categories.stream().collect(Collectors.toMap(FeeAccrualFeeMappingCategory::getCategoryCode, FeeAccrualFeeMappingCategory::getCategoryName));

        ManualEntryBizInfoVO record = (warehouseOrderDetailMapper.queryBizInfoByBusinessCode(businessCode));
        if (Objects.isNull(record)) {
            return info;
        }
        String businessType = record.getBusinessType();
        String channelCode = record.getChannelCode();
        String vcType = record.getVcType();
        String isDeliveryByEc = record.getIsDeliveryByEc();

        log.debug("从标准化记录确定业务类型: businessType={}, channelCode={}, vcType={}",
                businessType, channelCode, vcType);

        BusinessTypeEnum result = businessTypeRouter.route(businessType, channelCode, vcType, isDeliveryByEc);
        Optional.ofNullable(result).ifPresent(businessTypeEnum -> {
            String path = categoryPathMap.get(businessTypeEnum.getCode());
            if (StrUtil.isNotBlank(path)) {
                List<String> strings = Arrays.stream(path.split(StrUtil.SLASH)).toList();
                List<String> names = new ArrayList<>();
                strings.forEach(code -> names.add(nameMap.get(code)));
                record.setBizTypeList(names);
            }
        });
        return record;
    }

    @Override
    public String generateEntryNo(LocalDate billingDate) {
        String prefix = "BL" + billingDate.format(ENTRY_NO_PREFIX_FORMATTER);
        String maxEntryNo = manualEntryMapper.selectMaxEntryNo(prefix);
        int nextSequence = 1;
        if (StrUtil.isNotBlank(maxEntryNo) && maxEntryNo.length() >= prefix.length() + 4) {
            String sequencePart = maxEntryNo.substring(prefix.length());
            nextSequence = Integer.parseInt(sequencePart) + 1;
        }
        return prefix + String.format("%04d", nextSequence);
    }

    private BigDecimal calculateTotalAmount(List<ManualEntrySaveRequest.ManualEntryDetail> details) {
        if (CollectionUtils.isEmpty(details)) {
            return BigDecimal.ZERO;
        }
        return details.stream()
                .map(detail -> {
                    BigDecimal quantity = detail.getQuantity();
                    BigDecimal unitPrice = detail.getUnitPrice();
                    BigDecimal amount = detail.getAmount();
                    if (amount == null && quantity != null && unitPrice != null) {
                        amount = quantity.multiply(unitPrice).setScale(10, RoundingMode.HALF_UP);
                        detail.setAmount(amount);
                    }
                    return Optional.ofNullable(amount).orElse(BigDecimal.ZERO);
                })
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private void removeExistingDetailsAndAttachments(Long entryId) {
        List<FeeAccrualManualEntryDetail> existingDetails = manualEntryDetailService.lambdaQuery()
                .eq(FeeAccrualManualEntryDetail::getEntryId, entryId)
                .list();
        if (!existingDetails.isEmpty()) {
            List<Long> detailIds = existingDetails.stream()
                    .map(FeeAccrualManualEntryDetail::getDetailId)
                    .collect(Collectors.toList());
            if (!detailIds.isEmpty()) {
                manualEntryAttachmentService.remove(new LambdaQueryWrapper<FeeAccrualManualEntryAttachment>()
                        .in(FeeAccrualManualEntryAttachment::getDetailId, detailIds));
            }
        }
        manualEntryDetailService.remove(new LambdaQueryWrapper<FeeAccrualManualEntryDetail>()
                .eq(FeeAccrualManualEntryDetail::getEntryId, entryId));
    }

    private void validateQueryRequest(ManualEntryQueryRequest request) {

        if (StrUtil.isAllNotBlank(request.getBillingDateStart(), request.getBillingDateEnd())) {
            Date billingDateStart = DateUtil.parseDate(request.getBillingDateStart());
            Date billingDateEnd = DateUtil.parseDate(request.getBillingDateEnd());
            long diffInMillisecond = Math.abs(billingDateStart.getTime() - billingDateEnd.getTime());
            int convert = (int) TimeUnit.DAYS.convert(diffInMillisecond, TimeUnit.MILLISECONDS) + 1;
            if (convert > 182) {
                throw new IllegalArgumentException("查询计费时间间隔不能超过半年");
            }

            request.setBillingDateStart(DateUtil.endOfDay(billingDateStart).toDateStr());
            request.setBillingDateEnd(DateUtil.endOfDay(billingDateEnd).toDateStr());
        }

        if (StrUtil.isAllNotBlank(request.getCreatedTimeStart(), request.getCreatedTimeEnd())) {
            Date createdTimeStart = DateUtil.parseDate(request.getCreatedTimeStart());
            Date createdTimeEnd = DateUtil.parseDate(request.getCreatedTimeEnd());
            long diffInMillisecond = Math.abs(createdTimeStart.getTime() - createdTimeEnd.getTime());
            int convert = (int) TimeUnit.DAYS.convert(diffInMillisecond, TimeUnit.MILLISECONDS) + 1;
            if (convert > 182) {
                throw new IllegalArgumentException("查询创建时间间隔不能超过半年");
            }
            request.setCreatedTimeStart(DateUtil.endOfDay(createdTimeStart).toDateStr());
            request.setCreatedTimeEnd(DateUtil.endOfDay(createdTimeEnd).toDateStr());
        }
    }

    private List<String> parseColumns(String columnsJson) {
        if (StrUtil.isBlank(columnsJson)) {
            return DEFAULT_COLUMNS;
        }
        List<String> columns = JSON.parseArray(columnsJson, String.class);
        if (CollectionUtils.isEmpty(columns)) {
            return DEFAULT_COLUMNS;
        }
        return Collections.unmodifiableList(columns);
    }

    private List<ManualEntryListConfigVO.SortFieldVO> parseSortFields(String sortJson) {
        if (StrUtil.isBlank(sortJson)) {
            return Collections.emptyList();
        }
        List<ManualEntryListConfigSaveRequest.SortField> sortFields =
                JSON.parseArray(sortJson, ManualEntryListConfigSaveRequest.SortField.class);
        if (CollectionUtils.isEmpty(sortFields)) {
            return Collections.emptyList();
        }
        return sortFields.stream()
                .map(item -> ManualEntryListConfigVO.SortFieldVO.builder()
                        .field(item.getField())
                        .direction(item.getDirection())
                        .build())
                .collect(Collectors.toList());
    }

    private void validateColumns(List<String> columns) {
        for (String column : columns) {
            if (!ALLOWED_COLUMNS.contains(column)) {
                throw new IllegalArgumentException("字段[" + column + "]不支持配置");
            }
        }
    }

    private void validateSortFields(List<ManualEntryListConfigSaveRequest.SortField> sortFields) {
        for (ManualEntryListConfigSaveRequest.SortField sortField : sortFields) {
            if (!ALLOWED_COLUMNS.contains(sortField.getField())) {
                throw new IllegalArgumentException("排序字段[" + sortField.getField() + "]不支持配置");
            }
            String direction = StrUtil.blankToDefault(sortField.getDirection(), "ASC").toUpperCase();
            if (!"ASC".equals(direction) && !"DESC".equals(direction)) {
                throw new IllegalArgumentException("排序方向仅支持ASC或DESC");
            }
            sortField.setDirection(direction);
        }
    }

    private String getCurrentUserId() {
        String userId = UserContext.getCurrentFeiShuUserId();
        return StrUtil.blankToDefault(userId, "system");
    }

    private String getOperator() {
        String operationUser = UserContext.getCurrentFeiShuUserId();
        return StrUtil.blankToDefault(operationUser, "system");
    }

    private void saveFeeAccrualManualEntryOperationLog(String businessType, Long businessId, String operationType,
                                                       ManualEntryCompareDTO beforeObject, ManualEntryCompareDTO afterObject) {
        operationLogSaveService.saveOperationLogWithHtml(businessType, businessId, operationType, beforeObject, afterObject);
    }

    /**
     * 将 ManualEntryDetailVO 转换为 ManualEntryCompareDTO（用于编辑前数据封装）
     */
    private ManualEntryCompareDTO convertToBeforeCompareDTO(ManualEntryDetailVO detailVO) {
        // 创建基础 CompareDTO
        ManualEntryCompareDTO compareDTO = createBaseCompareDTOFromVO(detailVO);

        // 转换明细列表
        if (CollUtil.isNotEmpty(detailVO.getDetails())) {
            // 收集费用类型代码并构建映射
            List<String> feeTypeCodes = collectFeeTypeCodes(detailVO.getDetails());
            Map<String, FeeAccrualFeeMappingCategory> categoryMap = buildFeeCategoryMapping(feeTypeCodes);

            // 转换每个明细项
            List<ManualEntryCompareDTO.DetailItemDTO> detailItemDTOList =
                    detailVO.getDetails().stream()
                            .map(detail -> convertFromDetailItemVO(detail, categoryMap))
                            .collect(Collectors.toList());
            compareDTO.setItems(detailItemDTOList);
        }

        return compareDTO;
    }

    /**
     * 创建 ManualEntryCompareDTO（通用方法）
     *
     * @param entry   主表实体
     * @param request 请求对象（用于获取明细列表）
     * @return 封装好的 ManualEntryCompareDTO
     */
    private ManualEntryCompareDTO createCompareDTO(FeeAccrualManualEntry entry, ManualEntrySaveRequest request) {
        // 创建基础 CompareDTO
        ManualEntryCompareDTO compareDTO = createBaseCompareDTO(entry,
                entry.getChannel(), entry.getWarehouseCode(), entry.getStoreCode(), request.getBizTypeList());

        // 转换明细列表
        if (CollUtil.isNotEmpty(request.getDetails())) {
            // 收集费用类型代码并构建映射
            List<String> feeTypeCodes = collectFeeTypeCodesFromRequest(request.getDetails());
            Map<String, FeeAccrualFeeMappingCategory> categoryMap = buildFeeCategoryMapping(feeTypeCodes);

            // 转换每个明细项
            List<ManualEntryCompareDTO.DetailItemDTO> detailItemDTOList =
                    request.getDetails().stream()
                            .map(detail -> convertFromRequestDetail(detail, categoryMap))
                            .collect(Collectors.toList());
            compareDTO.setItems(detailItemDTOList);
        }

        return compareDTO;
    }


    private ManualEntryCompareDTO updateAfterCompareDTO(FeeAccrualManualEntry entry, ManualEntryDetailVO after) {
        // 创建基础 CompareDTO
        ManualEntryCompareDTO compareDTO = createBaseCompareDTO(entry,
                entry.getChannel(), entry.getWarehouseCode(), entry.getStoreCode(), after.getBizTypeList());

        // 转换明细列表
        if (CollUtil.isNotEmpty(after.getDetails())) {
            // 收集费用类型代码并构建映射
            List<String> feeTypeCodes = collectFeeTypeCodes(after.getDetails());
            Map<String, FeeAccrualFeeMappingCategory> categoryMap = buildFeeCategoryMapping(feeTypeCodes);

            // 转换每个明细项
            List<ManualEntryCompareDTO.DetailItemDTO> detailItemDTOList =
                    after.getDetails().stream()
                            .map(detail -> convertFromDetailItemVO(detail, categoryMap))
                            .collect(Collectors.toList());
            compareDTO.setItems(detailItemDTOList);
        }

        return compareDTO;
    }

    /**
     * 填充 ManualEntryCompareDTO 的转换字段（通用逻辑）
     *
     * @param compareDTO    要填充的对象
     * @param channelCode   渠道代码
     * @param warehouseCode 仓库代码
     * @param storeCode     店铺代码
     * @param bizTypeList   业务类型列表
     */
    private void fillCompareDTOFields(ManualEntryCompareDTO compareDTO, String channelCode,
                                      String warehouseCode, String storeCode, List<String> bizTypeList) {
        // 渠道前端code转实际文字
        BasePlatformChannel platformChannel = channelService.getByChannelCode(channelCode);
        compareDTO.setChannel(platformChannel == null ? channelCode : platformChannel.getChannelName());

        // 仓库前端code转实际文字
        BaseWarehouse warehouse = baseWarehouseService.getByWarehouseCode(warehouseCode);
        compareDTO.setWarehouse(warehouse == null ? warehouseCode : warehouse.getWarehouseDesc());

        // 店铺前端code转实际文字
        BaseChannelShop shop = shopService.getByStoreCode(storeCode);
        compareDTO.setShop(shop == null ? storeCode : shop.getShopName());

        // 业务类型code转实际文字
        if (bizTypeList != null && !bizTypeList.isEmpty()) {
            List<FeeAccrualFeeMappingCategory> categoryList = feeMappingCategoryAppService.getCategoryList(bizTypeList);
            List<String> category = categoryList.stream().map(FeeAccrualFeeMappingCategory::getCategoryName).toList();
            compareDTO.setBizTypeList(String.join("/", category));
        }
    }

    /**
     * 将补录数据写入计提表
     *
     * @param entry    补录单主表
     * @param now      当前时间
     * @param operator 操作人
     */
    private void writeToAccrualTables(FeeAccrualManualEntry entry, Date now, String operator) {
        log.info("【费用补录】开始写入计提表，补录单号={}", entry.getEntryNo());

        // 1. 查询补录明细列表
        List<FeeAccrualManualEntryDetail> detailList = manualEntryDetailService.lambdaQuery()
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
        FeeAccrualSnapshot snapshot = new FeeAccrualSnapshot();
        snapshot.setTaskId(entry.getEntryId().toString());
        snapshot.setBillingDate(entry.getBillingDate());
        snapshot.setWarehouseCode(entry.getWarehouseCode());
        snapshot.setBizTypeLevel1(entry.getBizTypeLevel1());
        snapshot.setBizTypeLevel2(entry.getBizTypeLevel2());
        snapshot.setBizTypeLevel3(entry.getBizTypeLevel3());
        snapshot.setTotalAmount(entry.getTotalAmount());
        snapshot.setBusinessCode(entry.getSystemOutboundNo());
        snapshot.setCurrency(entry.getCurrency());
        snapshot.setStatus("SUCCESS"); // 补录数据直接标记为成功
        snapshot.setSourceType(SourceTypeEnum.MANUAL.getCode()); // 来源类型：补录
        snapshot.setCalcTime(now);
        snapshot.setIssueFlag(0); // 正常，无异常
        snapshot.setRemark("补录单号：" + entry.getEntryNo());
        snapshot.setCreatedBy(operator);
        snapshot.setCreatedTime(now);
        snapshot.setUpdatedBy(operator);
        snapshot.setUpdatedTime(now);

        feeAccrualSnapshotService.save(snapshot);
        log.info("【费用补录】计提快照创建成功，accrualId={}", snapshot.getId());

        // 触发对账：补录创建的快照如果状态为SUCCESS，需要触发对账
        if (snapshot.getId() != null && "SUCCESS".equals(snapshot.getStatus())) {
            try {
                ReconTaskMessage message = ReconTaskMessage.builder()
                        .snapshotIds(List.of(snapshot.getId()))
                        .forceRefresh(true) // 计提触发时强制刷新对账
                        .billTriggered(false)
                        .build();
                reconTriggerAppService.triggerAccrualReconciliation(message);
            } catch (Exception e) {
                // 触发对账失败不影响主流程，继续执行
            }
        }

        boolean isIsaFlag = false;
        List<WarehouseOrderDetailInfoVO> warehouseOrders = Collections.emptyList();
        if (StrUtil.isNotBlank(entry.getIsa())) {
            // 根据isa查询IMS单据
            warehouseOrders = warehouseOrderDetailMapper.queryWarehouseOrderByIsa(entry.getIsa());
            if (CollUtil.isNotEmpty(warehouseOrders)) {
                isIsaFlag = true;
            }
        }
        // 4. 创建计提明细列表
        List<FeeAccrualDetail> accrualDetails = new ArrayList<>();
        if (isIsaFlag) {
            Map<String, List<FeeAccrualManualEntryDetail>> entryDetails = detailList.stream().filter(e -> StrUtil.equals(e.getFeeTypeLevel1(), "LAST_MILE_FEE") || StrUtil.equals(e.getFeeTypeLevel1(), "尾程费用")).collect(Collectors.groupingBy(e -> SmartStringUtil.getRowUnionKey(e.getFeeTypeLevel1(), e.getFeeTypeLevel2(), e.getFeeTypeLevel3())));
            for (Map.Entry<String, List<FeeAccrualManualEntryDetail>> detail : entryDetails.entrySet()) {
                List<FeeAccrualManualEntryDetail> entryDetailList = detail.getValue();
                FeeAccrualManualEntryDetail entryDetail = entryDetailList.get(0);
                // 总金额
                BigDecimal amountSum = entryDetailList.stream().map(FeeAccrualManualEntryDetail::getAmount).reduce(BigDecimal::add).orElse(BigDecimal.ZERO);
                // 总体积
                BigDecimal volumeSum = warehouseOrders.stream().map(WarehouseOrderDetailInfoVO::getVolumeCm3).reduce(BigDecimal::add).orElse(BigDecimal.ZERO);

                warehouseOrders.forEach(warehouseOrder -> {
                    FeeAccrualDetail accrualDetail = new FeeAccrualDetail();
                    packAccrualDetailInfo(entry, now, operator, warehouse, snapshot, entryDetail, accrualDetail);
                    // 数量和金额
                    accrualDetail.setQuantity(warehouseOrder.getQuantity() != null ? warehouseOrder.getQuantity() : 0);
                    accrualDetail.setUnitPrice(entryDetail.getUnitPrice());

                    // 分摊逻辑：单行的item单个体积 / 所有明细行行item总体积
                    BigDecimal rate = warehouseOrder.getVolumeCm3().divide(volumeSum, 6, RoundingMode.HALF_UP);
                    BigDecimal itemAmount = amountSum.multiply(rate).setScale(6, RoundingMode.HALF_UP);
                    accrualDetail.setAmount(itemAmount);
                    accrualDetail.setIsa(warehouseOrder.getIsa());
                    accrualDetail.setFcCode(warehouseOrder.getFcCode());
                    accrualDetail.setItemCode(warehouseOrder.getItem());
                    accrualDetail.setOverseasSku(warehouseOrder.getOverseasSku());
                    accrualDetail.setModel(warehouseOrder.getModel());
                    accrualDetail.setVolumeCbm(warehouseOrder.getVolumeCm3());
                    accrualDetail.setTransportMode(warehouseOrder.getShippingMethod());
                    accrualDetail.setWeightKg(warehouseOrder.getInnerBoxGrossWeight());

                    // 单个字段赋值
                    Integer productLabel = warehouseOrder.getProductLabel();
                    Integer boxLabel = warehouseOrder.getBoxLabel();
                    Integer palletLabel = warehouseOrder.getPalletLabel();
                    accrualDetail.setProductLabel(productLabel != null ? String.valueOf(productLabel) : null);
                    accrualDetail.setOuterLabel(boxLabel != null ? String.valueOf(boxLabel) : null);
                    accrualDetail.setPalletLabel(palletLabel);
                    accrualDetail.setOverlengthPalletLabel(warehouseOrder.getExtraPalletQuantity());
                    accrualDetail.setBoxCount(warehouseOrder.getBoxQuantity());
                    accrualDetail.setPalletCount(warehouseOrder.getPalletQuantity());

                    // 汇总字段赋值（单个值等于汇总值）
                    accrualDetail.setTotalProductLabel(productLabel);
                    accrualDetail.setTotalOuterLabel(boxLabel);
                    accrualDetail.setTotalPalletLabel(warehouseOrder.getPalletQuantity());
                    // 所有标签总数 = 产品标 + 外箱标 + 托盘标
                    int allLabelCount = (productLabel != null ? productLabel : 0) 
                            + (boxLabel != null ? boxLabel : 0) 
                            + (palletLabel != null ? palletLabel : 0);
                    accrualDetail.setAllLabelCount(allLabelCount > 0 ? allLabelCount : null);
                    accrualDetails.add(accrualDetail);
                });
            }
        } else {
            for (FeeAccrualManualEntryDetail manualDetail : detailList) {
                FeeAccrualDetail accrualDetail = new FeeAccrualDetail();
                packAccrualDetailInfo(entry, now, operator, warehouse, snapshot, manualDetail, accrualDetail);
                // 数量和金额
                accrualDetail.setQuantity(manualDetail.getQuantity() != null ? manualDetail.getQuantity().intValue() : 0);
                accrualDetail.setUnitPrice(manualDetail.getUnitPrice());
                accrualDetail.setAmount(manualDetail.getAmount());
                accrualDetail.setIsa(entry.getIsa());
                accrualDetails.add(accrualDetail);
            }
        }

        // 5. 批量保存计提明细
        if (!accrualDetails.isEmpty()) {
            feeAccrualDetailService.saveBatch(accrualDetails);
            log.info("【费用补录】计提明细保存成功，数量={}", accrualDetails.size());

            // 6. 更新补录明细表的 accrualDetailId 字段，建立与计提明细的关联
            for (int i = 0; i < detailList.size(); i++) {
                FeeAccrualManualEntryDetail manualDetail = detailList.get(i);
                FeeAccrualDetail accrualDetail = accrualDetails.get(i);

                manualEntryDetailService.lambdaUpdate()
                        .eq(FeeAccrualManualEntryDetail::getDetailId, manualDetail.getDetailId())
                        .set(FeeAccrualManualEntryDetail::getAccrualDetailId, accrualDetail.getId())
                        .update();
            }
            log.info("【费用补录】更新补录明细关联完成，补录单号={}", entry.getEntryNo());
        }

        // 7. 封装日志数据
        saveFeeAccrualOperationLog(snapshot, accrualDetails);

        log.info("【费用补录】写入计提表完成，补录单号={}，快照ID={}，明细数量={}",
                entry.getEntryNo(), snapshot.getId(), accrualDetails.size());
    }

    private void saveFeeAccrualOperationLog(FeeAccrualSnapshot snapshot, List<FeeAccrualDetail> accrualDetails) {
        AccrualSnapshotWriteCompareDTO compareDTO = new AccrualSnapshotWriteCompareDTO();
        BeanUtils.copyProperties(snapshot, compareDTO);
        //转换字段
        compareDTO.setTotalAmount(formatBigDecimal(snapshot.getTotalAmount()));
        compareDTO.setStatus(compareDTO.getStatus().equals("SUCCESS") ? "已计提" : "待计提");

        // 渠道信息
        Set<String> channels = accrualDetails.stream().map(FeeAccrualDetail::getChannel).collect(Collectors.toSet());
        List<BasePlatformChannel> platformChannels = channelService.getByChannelCodes(channels);
        Map<String, BasePlatformChannel> channelMap = platformChannels.stream()
                .collect(Collectors.toMap(BasePlatformChannel::getChannelCode, Function.identity(), (a, b) -> a));
        // 店铺 信息
        Set<String> shops = accrualDetails.stream().map(FeeAccrualDetail::getShopCode).collect(Collectors.toSet());
        List<BaseChannelShop> shopList = shopService.getByCodes(shops);
        Map<String, BaseChannelShop> shopMap = shopList.stream()
                .collect(Collectors.toMap(BaseChannelShop::getShopCode, Function.identity(), (a, b) -> a));
        //所有类别查询
        Set<String> categoryList = new HashSet<>();
        categoryList.addAll(accrualDetails.stream().map(FeeAccrualDetail::getBizTypeLevel1).collect(Collectors.toSet()));
        categoryList.addAll(accrualDetails.stream().map(FeeAccrualDetail::getBizTypeLevel2).collect(Collectors.toSet()));
        categoryList.addAll(accrualDetails.stream().map(FeeAccrualDetail::getBizTypeLevel3).collect(Collectors.toSet()));
        categoryList.addAll(accrualDetails.stream().map(FeeAccrualDetail::getFeeTypeLevel1).collect(Collectors.toSet()));
        categoryList.addAll(accrualDetails.stream().map(FeeAccrualDetail::getFeeTypeLevel2).collect(Collectors.toSet()));
        categoryList.addAll(accrualDetails.stream().map(FeeAccrualDetail::getFeeTypeLevel3).collect(Collectors.toSet()));
        List<FeeAccrualFeeMappingCategory> categories = feeMappingCategoryAppService.getCategoryList(categoryList);
        Map<String, FeeAccrualFeeMappingCategory> categoryMap = categories.stream()
                .collect(Collectors.toMap(FeeAccrualFeeMappingCategory::getCategoryCode, Function.identity(), (a, b) -> a));
        // 转换明细列表
        List<AccrualSnapshotWriteCompareDTO.DetailItemDTO> detailItemDTOList = new ArrayList<>();
        accrualDetails.forEach(detail -> {
            AccrualSnapshotWriteCompareDTO.DetailItemDTO detailItemDTO = new AccrualSnapshotWriteCompareDTO.DetailItemDTO();
            BeanUtils.copyProperties(detail, detailItemDTO);
            // 格式化bigDecimal
            detailItemDTO.setAmount(formatBigDecimal(detail.getAmount()));
            detailItemDTO.setUnitPrice(formatBigDecimal(detail.getUnitPrice()));
            detailItemDTO.setVolumeCbm(formatBigDecimal(detail.getVolumeCbm()));
            detailItemDTO.setWeightKg(formatBigDecimal(detail.getWeightKg()));
            //时间格式化
            detailItemDTO.setBillingDate(detail.getBillingDate().format(DateTimeFormatter.ofPattern("yyyy-MM-dd")));
            // 渠道前端code转实际文字
            BasePlatformChannel platformChannel = CollUtil.isNotEmpty(channelMap) ? channelMap.get(detail.getChannel()) : null;
            detailItemDTO.setChannel(platformChannel == null ? detail.getChannel() : platformChannel.getChannelName());

            // 店铺前端code转实际文字
            BaseChannelShop shop = CollUtil.isEmpty(shopMap) ? null : shopMap.get(detail.getShopCode());
            detailItemDTO.setShop(shop == null ? detail.getShopCode() : shop.getShopName());
            //类别信息
            detailItemDTO.setBizTypeLevel1(CollUtil.isNotEmpty(categoryMap) && Objects.nonNull(categoryMap.get(detail.getBizTypeLevel1())) ?
                    categoryMap.get(detail.getBizTypeLevel1()).getCategoryName() : detail.getBizTypeLevel1());
            detailItemDTO.setBizTypeLevel2(CollUtil.isNotEmpty(categoryMap) && Objects.nonNull(categoryMap.get(detail.getBizTypeLevel2())) ?
                    categoryMap.get(detail.getBizTypeLevel2()).getCategoryName() : detail.getBizTypeLevel2());
            detailItemDTO.setBizTypeLevel3(CollUtil.isNotEmpty(categoryMap) && Objects.nonNull(categoryMap.get(detail.getBizTypeLevel3())) ?
                    categoryMap.get(detail.getBizTypeLevel3()).getCategoryName() : detail.getBizTypeLevel3());
            detailItemDTO.setFeeTypeLevel1(CollUtil.isNotEmpty(categoryMap) && Objects.nonNull(categoryMap.get(detail.getFeeTypeLevel1())) ?
                    categoryMap.get(detail.getFeeTypeLevel1()).getCategoryName() : detail.getFeeTypeLevel1());
            detailItemDTO.setFeeTypeLevel2(CollUtil.isNotEmpty(categoryMap) && Objects.nonNull(categoryMap.get(detail.getFeeTypeLevel2())) ?
                    categoryMap.get(detail.getFeeTypeLevel2()).getCategoryName() : detail.getFeeTypeLevel2());
            detailItemDTO.setFeeTypeLevel3(CollUtil.isNotEmpty(categoryMap) && Objects.nonNull(categoryMap.get(detail.getFeeTypeLevel3())) ?
                    categoryMap.get(detail.getFeeTypeLevel3()).getCategoryName() : detail.getFeeTypeLevel3());

            detailItemDTOList.add(detailItemDTO);
        });

        compareDTO.setBizTypeLevel1(CollUtil.isNotEmpty(categoryMap) && Objects.nonNull(categoryMap.get(snapshot.getBizTypeLevel1())) ?
                categoryMap.get(snapshot.getBizTypeLevel1()).getCategoryName() : snapshot.getBizTypeLevel1());
        compareDTO.setBizTypeLevel2(CollUtil.isNotEmpty(categoryMap) && Objects.nonNull(categoryMap.get(snapshot.getBizTypeLevel2())) ?
                categoryMap.get(snapshot.getBizTypeLevel2()).getCategoryName() : snapshot.getBizTypeLevel2());
        compareDTO.setBizTypeLevel3(CollUtil.isNotEmpty(categoryMap) && Objects.nonNull(categoryMap.get(snapshot.getBizTypeLevel3())) ?
                categoryMap.get(snapshot.getBizTypeLevel3()).getCategoryName() : snapshot.getBizTypeLevel3());
        compareDTO.setItems(detailItemDTOList);

        // 保存操作日志（参照新建补录单的方式）
        operationLogSaveService.saveOperationLogWithHtml(FEE_ACCRUAL.getCode(), snapshot.getId(), "费用补录计提",
                null, compareDTO);
    }

    private static void packAccrualDetailInfo(FeeAccrualManualEntry entry, Date now, String operator, BaseWarehouse warehouse, FeeAccrualSnapshot snapshot, FeeAccrualManualEntryDetail manualDetail, FeeAccrualDetail accrualDetail) {
        // 关联快照ID
        accrualDetail.setSnapshotId(snapshot.getId());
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
        accrualDetail.setPayCompany(warehouse.getPayCompanyName());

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
        accrualDetail.setFeeDimension(manualDetail.getFeeTypeLevel3());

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
    }

    /**
     * 构建费用类型映射
     */
    private Map<String, FeeAccrualFeeMappingCategory> buildFeeCategoryMapping(List<String> feeTypeCodes) {
        if (CollUtil.isEmpty(feeTypeCodes)) {
            return Collections.emptyMap();
        }
        List<FeeAccrualFeeMappingCategory> feeMappingCategories =
                feeMappingCategoryAppService.getCategoryList(feeTypeCodes.stream().distinct().toList());
        return feeMappingCategories.stream()
                .collect(Collectors.toMap(FeeAccrualFeeMappingCategory::getCategoryCode,
                        Function.identity(), (a, b) -> a));
    }

    /**
     * 从ManualEntryDetailItemVO收集费用类型代码
     */
    private List<String> collectFeeTypeCodes(List<ManualEntryDetailVO.ManualEntryDetailItemVO> details) {
        List<String> feeTypeCodes = new ArrayList<>();
        details.forEach(detail -> {
            feeTypeCodes.add(detail.getFeeTypeLevel1());
            feeTypeCodes.add(detail.getFeeTypeLevel2());
            feeTypeCodes.add(detail.getFeeTypeLevel3());
        });
        return feeTypeCodes;
    }

    /**
     * 从ManualEntryDetail收集费用类型代码
     */
    private List<String> collectFeeTypeCodesFromRequest(List<ManualEntrySaveRequest.ManualEntryDetail> details) {
        List<String> feeTypeCodes = new ArrayList<>();
        details.forEach(detail -> {
            feeTypeCodes.add(detail.getFeeTypeLevel1());
            feeTypeCodes.add(detail.getFeeTypeLevel2());
            feeTypeCodes.add(detail.getFeeTypeLevel3());
        });
        return feeTypeCodes;
    }

    /**
     * 转换费用类型代码为名称
     */
    private String convertFeeTypeCodeToName(String feeTypeCode,
                                            Map<String, FeeAccrualFeeMappingCategory> categoryMap) {
        FeeAccrualFeeMappingCategory category = categoryMap.get(feeTypeCode);
        return category != null ? category.getCategoryName() : feeTypeCode;
    }

    /**
     * 填充DetailItemDTO的公共字段
     */
    private void fillDetailItemDTOCommonFields(ManualEntryCompareDTO.DetailItemDTO detailItemDTO,
                                               String feeTypeLevel1, String feeTypeLevel2, String feeTypeLevel3,
                                               BigDecimal amount, BigDecimal quantity, BigDecimal unitPrice,
                                               String overseasSku, String itemCode, String model, String remark,
                                               Map<String, FeeAccrualFeeMappingCategory> categoryMap) {

        // 转换费用类型代码为名称
        detailItemDTO.setFeeTypeLevel1(convertFeeTypeCodeToName(feeTypeLevel1, categoryMap));
        detailItemDTO.setFeeTypeLevel2(convertFeeTypeCodeToName(feeTypeLevel2, categoryMap));
        detailItemDTO.setFeeTypeLevel3(convertFeeTypeCodeToName(feeTypeLevel3, categoryMap));

        // 格式化金额字段
        detailItemDTO.setAmount(formatBigDecimal(amount));
        detailItemDTO.setQuantity(formatBigDecimal(quantity));
        detailItemDTO.setUnitPrice(formatBigDecimal(unitPrice));

        // 修复空字符串
        detailItemDTO.setOverseasSku(fixNullStr(overseasSku));
        detailItemDTO.setItemCode(fixNullStr(itemCode));
        detailItemDTO.setModel(fixNullStr(model));
        detailItemDTO.setRemark(fixNullStr(remark));
    }

    /**
     * 从ManualEntryDetailItemVO创建DetailItemDTO
     */
    private ManualEntryCompareDTO.DetailItemDTO convertFromDetailItemVO(
            ManualEntryDetailVO.ManualEntryDetailItemVO detail,
            Map<String, FeeAccrualFeeMappingCategory> categoryMap) {

        ManualEntryCompareDTO.DetailItemDTO detailItemDTO = new ManualEntryCompareDTO.DetailItemDTO();
        BeanUtils.copyProperties(detail, detailItemDTO);

        fillDetailItemDTOCommonFields(detailItemDTO,
                detail.getFeeTypeLevel1(), detail.getFeeTypeLevel2(), detail.getFeeTypeLevel3(),
                detail.getAmount(), detail.getQuantity(), detail.getUnitPrice(),
                detail.getOverseasSku(), detail.getItemCode(), detail.getModel(), detail.getRemark(),
                categoryMap);

        // 附件处理
        if (CollUtil.isNotEmpty(detail.getAttachments())) {
            List<ManualEntryDetailVO.ManualEntryAttachmentVO> attachments = detail.getAttachments();
            List<ManualEntryCompareDTO.AttachmentItemDTO> attachmentItemDTOS =
                    BeanUtil.copyToList(attachments, ManualEntryCompareDTO.AttachmentItemDTO.class);
            detailItemDTO.setAttachments(attachmentItemDTOS);
        } else {
            detailItemDTO.setAttachments(new ArrayList<>());
        }

        return detailItemDTO;
    }

    /**
     * 从ManualEntryDetail创建DetailItemDTO
     */
    private ManualEntryCompareDTO.DetailItemDTO convertFromRequestDetail(
            ManualEntrySaveRequest.ManualEntryDetail detail,
            Map<String, FeeAccrualFeeMappingCategory> categoryMap) {

        ManualEntryCompareDTO.DetailItemDTO detailItemDTO = new ManualEntryCompareDTO.DetailItemDTO();
        BeanUtils.copyProperties(detail, detailItemDTO);

        fillDetailItemDTOCommonFields(detailItemDTO,
                detail.getFeeTypeLevel1(), detail.getFeeTypeLevel2(), detail.getFeeTypeLevel3(),
                detail.getAmount(), detail.getQuantity(), detail.getUnitPrice(),
                detail.getOverseasSku(), detail.getItemCode(), detail.getModel(), detail.getRemark(),
                categoryMap);

        // 附件处理
        List<ManualEntrySaveRequest.ManualEntryAttachment> detailAttachments = detail.getAttachments();
        detailItemDTO.setAttachments(CollUtil.isEmpty(detailAttachments) ? new ArrayList<>() :
                BeanUtil.copyToList(detailAttachments, ManualEntryCompareDTO.AttachmentItemDTO.class));

        return detailItemDTO;
    }

    /**
     * 创建基础的ManualEntryCompareDTO（从FeeAccrualManualEntry）
     */
    private ManualEntryCompareDTO createBaseCompareDTO(FeeAccrualManualEntry entry,
                                                       String channelCode, String warehouseCode, String storeCode, List<String> bizTypeList) {
        ManualEntryCompareDTO compareDTO = new ManualEntryCompareDTO();
        BeanUtils.copyProperties(entry, compareDTO);

        // 填充转换后的字段
        fillCompareDTOFields(compareDTO, channelCode, warehouseCode, storeCode, bizTypeList);

        // 设置账期日期
        compareDTO.setBillingDate(DateUtils.date2StrDate(entry.getBillingDate()));

        return compareDTO;
    }

    /**
     * 创建基础的ManualEntryCompareDTO（从ManualEntryDetailVO）
     */
    private ManualEntryCompareDTO createBaseCompareDTOFromVO(ManualEntryDetailVO detailVO) {
        ManualEntryCompareDTO compareDTO = new ManualEntryCompareDTO();
        BeanUtils.copyProperties(detailVO, compareDTO);

        // 填充转换后的字段
        fillCompareDTOFields(compareDTO, detailVO.getChannel(), detailVO.getWarehouseCode(),
                detailVO.getStoreCode(), detailVO.getBizTypeList());

        // 设置账期日期
        compareDTO.setBillingDate(DateUtils.localDate2StrDate(detailVO.getBillingDate()));

        return compareDTO;
    }

    private BigDecimal formatBigDecimal(BigDecimal value) {
        if (value == null) {
            return null;
        }
        return new BigDecimal(value.stripTrailingZeros().toPlainString());
    }

    private static String fixNullStr(String str) {
        return StringUtils.isBlank(str) ? "" : str;
    }
}

