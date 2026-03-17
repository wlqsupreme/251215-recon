package org.bsq.tms.fee.integration.consumer.handler;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson.JSON;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.common.constants.TaskStatusEnum;
import org.bsq.tms.common.handler.ExcelHandler;
import org.bsq.tms.common.service.ICustomerCommonService;
import org.bsq.tms.common.task.entity.CommonTaskInfo;
import org.bsq.tms.common.task.vo.TaskResultVO;
import org.bsq.tms.fee.common.constants.task.FeeCommonTaskEnum;
import org.bsq.tms.fee.common.enums.YesNoEnum;
import org.bsq.tms.fee.modules.accrual.domain.dto.ManualEntryExportRequest;
import org.bsq.tms.fee.modules.accrual.domain.entity.FeeAccrualFeeMappingCategory;
import org.bsq.tms.fee.modules.accrual.domain.entity.FeeAccrualManualEntry;
import org.bsq.tms.fee.modules.accrual.domain.entity.FeeAccrualManualEntryDetail;
import org.bsq.tms.fee.modules.accrual.domain.vo.ManualEntryExportVO;
import org.bsq.tms.fee.modules.accrual.mapper.FeeAccrualManualEntryMapper;
import org.bsq.tms.fee.modules.accrual.service.FeeAccrualManualEntryDetailService;
import org.bsq.tms.fee.modules.accrual.service.FeeAccrualManualEntryService;
import org.bsq.tms.fee.modules.accrual.service.IFeeAccrualFeeMappingCategoryService;
import org.bsq.tms.fee.modules.accrual.service.ManualEntryImportDataService;
import org.jeecg.common.util.SpringContextUtils;
import org.springframework.stereotype.Component;

