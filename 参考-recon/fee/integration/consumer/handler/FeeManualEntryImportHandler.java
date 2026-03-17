package org.bsq.tms.fee.integration.consumer.handler;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson.JSON;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.common.constants.TaskStatusEnum;
import org.bsq.tms.common.handler.ExcelHandler;
import org.bsq.tms.common.service.ICustomerCommonService;
import org.bsq.tms.common.service.IOperationLogSaveService;
import org.bsq.tms.common.task.entity.CommonTaskInfo;
import org.bsq.tms.common.task.vo.TaskResultVO;
import org.bsq.tms.fee.common.constants.task.FeeCommonTaskEnum;
import org.bsq.tms.fee.common.enums.FeeMappingEnums;
import org.bsq.tms.fee.common.enums.ManualEntryEnums;
import org.bsq.tms.fee.common.util.DateUtils;
import org.bsq.tms.fee.common.util.ExcelUtils;
import org.bsq.tms.fee.modules.accrual.domain.dto.ManualEntryExcelDTO;
import org.bsq.tms.fee.modules.accrual.domain.dto.ManualEntryImportCompareDTO;
import org.bsq.tms.fee.modules.accrual.domain.dto.ManualEntryImportDTO;
import org.bsq.tms.fee.modules.accrual.domain.dto.ManualEntryImportRequest;
import org.bsq.tms.fee.modules.accrual.domain.entity.FeeAccrualFeeMappingCategory;
import org.bsq.tms.fee.modules.accrual.domain.entity.FeeAccrualManualEntry;
import org.bsq.tms.fee.modules.accrual.domain.entity.FeeAccrualManualEntryDetail;
import org.bsq.tms.fee.modules.accrual.domain.validator.ManualEntryImportDataValidator;
import org.bsq.tms.fee.modules.accrual.domain.vo.ManualEntryBizInfoVO;
import org.bsq.tms.fee.modules.accrual.service.*;
import org.bsq.tms.fee.modules.base.domain.entity.BaseChannelShop;
import org.bsq.tms.fee.modules.base.domain.entity.BasePlatformChannel;
import org.bsq.tms.fee.modules.base.domain.entity.BaseWarehouse;
import org.bsq.tms.fee.modules.base.service.IBaseChannelShopService;
import org.bsq.tms.fee.modules.base.service.IBasePlatformChannelService;
import org.bsq.tms.fee.modules.base.service.IBaseWarehouseService;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.io.File;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

import static org.bsq.tms.fee.common.enums.BusinessLogTypeEnum.MANUAL_ENTRY_IMPORT;