import java.io.File;
import java.text.SimpleDateFormat;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 费用补录导出处理器（单sheet导出）
 * 
 * @author tms
 * @since 2025-11-19
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class FeeManualEntryExportHandler implements ICustomerCommonService {

    private static final int MAX_EXPORT_ROWS = 1_000_000;
    private static final int BATCH_SIZE = 500;
    private static final DateTimeFormatter FILE_TS_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final FeeAccrualManualEntryMapper manualEntryMapper;
    private final FeeAccrualManualEntryService manualEntryService;
    private final FeeAccrualManualEntryDetailService manualEntryDetailService;
    private final IFeeAccrualFeeMappingCategoryService categoryService;
    private final ManualEntryImportDataService dataService;
    private final ExcelHandler excelHandler;

    @Override
    public TaskResultVO invoke(CommonTaskInfo task) {
        TaskResultVO.TaskResultVOBuilder builder = TaskResultVO.builder();
        try {
            log.info("【费用补录】导出任务开始，taskId={}", task.getId());
            ManualEntryExportRequest request = JSON.parseObject(task.getParamJson(), ManualEntryExportRequest.class);
            if (request == null) {
                request = new ManualEntryExportRequest();
            }
            
            List<Long> entryIds = resolveEntryIds(request);
            if (CollUtil.isEmpty(entryIds)) {
                log.info("【费用补录】导出任务无匹配数据，taskId={}", task.getId());
                return builder.taskStatusEnum(TaskStatusEnum.COMPLETED)
                        .reason("无符合条件的数据")
                        .build();
            }
            
            long detailCount = manualEntryDetailService.lambdaQuery()
                    .in(FeeAccrualManualEntryDetail::getEntryId, entryIds)
                    .count();
            if (detailCount > MAX_EXPORT_ROWS) {
                log.warn("【费用补录】导出数据量过大，taskId={}, rows={}", task.getId(), detailCount);
                return builder.taskStatusEnum(TaskStatusEnum.FAILED)
                        .reason("数据量超过导出上限，请缩小筛选范围")
                        .build();
            }

            // 预加载费用分类映射
            Map<String, String> categoryCodeToNameMap = loadCategoryMapping();
            
            // 预加载其他映射数据
            Map<String, String> countryMapping = dataService.getCountryMapping();
            Map<String, String> warehouseMapping = dataService.getWarehouseMapping();
            Map<String, String> channelMapping = dataService.getChannelMapping();
            Map<String, String> shopMapping = dataService.getShopMapping();

            // 反转映射，code -> name
            Map<String, String> reversedCountryMapping = reverseMapping(countryMapping);
            Map<String, String> reversedWarehouseMapping = reverseMapping(warehouseMapping);
            Map<String, String> reversedChannelMapping = reverseMapping(channelMapping);
            Map<String, String> reversedShopMapping = reverseMapping(shopMapping);
            
            List<ManualEntryExportVO> exportList = new ArrayList<>();

            for (List<Long> batch : CollUtil.split(entryIds, BATCH_SIZE)) {
                // 查询主表数据
                List<FeeAccrualManualEntry> entries = manualEntryService.lambdaQuery()
                        .in(FeeAccrualManualEntry::getEntryId, batch)
                        .orderByDesc(FeeAccrualManualEntry::getCreatedTime)
                        .list();
                if (CollUtil.isEmpty(entries)) {
                    continue;
                }
                
                Map<Long, FeeAccrualManualEntry> entryMap = entries.stream()
                        .collect(Collectors.toMap(FeeAccrualManualEntry::getEntryId, e -> e));

                // 查询明细数据
                List<FeeAccrualManualEntryDetail> details = manualEntryDetailService.lambdaQuery()
                        .in(FeeAccrualManualEntryDetail::getEntryId, batch)
                        .orderByAsc(FeeAccrualManualEntryDetail::getEntryId)
                        .orderByAsc(FeeAccrualManualEntryDetail::getLineNo)
                        .list();
                
                if (CollUtil.isEmpty(details)) {
                    continue;
                }

                // 转换为导出VO
                for (FeeAccrualManualEntryDetail detail : details) {
                    FeeAccrualManualEntry entry = entryMap.get(detail.getEntryId());
                    if (entry == null) {
                        continue;
                    }
                    
                    ManualEntryExportVO exportVO = convertToExportVO(entry, detail, categoryCodeToNameMap, 
                            reversedCountryMapping, reversedWarehouseMapping, reversedChannelMapping, 
                            reversedShopMapping);
                    exportList.add(exportVO);
                }
            }

            if (exportList.isEmpty()) {
                log.info("【费用补录】导出任务无数据，taskId={}", task.getId());
                return builder.taskStatusEnum(TaskStatusEnum.COMPLETED)
                        .reason("无符合条件的数据")
                        .build();
            }
            // 生成Excel文件
            String ossUrl = excelHandler.generateAndUploadFile(exportList, ManualEntryExportVO.class, "费用补录导出", FeeCommonTaskEnum.FEE_MANUAL_ENTRY_EXPORT.getOssModule());
            builder.taskStatusEnum(TaskStatusEnum.COMPLETED)
                    .targetPath(ossUrl)
                    .targetFileName(ossUrl.substring(ossUrl.lastIndexOf(File.separator) + 1));
        } catch (Exception ex) {
            log.error("【费用补录】导出任务异常，taskId=" + task.getId(), ex);
            String reason = ex.getMessage();
            if (reason != null && reason.length() > 200) {
                reason = reason.substring(0, 200);
            }
            builder.taskStatusEnum(TaskStatusEnum.FAILED)
                    .reason(reason == null ? "导出失败" : reason);
        }
        return builder.build();
    }

    private List<Long> resolveEntryIds(ManualEntryExportRequest request) {
        if (request.getSelectedEntryIds() != null && !request.getSelectedEntryIds().isEmpty()) {
            return request.getSelectedEntryIds();
        }
        return manualEntryMapper.selectManualEntryIds(request.getQueryCondition());
    }

    /**
     * 预加载费用分类映射（code -> name）
     */
    private Map<String, String> loadCategoryMapping() {
        Map<String, String> mapping = new HashMap<>();
        
        try {
            // 查询所有启用的费用分类
            LambdaQueryWrapper<FeeAccrualFeeMappingCategory> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(FeeAccrualFeeMappingCategory::getStatus, 1)
                    .eq(FeeAccrualFeeMappingCategory::getIsDeleted, YesNoEnum.NO.getCode())
                    .select(FeeAccrualFeeMappingCategory::getCategoryCode, FeeAccrualFeeMappingCategory::getCategoryName);
            
            List<FeeAccrualFeeMappingCategory> categories = categoryService.list(queryWrapper);
            
            for (FeeAccrualFeeMappingCategory category : categories) {
                if (StrUtil.isNotBlank(category.getCategoryCode()) && StrUtil.isNotBlank(category.getCategoryName())) {
                    mapping.put(category.getCategoryCode(), category.getCategoryName());
                }
            }
            
            log.info("加载费用分类映射完成，共 {} 个", mapping.size());
        } catch (Exception e) {
            log.error("加载费用分类映射失败", e);
        }
        
        return mapping;
    }

    /**
     * 反转映射关系，将 value->key 转为 key->value
     */
    private Map<String, String> reverseMapping(Map<String, String> mapping) {
        if (mapping == null || mapping.isEmpty()) {
            return Collections.emptyMap();
        }
        
        Map<String, String> reversed = new HashMap<>();
        for (Map.Entry<String, String> entry : mapping.entrySet()) {
            // 避免覆盖已存在的key，优先保留中文名
            if (!reversed.containsKey(entry.getValue())) {
                reversed.put(entry.getValue(), entry.getKey());
            } else {
                // 如果value是中文形式（包含中文字符），则优先使用
                String existingKey = reversed.get(entry.getValue());
                if (!containsChinese(existingKey) && containsChinese(entry.getKey())) {
                    reversed.put(entry.getValue(), entry.getKey());
                }
            }
        }
        return reversed;
    }
    
    /**
     * 判断字符串是否包含中文字符
     */
    private boolean containsChinese(String str) {
        if (StrUtil.isBlank(str)) {
            return false;
        }
        return str.chars().anyMatch(c -> c >= 0x4E00 && c <= 0x9FFF);
    }
    
    /**
     * 从Set中获取映射值
     */
    private String getMappedValue(String code, Set<String> validSet) {
        if (StrUtil.isBlank(code) || validSet == null || validSet.isEmpty()) {
            return "";
        }
        
        return validSet.contains(code) ? code : "";
    }
    
    /**
     * 获取映射值
     */
    private String getMappedValue(String code, Map<String, String> mapping) {
        if (StrUtil.isBlank(code) || mapping == null || mapping.isEmpty()) {
            return code;
        }
        
        return mapping.getOrDefault(code, code);
    }
    
    /**
     * 转换为导出VO
     */
    private ManualEntryExportVO convertToExportVO(FeeAccrualManualEntry entry, 
                                                  FeeAccrualManualEntryDetail detail,
                                                  Map<String, String> categoryCodeToNameMap,
                                                  Map<String, String> reversedCountryMapping,
                                                  Map<String, String> reversedWarehouseMapping,
                                                  Map<String, String> reversedChannelMapping,
                                                  Map<String, String> reversedShopMapping) {
        ManualEntryExportVO exportVO = new ManualEntryExportVO();
        
        // 主表字段（计费时间到海外仓SKU）
        if (entry.getBillingDate() != null) {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");
            exportVO.setBillingDate(sdf.format(entry.getBillingDate()));
        }
        exportVO.setCountry(getMappedValue(entry.getCountry(), reversedCountryMapping));
        exportVO.setWarehouse(getMappedValue(entry.getWarehouseCode(), reversedWarehouseMapping));
        exportVO.setChannel(getMappedValue(entry.getChannel(), reversedChannelMapping));
        exportVO.setShop(getMappedValue(entry.getStoreCode(), reversedShopMapping));
        exportVO.setCurrency(entry.getCurrency());
        exportVO.setSystemOutboundNo(entry.getSystemOutboundNo());
        exportVO.setPlatformOrderNo(entry.getPlatformOrderNo());
        exportVO.setOverseasOrderNo(entry.getOverseasOrderNo());
        exportVO.setIsa(entry.getIsa());

        // 费用分类转换（code -> name）
        exportVO.setBizTypeLevel1(getCategoryName(entry.getBizTypeLevel1(), categoryCodeToNameMap));
        exportVO.setBizTypeLevel2(getCategoryName(entry.getBizTypeLevel2(), categoryCodeToNameMap));
        exportVO.setBizTypeLevel3(getCategoryName(entry.getBizTypeLevel3(), categoryCodeToNameMap));
        
        // 明细表字段
        exportVO.setOverseasSku(detail.getOverseasSku());
        exportVO.setItem(detail.getItemCode());
        exportVO.setModel(detail.getModel());
        
        // 费用分类转换（code -> name）
        exportVO.setFeeTypeLevel1(getCategoryName(detail.getFeeTypeLevel1(), categoryCodeToNameMap));
        exportVO.setFeeTypeLevel2(getCategoryName(detail.getFeeTypeLevel2(), categoryCodeToNameMap));
        exportVO.setFeeTypeLevel3(getCategoryName(detail.getFeeTypeLevel3(), categoryCodeToNameMap));
        
        // 数值字段
        exportVO.setQuantity(detail.getQuantity() != null ? detail.getQuantity().toString() : "");
        exportVO.setUnit(detail.getUnit());
        exportVO.setUnitPrice(detail.getUnitPrice() != null ? detail.getUnitPrice().toString() : "");
        exportVO.setTotalAmount(detail.getAmount() != null ? detail.getAmount().toString() : "");
        
        exportVO.setRemark(detail.getRemark());
        
        return exportVO;
    }

    /**
     * 获取分类名称
     */
    private String getCategoryName(String categoryCode, Map<String, String> categoryCodeToNameMap) {
        if (StrUtil.isBlank(categoryCode)) {
            return "";
        }
        return categoryCodeToNameMap.getOrDefault(categoryCode, categoryCode);
    }

}