/**
 * 费用补录导入处理器
 *
 * @author tms
 * @since 2025-11-19
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class FeeManualEntryImportHandler implements ICustomerCommonService {

    private final ManualEntryImportDataValidator validator;
    private final ManualEntryImportDataService dataService;
    private final FeeAccrualManualEntryService manualEntryService;
    private final FeeAccrualManualEntryAppService manualEntryAppService;
    private final FeeAccrualManualEntryDetailService manualEntryDetailService;
    private final IOperationLogSaveService operationLogSaveService;
    private final IBasePlatformChannelService platformChannelService;
    private final IBaseChannelShopService baseChannelShopService;
    private final IBaseWarehouseService baseWarehouseService;
    private final FeeMappingCategoryAppService feeMappingCategoryAppService;
    private final ExcelHandler excelHandler;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public TaskResultVO invoke(CommonTaskInfo task) {
        TaskResultVO.TaskResultVOBuilder builder = TaskResultVO.builder();

        try {
            log.info("开始处理费用补录导入任务, taskId: {}", task.getId());

            // 1. 解析参数
            ManualEntryImportRequest request = JSON.parseObject(task.getParamJson(), ManualEntryImportRequest.class);

            // 2. 解析Excel
            List<ManualEntryImportDTO> dataList = ExcelUtils.parseManualEntryExcel(request);
            log.info("Excel解析完成，共 {} 行数据", dataList.size());

            if (CollUtil.isEmpty(dataList)) {
                builder.taskStatusEnum(TaskStatusEnum.FAILED);
                builder.targetPath(task.getOriginPath());
                builder.targetFileName(task.getOriginName());
                builder.reason("Excel文件中没有有效数据");
                return builder.build();
            }

            // 3. 预加载校验数据
            Map<String, Set<String>> skuItemMapping = dataService.getSkuItemMapping();
            Map<String, String> warehouseMapping = dataService.getWarehouseMapping();
            Map<String, String> channelMapping = dataService.getChannelMapping();
            Map<String, String> countryMapping = dataService.getCountryMapping();
            Map<String, String> shopMapping = dataService.getShopMapping();
            Set<String> validCurrencies = dataService.getValidCurrencies();
            Set<String> validUnits = dataService.getValidUnits();

            // 4. 校验数据
            validateAllData(dataList, countryMapping, warehouseMapping, channelMapping,
                    shopMapping, validCurrencies, validUnits, skuItemMapping);

            // 5. 统计校验结果
            List<ManualEntryImportDTO> errorDataList = dataList.stream()
                    .filter(ManualEntryImportDTO::hasErrors)
                    .toList();
            List<ManualEntryImportDTO> validDataList = dataList.stream()
                    .filter(dto -> !dto.hasErrors())
                    .collect(Collectors.toList());

            log.info("数据校验完成，成功: {} 行，失败: {} 行", validDataList.size(), errorDataList.size());

            // 转换为Excel DTO
            List<ManualEntryExcelDTO> excelDTOList = dataList.stream()
                    .map(ManualEntryImportDTO::toExcelDTO)
                    .collect(Collectors.toList());

            // 6. 根据需求，一行校验失败，整个excel都导入失败
            if (!errorDataList.isEmpty()) {
                String ossUrl = excelHandler.generateAndUploadFile(excelDTOList, ManualEntryExcelDTO.class, "费用补录导入错误", FeeCommonTaskEnum.FEE_MANUAL_ENTRY_IMPORT.getOssModule());
                log.info("存在校验错误，生成错误文件: {}", ossUrl);

                builder.taskStatusEnum(TaskStatusEnum.FAILED);
                builder.targetPath(ossUrl);
                builder.targetFileName(ossUrl.substring(ossUrl.lastIndexOf(File.separator) + 1));
                builder.reason(String.format("导入失败，共%d条数据，%d条校验失败", dataList.size(), errorDataList.size()));
                return builder.build();
            }

            // 7. 保存有效数据
            saveValidData(validDataList, task);
            log.info("有效数据保存完成，共 {} 条", validDataList.size());

            builder.taskStatusEnum(TaskStatusEnum.COMPLETED);
            builder.reason(String.format("导入成功，共%d条", validDataList.size()));

        } catch (Exception e) {
            log.error("费用补录导入任务处理失败, taskId: {}", task.getId(), e);
            builder.taskStatusEnum(TaskStatusEnum.FAILED);
            builder.reason("导入失败: " + e.getMessage());
        }

        return builder.build();
    }

    /**
     * 校验所有数据
     */
    private void validateAllData(List<ManualEntryImportDTO> dataList,
                                 Map<String, String> countryMapping,
                                 Map<String, String> warehouseMapping,
                                 Map<String, String> channelMapping,
                                 Map<String, String> shopMapping,
                                 Set<String> validCurrencies,
                                 Set<String> validUnits,
                                 Map<String, Set<String>> skuItemMapping) {

        log.info("开始校验数据，共 {} 行", dataList.size());

        validator.preloadCategoryData(
                FeeMappingEnums.CategoryType.FEE.getCode(),
                FeeMappingEnums.CategoryType.BIZ.getCode());

        try {
            // 1. 逐行校验
            for (ManualEntryImportDTO dto : dataList) {
                fillWarehouseOrderInfo(dto);

                // 必填字段校验
                validator.validateRequiredFields(dto);

                // 格式校验
                validator.validateBillingDate(dto);
                validator.validateNumberFields(dto);

                // 数据库校验
                validator.validateCountry(dto, countryMapping);
                validator.validateWarehouse(dto, warehouseMapping);
                validator.validateChannel(dto, channelMapping);
                validator.validateShop(dto, shopMapping);
                validator.validateCurrency(dto, validCurrencies);
                validator.validateUnit(dto, validUnits);
                validator.validateSkuItemMapping(dto, skuItemMapping);

                // 获取Model（如果海外仓SKU和item都存在）
                if (StrUtil.isNotBlank(dto.getOverseasSku()) && StrUtil.isNotBlank(dto.getItem())) {
                    String model = dataService.getModelBySkuAndItem(dto.getOverseasSku().trim(), dto.getItem().trim());
                    dto.setModel(model);
                }

                // 费用分类校验
                validator.validateFeeCategoryHierarchy(dto);

                // 业务分类校验
                validator.validateBizCategoryHierarchy(dto);
            }
        } finally {
            validator.clearCategoryData();
        }

        log.info("数据校验完成");
    }

    /**
     * 填充有效数据
     */
    private void fillWarehouseOrderInfo(ManualEntryImportDTO dto) {
        if (StrUtil.isBlank(dto.getSystemOutboundNo())) {
            return;
        }
        ManualEntryBizInfoVO bizInfo = manualEntryAppService.queryBizInfo(dto.getSystemOutboundNo());
        if (StrUtil.isBlank(dto.getWarehouse()) && StrUtil.isNotBlank(bizInfo.getWarehouseName())) {
            dto.setWarehouse(bizInfo.getWarehouseName());
        }
        if (StrUtil.isBlank(dto.getChannel()) && StrUtil.isNotBlank(bizInfo.getChannelCode())) {
            dto.setChannel(bizInfo.getChannelCode());
        }
        if (StrUtil.isBlank(dto.getCountry()) && StrUtil.isNotBlank(bizInfo.getCountryCode())) {
            dto.setCountry(bizInfo.getCountryCode());
        }
        if (StrUtil.isBlank(dto.getCurrency()) && StrUtil.isNotBlank(bizInfo.getCurrencyCode())) {
            dto.setCurrency(bizInfo.getCurrencyCode());
        }
        if (StrUtil.isBlank(dto.getSystemOutboundNo()) && StrUtil.isNotBlank(bizInfo.getBusinessCode())) {
            dto.setSystemOutboundNo(bizInfo.getBusinessCode());
        }
        if (StrUtil.isBlank(dto.getIsa()) && StrUtil.isNotBlank(bizInfo.getIsa())) {
            dto.setIsa(bizInfo.getIsa());
        }
        if (StrUtil.isBlank(dto.getOverseasOrderNo()) && StrUtil.isNotBlank(bizInfo.getOverseasOrderCode())) {
            dto.setOverseasOrderNo(bizInfo.getOverseasOrderCode());
        }
        if (StrUtil.isBlank(dto.getPlatformOrderNo()) && StrUtil.isNotBlank(bizInfo.getPlatformOrderCode())) {
            dto.setPlatformOrderNo(bizInfo.getPlatformOrderCode());
        }
        if (StrUtil.isBlank(dto.getShop()) && StrUtil.isNotBlank(bizInfo.getShopName())) {
            dto.setShop(bizInfo.getShopName());
        }
        if (StrUtil.isAllBlank(dto.getBizTypeLevel1(), dto.getBizTypeLevel2(), dto.getBizTypeLevel3()) && CollUtil.isNotEmpty(bizInfo.getBizTypeList())) {
            dto.setBizTypeLevel1(bizInfo.getBizTypeList().size() > 0 ? bizInfo.getBizTypeList().get(0) : StrUtil.EMPTY);
            dto.setBizTypeLevel2(bizInfo.getBizTypeList().size() > 1 ? bizInfo.getBizTypeList().get(1) : StrUtil.EMPTY);
            dto.setBizTypeLevel3(bizInfo.getBizTypeList().size() > 2 ? bizInfo.getBizTypeList().get(2) : StrUtil.EMPTY);
        }
    }

    /**
     * 保存有效数据（按公共字段分组）
     */
    private void saveValidData(List<ManualEntryImportDTO> validDataList, CommonTaskInfo task) {
        if (CollUtil.isEmpty(validDataList)) {
            return;
        }

        // 按公共字段分组
        Map<String, List<ManualEntryImportDTO>> groupedData = validDataList.stream()
                .collect(Collectors.groupingBy(this::buildCommonFieldsKey));

        log.info("费用补录数据分组完成，共 {} 个分组", groupedData.size());

        int totalDetailCount = 0;
        List<String> entryNos = new ArrayList<>();
        // 为每个分组创建主表记录和明细记录
        for (Map.Entry<String, List<ManualEntryImportDTO>> entry : groupedData.entrySet()) {
            String groupKey = entry.getKey();
            List<ManualEntryImportDTO> groupData = entry.getValue();

            log.info("处理分组: {}, 明细条数: {}", groupKey, groupData.size());

            // 获取分组的第一行数据作为主表数据
            ManualEntryImportDTO firstRow = groupData.get(0);

            // 1. 生成补录单号
            // 使用 DateTimeFormatter 来解析不同的日期格式
            LocalDate date = parseBillingDate(firstRow.getBillingDate());
            String entryNo = manualEntryAppService.generateEntryNo(date);
            entryNos.add(entryNo);

            // 2. 创建主表记录
            FeeAccrualManualEntry mainEntry = createMainEntry(firstRow, entryNo, task);

            // 计算该分组的合计金额
            BigDecimal totalAmount = groupData.stream()
                    .map(e-> e.getParsedTotalAmount().setScale(10, RoundingMode.HALF_UP))
                    .filter(parsedTotalAmount -> parsedTotalAmount.compareTo(BigDecimal.ZERO) > 0)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            mainEntry.setTotalAmount(totalAmount);

            // 保存主表
            manualEntryService.save(mainEntry);

            // 3. 创建明细表记录
            List<FeeAccrualManualEntryDetail> detailList = new ArrayList<>();
            for (int i = 0; i < groupData.size(); i++) {
                ManualEntryImportDTO dto = groupData.get(i);

                FeeAccrualManualEntryDetail detail = createDetailEntry(dto, mainEntry.getEntryId(), i + 1, task);
                detailList.add(detail);
            }

            // 批量保存明细
            manualEntryDetailService.saveBatch(detailList, 500);
            totalDetailCount += detailList.size();

            log.info("分组保存完成，补录单号: {}, 明细条数: {}", entryNo, detailList.size());

            // 记录操作日志
            saveOperationLog(mainEntry, detailList);
        }
        log.info("费用补录数据保存完成，共 {} 个补录单: {}, 总明细条数: {}",
                entryNos.size(), String.join(", ", entryNos), totalDetailCount);
    }

    /**
     * 构建公共字段分组key
     * 包含[计费时间]到[海外仓SKU]的所有字段
     */
    private String buildCommonFieldsKey(ManualEntryImportDTO dto) {
        return String.join("#|#",
                Objects.toString(dto.getBillingDate(), ""),
                Objects.toString(dto.getCountryCode(), ""),
                Objects.toString(dto.getWarehouseCode(), ""),
                Objects.toString(dto.getChannelCode(), ""),
                Objects.toString(dto.getShopCode(), ""),
                Objects.toString(dto.getCurrency(), ""),
                Objects.toString(dto.getSystemOutboundNo(), ""),
                Objects.toString(dto.getPlatformOrderNo(), ""),
                Objects.toString(dto.getIsa(), ""),
                Objects.toString(dto.getOverseasOrderNo(), "")
        );
    }

    /**
     * 创建主表记录
     */
    private FeeAccrualManualEntry createMainEntry(ManualEntryImportDTO firstRow, String entryNo, CommonTaskInfo task) {
        FeeAccrualManualEntry mainEntry = new FeeAccrualManualEntry();
        mainEntry.setEntryNo(entryNo);
        mainEntry.setBillingDate(firstRow.getParsedBillingDate());

        // 设置所属月份（YYYY-MM格式）
        SimpleDateFormat monthFormat = new SimpleDateFormat("yyyy-MM");
        mainEntry.setAccrualMonth(monthFormat.format(firstRow.getParsedBillingDate()));

        mainEntry.setWarehouseCode(firstRow.getWarehouseCode());
        mainEntry.setCountry(firstRow.getCountryCode());
        mainEntry.setCurrency(firstRow.getCurrency());
        mainEntry.setChannel(firstRow.getChannelCode());
        mainEntry.setStoreCode(firstRow.getShopCode());
        mainEntry.setBizTypeLevel1(firstRow.getBizTypeLevel1Code());
        mainEntry.setBizTypeLevel2(firstRow.getBizTypeLevel2Code());
        mainEntry.setBizTypeLevel3(firstRow.getBizTypeLevel3Code());
        mainEntry.setSystemOutboundNo(firstRow.getSystemOutboundNo());
        mainEntry.setOverseasOrderNo(firstRow.getOverseasOrderNo());
        mainEntry.setPlatformOrderNo(firstRow.getPlatformOrderNo());
        mainEntry.setIsa(firstRow.getIsa());
        mainEntry.setBizDocNo(firstRow.getRemark());

        mainEntry.setAttachmentFlag(0); // 暂无附件
        mainEntry.setAccrualFlag(ManualEntryEnums.AccrualFlag.NO.getCode()); // 未参与计提
        mainEntry.setInvalidFlag(0); // 正常状态
        mainEntry.setLastImportBatch(task.getId().toString());
        return mainEntry;
    }

    /**
     * 创建明细记录
     */
    private FeeAccrualManualEntryDetail createDetailEntry(ManualEntryImportDTO dto, Long entryId, int lineNo, CommonTaskInfo task) {
        FeeAccrualManualEntryDetail detail = new FeeAccrualManualEntryDetail();
        detail.setEntryId(entryId);
        detail.setLineNo(lineNo);
        detail.setOverseasSku(dto.getOverseasSku());
        detail.setItemCode(dto.getItem());
        detail.setModel(dto.getModel());
        detail.setFeeTypeLevel1(dto.getFeeTypeLevel1Code());
        detail.setFeeTypeLevel2(dto.getFeeTypeLevel2Code());
        detail.setFeeTypeLevel3(dto.getFeeTypeLevel3Code());
        detail.setQuantity(dto.getParsedQuantity());
        detail.setUnit(dto.getUnit());
        detail.setUnitPrice(dto.getParsedTotalAmount().divide(dto.getParsedQuantity(), 4, RoundingMode.HALF_UP));
        detail.setAmount(dto.getParsedTotalAmount());
        detail.setAttachmentFlag(0); // 暂无附件
        detail.setAccrualFlag(ManualEntryEnums.AccrualFlag.NO.getCode()); // 未计提
        detail.setRemark(dto.getRemark());
        detail.setCreatedBy(task.getCreatedBy());
        detail.setCreatedTime(new Date());
        detail.setUpdatedBy(task.getCreatedBy());
        detail.setUpdatedTime(new Date());

        return detail;
    }

    // 支持的日期格式
    private static final DateTimeFormatter[] DATE_FORMATTERS = {
            DateTimeFormatter.ofPattern("yyyy-MM-dd"),
            DateTimeFormatter.ofPattern("yyyy/MM/dd"),
            DateTimeFormatter.ofPattern("yyyy-M-d"),
            DateTimeFormatter.ofPattern("yyyy/M/d")
    };

    /**
     * 解析计费日期字符串
     *
     * @param dateStr 日期字符串
     * @return LocalDate对象
     */
    private LocalDate parseBillingDate(String dateStr) {
        if (dateStr == null || dateStr.trim().isEmpty()) {
            throw new IllegalArgumentException("日期字符串不能为空");
        }

        String trimmedDateStr = dateStr.trim();

        // 尝试使用不同的日期格式进行解析
        for (DateTimeFormatter formatter : DATE_FORMATTERS) {
            try {
                return LocalDate.parse(trimmedDateStr, formatter);
            } catch (DateTimeParseException e) {
                // 继续尝试下一个格式
            }
        }

        // 如果所有格式都无法解析，则抛出异常
        throw new IllegalArgumentException("无法解析日期字符串: " + trimmedDateStr + "，支持的格式: yyyy-MM-dd, yyyy/MM/dd");
    }

    /**
     * 保存操作日志
     */
    private void saveOperationLog(FeeAccrualManualEntry mainEntry, List<FeeAccrualManualEntryDetail> details) {
        try {
            // 封装导入日志（参照新建补录单的方式）
            ManualEntryImportCompareDTO afterCompareDTO = createImportCompareDTO(mainEntry, details);

            // 保存操作日志（使用带 HTML 渲染的方法，支持子表变更对比与表格展示）
            operationLogSaveService.saveOperationLogWithHtml(MANUAL_ENTRY_IMPORT.getCode(), mainEntry.getEntryId(),
                    "导入新增", null, afterCompareDTO);

            log.info("费用补录导入操作日志保存成功，补录单ID: {}, 补录单号: {}", mainEntry.getEntryId(), mainEntry.getEntryNo());
        } catch (Exception e) {
            log.error("费用补录导入操作日志保存失败，补录单ID: {}, 补录单号: {}", mainEntry.getEntryId(), mainEntry.getEntryNo(), e);
        }
    }

    /**
     * 创建导入对比DTO（参照新建补录单的日志封装方式）
     */
    private ManualEntryImportCompareDTO createImportCompareDTO(FeeAccrualManualEntry entry,
                                                               List<FeeAccrualManualEntryDetail> details) {
        ManualEntryImportCompareDTO compareDTO = new ManualEntryImportCompareDTO();
        BeanUtil.copyProperties(entry, compareDTO);

        // 填充转换后的字段
        fillImportCompareDTOFields(compareDTO, entry.getChannel(), entry.getWarehouseCode(), entry.getStoreCode(), entry);

        // 转换明细列表
        List<ManualEntryImportCompareDTO.ItemDTO> detailItemDTOList = new ArrayList<>();
        if (CollUtil.isNotEmpty(details)) {
            // 收集所有费用类型code
            List<String> bizTypeLevel = new ArrayList<>();
            bizTypeLevel.addAll(details.stream().map(FeeAccrualManualEntryDetail::getFeeTypeLevel1).filter(Objects::nonNull).toList());
            bizTypeLevel.addAll(details.stream().map(FeeAccrualManualEntryDetail::getFeeTypeLevel2).filter(Objects::nonNull).toList());
            bizTypeLevel.addAll(details.stream().map(FeeAccrualManualEntryDetail::getFeeTypeLevel3).filter(Objects::nonNull).toList());

            // 批量查询费用类型映射
            List<String> distinctBizTypes = bizTypeLevel.stream().distinct().filter(Objects::nonNull).toList();
            List<FeeAccrualFeeMappingCategory> categoryList = feeMappingCategoryAppService.getCategoryList(distinctBizTypes);

            Map<String, FeeAccrualFeeMappingCategory> categoryMap = categoryList.stream()
                    .collect(Collectors.toMap(FeeAccrualFeeMappingCategory::getCategoryCode, Function.identity(), (a, b) -> a));

            // 转换明细
            details.forEach(detail -> {
                ManualEntryImportCompareDTO.ItemDTO detailItemDTO = new ManualEntryImportCompareDTO.ItemDTO();
                BeanUtil.copyProperties(detail, detailItemDTO);

                // 费用类型code转实际文字
                detailItemDTO.setFeeTypeLevel1(categoryMap.get(detail.getFeeTypeLevel1()) == null
                        ? detail.getFeeTypeLevel1()
                        : categoryMap.get(detail.getFeeTypeLevel1()).getCategoryName());
                detailItemDTO.setFeeTypeLevel2(categoryMap.get(detail.getFeeTypeLevel2()) == null
                        ? detail.getFeeTypeLevel2()
                        : categoryMap.get(detail.getFeeTypeLevel2()).getCategoryName());
                detailItemDTO.setFeeTypeLevel3(categoryMap.get(detail.getFeeTypeLevel3()) == null
                        ? detail.getFeeTypeLevel3()
                        : categoryMap.get(detail.getFeeTypeLevel3()).getCategoryName());

                detailItemDTOList.add(detailItemDTO);
            });
        }
        compareDTO.setItems(detailItemDTOList);

        return compareDTO;
    }

    /**
     * 填充导入对比DTO的转换字段（通用逻辑）
     */
    private void fillImportCompareDTOFields(ManualEntryImportCompareDTO compareDTO, String channelCode,
                                            String warehouseCode, String storeCode, FeeAccrualManualEntry entry) {
        // 渠道前端code转实际文字
        BasePlatformChannel platformChannel = platformChannelService.getByChannelCode(channelCode);
        compareDTO.setChannel(platformChannel == null ? channelCode : platformChannel.getChannelName());

        // 仓库前端code转实际文字
        BaseWarehouse warehouse = baseWarehouseService.getByWarehouseCode(warehouseCode);
        compareDTO.setWarehouse(warehouse == null ? warehouseCode : warehouse.getWarehouseDesc());

        // 店铺前端code转实际文字
        BaseChannelShop shop = baseChannelShopService.getByStoreCode(storeCode);
        compareDTO.setShop(shop == null ? storeCode : shop.getShopName());

        compareDTO.setBillingDate(DateUtils.date2StrDate(entry.getBillingDate()));

        // 业务类型code转实际文字（从主表获取业务类型）
        List<String> bizTypeList = new ArrayList<>();
        if (StrUtil.isNotBlank(entry.getBizTypeLevel1())) {
            bizTypeList.add(entry.getBizTypeLevel1());
        }
        if (StrUtil.isNotBlank(entry.getBizTypeLevel2())) {
            bizTypeList.add(entry.getBizTypeLevel2());
        }
        if (StrUtil.isNotBlank(entry.getBizTypeLevel3())) {
            bizTypeList.add(entry.getBizTypeLevel3());
        }

        if (CollUtil.isNotEmpty(bizTypeList)) {
            List<FeeAccrualFeeMappingCategory> categoryList = feeMappingCategoryAppService.getCategoryList(bizTypeList);
            List<String> category = categoryList.stream().map(FeeAccrualFeeMappingCategory::getCategoryName).toList();
            compareDTO.setBizTypeList(String.join("/", category));
        }
    }

}