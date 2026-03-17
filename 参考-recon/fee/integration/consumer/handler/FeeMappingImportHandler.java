package org.bsq.tms.fee.integration.consumer.handler;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson.JSON;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.base.feign.supplier.api.dto.BaseSupplierApiDTO;
import org.bsq.tms.common.constants.TaskStatusEnum;
import org.bsq.tms.common.handler.ExcelHandler;
import org.bsq.tms.common.service.ICustomerCommonService;
import org.bsq.tms.common.task.entity.CommonTaskInfo;
import org.bsq.tms.common.task.vo.TaskResultVO;
import org.bsq.tms.fee.common.constants.FeeMappingConstants;
import org.bsq.tms.fee.common.constants.task.FeeCommonTaskEnum;
import org.bsq.tms.fee.common.enums.FeeMappingEnums;
import org.bsq.tms.fee.common.enums.OperateTypeEnum;
import org.bsq.tms.fee.common.enums.StatusEnum;
import org.bsq.tms.fee.common.enums.YesNoEnum;
import org.bsq.tms.fee.common.feign.BaseSupplierFeignService;
import org.bsq.tms.fee.common.util.ExcelUtils;
import org.bsq.tms.fee.modules.accrual.domain.dto.FeeMappingExcelDTO;
import org.bsq.tms.fee.modules.accrual.domain.dto.FeeMappingImportDTO;
import org.bsq.tms.fee.modules.accrual.domain.dto.FeeMappingImportParam;
import org.bsq.tms.fee.modules.accrual.domain.entity.FeeAccrualFeeMapping;
import org.bsq.tms.fee.modules.accrual.domain.entity.FeeAccrualFeeMappingCategory;
import org.bsq.tms.fee.modules.accrual.service.IFeeAccrualFeeMappingCategoryService;
import org.bsq.tms.fee.modules.accrual.service.IFeeMappingService;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 费用映射导入处理器
 *
 * @author tms
 * @since 2025-11-18
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class FeeMappingImportHandler implements ICustomerCommonService {

    private final IFeeMappingService feeMappingService;
    private final IFeeAccrualFeeMappingCategoryService categoryService;
    private final BaseSupplierFeignService supplierFeignService;
    private final ExcelHandler excelHandler;

    private static final int BATCH_SIZE = 200;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public TaskResultVO invoke(CommonTaskInfo task) {
        TaskResultVO.TaskResultVOBuilder builder = TaskResultVO.builder();

        try {
            log.info("开始处理费用映射导入任务, taskId: {}", task.getId());

            // 1. 解析参数
            JSON.parseObject(task.getParamJson(), FeeMappingImportParam.class);

            // 2. 解析Excel
            List<FeeMappingImportDTO> dataList = ExcelUtils.parseFeeMappingExcel(task);
            int originalSize = dataList.size();
            dataList = deduplicateImportData(dataList);
            log.info("Excel解析完成，共 {} 行数据，去重后 {} 行", originalSize, dataList.size());

            // 特殊处理：空数据导入
            if (CollUtil.isEmpty(dataList)) {
                log.warn("Excel文件中没有有效数据，生成错误文件");
                
                // 创建一个空数据错误记录
                FeeMappingImportDTO emptyError = new FeeMappingImportDTO();
                emptyError.setRowIndex(1);
                emptyError.addError("Excel文件中没有有效数据，请检查文件内容");
                
                List<FeeMappingExcelDTO> errorExcelList = convertToExcelDTO(Collections.singletonList(emptyError));
                String errorFilePath = excelHandler.generateAndUploadFile(
                        errorExcelList,
                        FeeMappingExcelDTO.class,
                        task.getOriginName(),
                        FeeCommonTaskEnum.FEE_MAPPING_IMPORT.getOssModule()
                );
                
                builder.taskStatusEnum(TaskStatusEnum.FAILED);
                builder.reason("导入失败：Excel文件中没有有效数据");
                builder.targetPath(errorFilePath);
                builder.targetFileName(task.getOriginName());
                
                return builder.build();
            }

            int totalCount = dataList.size();
            int successCount = 0;
            int failureCount = 0;

            // 3. 校验数据
            validateAllData(dataList);

            // 4. 统计校验结果
            List<FeeMappingImportDTO> errorDataList = dataList.stream()
                    .filter(FeeMappingImportDTO::hasErrors)
                    .collect(Collectors.toList());
            List<FeeMappingImportDTO> validDataList = dataList.stream()
                    .filter(dto -> !dto.hasErrors())
                    .collect(Collectors.toList());

            successCount = validDataList.size();
            failureCount = errorDataList.size();

            log.info("数据校验完成，成功: {} 行，失败: {} 行", successCount, failureCount);

            // 5. 保存有效数据并记录日志
            if (successCount > 0) {
                saveValidData(validDataList, task);
                log.info("有效数据保存完成，共 {} 条", successCount);
            }

            String errorFilePath = null;
            if (failureCount > 0) {
                List<FeeMappingExcelDTO> errorExcelList = convertToExcelDTO(errorDataList);
                errorFilePath = excelHandler.generateAndUploadFile(
                        errorExcelList,
                        FeeMappingExcelDTO.class,
                        task.getOriginName(),
                        FeeCommonTaskEnum.FEE_MAPPING_IMPORT.getOssModule()
                );
                builder.targetPath(errorFilePath);
                builder.targetFileName(task.getOriginName());
                log.info("错误文件生成并上传完成，OSS路径: {}", errorFilePath);
            }

            // 6. 设置最终状态
            if (failureCount == 0) {
                builder.taskStatusEnum(TaskStatusEnum.COMPLETED);
                builder.reason(String.format("导入成功，共%d条", successCount));
            } else if (successCount == 0) {
                builder.taskStatusEnum(TaskStatusEnum.FAILED);
                builder.reason(String.format("导入失败：全部%d条数据校验失败", totalCount));
            } else {
                builder.taskStatusEnum(TaskStatusEnum.PARTIAL_SUCCESS);
                builder.reason(String.format("导入完成，成功%d条，失败%d条", successCount, failureCount));
            }

        } catch (Exception e) {
            log.error("费用映射导入任务处理失败, taskId: {}", task.getId(), e);
            String message = e.getMessage() != null ? e.getMessage() : "导入失败";
            message = message.length() > 500 ? message.substring(0, 500) : message;
            builder.taskStatusEnum(TaskStatusEnum.FAILED);
            builder.reason(message);
        }

        TaskResultVO result = builder.build();
        log.info("返回任务结果 - taskId: {}, status: {}", task.getId(), result.getTaskStatusEnum());
        return result;
    }

    /**
     * 校验所有数据
     */
    private void validateAllData(List<FeeMappingImportDTO> dataList) {
        log.info("开始校验数据，共 {} 行", dataList.size());

        // 1. 必填字段校验
        for (FeeMappingImportDTO dto : dataList) {
            validateRequiredFields(dto);
        }

        // 2. 字段长度校验
        for (FeeMappingImportDTO dto : dataList) {
            if (!dto.hasErrors()) {
                validateFieldLength(dto);
            }
        }

        // 3. 分批校验服务商（200个一批）
        Map<String, BaseSupplierApiDTO> supplierNameToInfoMap = batchValidateSuppliers(dataList);

        // 4. 填充服务商ID和spCode
        for (FeeMappingImportDTO dto : dataList) {
            if (!dto.hasErrors() && StrUtil.isNotBlank(dto.getSpName())) {
                BaseSupplierApiDTO supplierInfo = supplierNameToInfoMap.get(dto.getSpName());
                if (supplierInfo != null) {
                    dto.setServiceId(supplierInfo.getId());
                    dto.setSpCode(supplierInfo.getSpCode());
                } else {
                    dto.addError(String.format("第%d行：服务商【%s】不存在", dto.getRowIndex(), dto.getSpName()));
                }
            }
        }

        // 5. 校验分类级联关系
        for (FeeMappingImportDTO dto : dataList) {
            if (!dto.hasErrors()) {
                validateCategoryHierarchy(dto);
            }
        }

        // 6. 校验数据库唯一性（Excel内重复已在 deduplicateImportData 中处理，无需提示）
        for (FeeMappingImportDTO dto : dataList) {
            if (!dto.hasErrors()) {
                validateDatabaseUniqueness(dto);
            }
        }

        log.info("数据校验完成");
    }

    /**
     * Excel数据去重（基于去空格后的关键字段，后出现的数据覆盖先出现的数据）
     */
    private List<FeeMappingImportDTO> deduplicateImportData(List<FeeMappingImportDTO> dataList) {
        Map<String, FeeMappingImportDTO> deduplicateMap = new LinkedHashMap<>();
        for (FeeMappingImportDTO dto : dataList) {
            String key = buildDeduplicateKey(dto);
            deduplicateMap.put(key, dto);
        }
        return new ArrayList<>(deduplicateMap.values());
    }

    private String buildDeduplicateKey(FeeMappingImportDTO dto) {
        return String.join("||",
                defaultString(dto.getSpName()),
                defaultString(dto.getChargeItem()),
                defaultString(dto.getFeeType()),
                defaultString(dto.getFeeName()),
                defaultString(dto.getUnit()),
                defaultString(dto.getBsqFeeLevel1Name()),
                defaultString(dto.getBsqFeeLevel2Name()),
                defaultString(dto.getBsqFeeMinDimensionName()),
                defaultString(dto.getFinanceCategoryName())
        );
    }

    private String defaultString(String value) {
        return value == null ? "" : value;
    }

    /**
     * 校验必填字段
     */
    private void validateRequiredFields(FeeMappingImportDTO dto) {
        if (StrUtil.isBlank(dto.getSpName())) {
            dto.addError(String.format("第%d行：易仓服务商不能为空", dto.getRowIndex()));
        }
        if (StrUtil.isBlank(dto.getChargeItem())) {
            dto.addError(String.format("第%d行：收费项目不能为空", dto.getRowIndex()));
        }
        if (StrUtil.isBlank(dto.getFeeType())) {
            dto.addError(String.format("第%d行：费用类型不能为空", dto.getRowIndex()));
        }
        if (StrUtil.isBlank(dto.getFeeName())) {
            dto.addError(String.format("第%d行：费用名称不能为空", dto.getRowIndex()));
        }
        if (StrUtil.isBlank(dto.getUnit())) {
            dto.addError(String.format("第%d行：单位不能为空", dto.getRowIndex()));
        }
        if (StrUtil.isBlank(dto.getBsqFeeLevel1Name())) {
            dto.addError(String.format("第%d行：BSQ一级费用不能为空", dto.getRowIndex()));
        }
        if (StrUtil.isBlank(dto.getBsqFeeLevel2Name())) {
            dto.addError(String.format("第%d行：BSQ二级费用不能为空", dto.getRowIndex()));
        }
        if (StrUtil.isBlank(dto.getBsqFeeMinDimensionName())) {
            dto.addError(String.format("第%d行：BSQ费用计提最小维度不能为空", dto.getRowIndex()));
        }
        if (StrUtil.isBlank(dto.getFinanceCategoryName())) {
            dto.addError(String.format("第%d行：BSQ财务分类最小维度不能为空", dto.getRowIndex()));
        }
    }

    /**
     * 校验费用单位长度（20字符以内）
     */
    /**
     * 校验字段长度
     */
    private void validateFieldLength(FeeMappingImportDTO dto) {
        // 收费项目长度校验
        if (StrUtil.isNotBlank(dto.getChargeItem()) && dto.getChargeItem().length() > FeeMappingConstants.FIELD_MAX_LENGTH) {
            dto.addError(String.format("第%d行：收费项目长度不能超过%d个字符", dto.getRowIndex(), FeeMappingConstants.FIELD_MAX_LENGTH));
        }
        
        // 费用类型长度校验
        if (StrUtil.isNotBlank(dto.getFeeType()) && dto.getFeeType().length() > FeeMappingConstants.FIELD_MAX_LENGTH) {
            dto.addError(String.format("第%d行：费用类型长度不能超过%d个字符", dto.getRowIndex(), FeeMappingConstants.FIELD_MAX_LENGTH));
        }
        
        // 费用名称长度校验
        if (StrUtil.isNotBlank(dto.getFeeName()) && dto.getFeeName().length() > FeeMappingConstants.FIELD_MAX_LENGTH) {
            dto.addError(String.format("第%d行：费用名称长度不能超过%d个字符", dto.getRowIndex(), FeeMappingConstants.FIELD_MAX_LENGTH));
        }
        
        // 单位长度校验
        if (StrUtil.isNotBlank(dto.getUnit()) && dto.getUnit().length() > FeeMappingConstants.FIELD_MAX_LENGTH) {
            dto.addError(String.format("第%d行：单位长度不能超过%d个字符", dto.getRowIndex(), FeeMappingConstants.FIELD_MAX_LENGTH));
        }
    }

    /**
     * 分批校验服务商（200个一批调用tms-base接口）
     */
    private Map<String, BaseSupplierApiDTO> batchValidateSuppliers(List<FeeMappingImportDTO> dataList) {
        // 收集所有不为空的服务商名称（去重）
        Set<String> allSupplierNames = dataList.stream()
                .filter(dto -> StrUtil.isNotBlank(dto.getSpName()))
                .map(FeeMappingImportDTO::getSpName)
                .collect(Collectors.toSet());

        if (allSupplierNames.isEmpty()) {
            return Collections.emptyMap();
        }

        log.info("开始分批校验服务商，共 {} 个", allSupplierNames.size());

        Map<String, BaseSupplierApiDTO> supplierNameToIdMap = new HashMap<>();
        List<String> supplierNameList = new ArrayList<>(allSupplierNames);

        // 分批处理
        for (int i = 0; i < supplierNameList.size(); i += BATCH_SIZE) {
            int endIndex = Math.min(i + BATCH_SIZE, supplierNameList.size());
            List<String> batchNames = supplierNameList.subList(i, endIndex);

            log.info("校验服务商批次 [{}/{}]，本批次 {} 个", (i / BATCH_SIZE) + 1,
                    (supplierNameList.size() + BATCH_SIZE - 1) / BATCH_SIZE, batchNames.size());

            try {
                // 调用 tms-base 服务商接口
                List<BaseSupplierApiDTO> result = supplierFeignService.listByNames(batchNames);

                if (CollUtil.isNotEmpty(result)) {
                    // 使用 Java 8 流式处理，直接将 BaseSupplierApiDTO 作为 value
                    Map<String, BaseSupplierApiDTO> batchMap = result.stream()
                            .filter(supplier -> StrUtil.isNotBlank(supplier.getSpName()) 
                                    && StrUtil.isNotBlank(supplier.getSpCode()))
                            .collect(Collectors.toMap(
                                    BaseSupplierApiDTO::getSpName,  // key: spName
                                    supplier -> supplier,            // value: 完整的DTO对象
                                    (v1, v2) -> v2                  // 重复时保留后者
                            ));
                    
                    supplierNameToIdMap.putAll(batchMap);
                    
                    log.debug("批次 {} 调用成功，返回 {} 个服务商", 
                            (i / BATCH_SIZE) + 1, result.size());
                } else {
                    log.warn("批次 {} 调用返回结果为空", (i / BATCH_SIZE) + 1);
                }

            } catch (Exception e) {
                log.error("调用tms-base服务商接口失败，批次: {}", (i / BATCH_SIZE) + 1, e);
                // 调用失败不影响整体流程，继续处理
            }
        }

        log.info("服务商校验完成，找到 {} 个有效服务商", supplierNameToIdMap.size());
        return supplierNameToIdMap;
    }

    /**
     * 校验分类级联关系
     */
    private void validateCategoryHierarchy(FeeMappingImportDTO dto) {
        // 校验BSQ费用分类级联关系
        validateBsqFeeCategoryHierarchy(dto);

        // 校验财务分类是否存在
        validateFinanceCategoryExists(dto);
    }

    /**
     * 校验BSQ费用分类级联关系（加强父子关系校验）
     * 1. 校验 BSQ费用计提最小维度（level 3）与 BSQ二级费用（level 2）的父子关系
     * 2. 校验 BSQ二级费用（level 2）与 BSQ一级费用（level 1）的父子关系
     */
    private void validateBsqFeeCategoryHierarchy(FeeMappingImportDTO dto) {
        // 1. 查询BSQ一级费用（level 1）
        FeeAccrualFeeMappingCategory level1Category = queryFeeCategoryByName(dto.getBsqFeeLevel1Name(), FeeMappingEnums.CategoryLevel.LEVEL_1.getLevel(), null);
        if (level1Category == null) {
            dto.addError(String.format("第%d行：BSQ一级费用【%s】不存在或已禁用",
                    dto.getRowIndex(), dto.getBsqFeeLevel1Name()));
            return;
        }
        dto.setBsqFeeLevel1Code(level1Category.getCategoryCode());

        // 2. 查询BSQ二级费用（level 2），限定父级为一级分类，避免同名误匹配
        FeeAccrualFeeMappingCategory level2Category = queryFeeCategoryByName(dto.getBsqFeeLevel2Name(), FeeMappingEnums.CategoryLevel.LEVEL_2.getLevel(), level1Category.getId());
        if (level2Category == null) {
            dto.addError(String.format("第%d行：BSQ二级费用【%s】不存在、已禁用或不属于BSQ一级费用【%s】",
                    dto.getRowIndex(), dto.getBsqFeeLevel2Name(), dto.getBsqFeeLevel1Name()));
            return;
        }
        dto.setBsqFeeLevel2Code(level2Category.getCategoryCode());

        // 3. 查询BSQ费用计提最小维度（level 3），限定父级为二级分类
        FeeAccrualFeeMappingCategory level3Category = queryFeeCategoryByName(dto.getBsqFeeMinDimensionName(), FeeMappingEnums.CategoryLevel.LEVEL_3.getLevel(), level2Category.getId());
        if (level3Category == null) {
            dto.addError(String.format("第%d行：BSQ费用计提最小维度【%s】不存在、已禁用或不属于BSQ二级费用【%s】",
                    dto.getRowIndex(), dto.getBsqFeeMinDimensionName(), dto.getBsqFeeLevel2Name()));
            return;
        }
        dto.setBsqFeeMinDimensionCode(level3Category.getCategoryCode());
        
        log.debug("第{}行：费用分类校验通过 - BSQ一级费用[{}] -> BSQ二级费用[{}] -> 最小维度[{}]",
                dto.getRowIndex(), dto.getBsqFeeLevel1Name(), dto.getBsqFeeLevel2Name(), dto.getBsqFeeMinDimensionName());
    }

    /**
     * 按名称 + 层级（可选父级）查询BSQ费用分类，统一封装以减少冗余
     */
    private FeeAccrualFeeMappingCategory queryFeeCategoryByName(String categoryName, int level, Long parentId) {
        if (StrUtil.isBlank(categoryName)) {
            return null;
        }
        LambdaQueryWrapper<FeeAccrualFeeMappingCategory> query = new LambdaQueryWrapper<>();
        query.eq(FeeAccrualFeeMappingCategory::getCategoryName, categoryName)
                .eq(FeeAccrualFeeMappingCategory::getCategoryLevel, level)
                .eq(FeeAccrualFeeMappingCategory::getCategoryType, FeeMappingEnums.CategoryType.FEE.getCode())
                .eq(FeeAccrualFeeMappingCategory::getStatus, StatusEnum.ENABLED.getCode())
                .eq(FeeAccrualFeeMappingCategory::getIsDeleted, YesNoEnum.NO.getCode());
        if (parentId != null) {
            query.eq(FeeAccrualFeeMappingCategory::getParentId, parentId);
        }
        query.last("LIMIT 1");
        return categoryService.getOne(query);
    }

    /**
     * 校验财务分类是否存在且为叶子节点（最下面一级，没有子分类）
     */
    private void validateFinanceCategoryExists(FeeMappingImportDTO dto) {
        LambdaQueryWrapper<FeeAccrualFeeMappingCategory> query = new LambdaQueryWrapper<>();
        query.eq(FeeAccrualFeeMappingCategory::getCategoryName, dto.getFinanceCategoryName())
                .eq(FeeAccrualFeeMappingCategory::getCategoryType, FeeMappingEnums.CategoryType.FINANCE.getCode())
                .eq(FeeAccrualFeeMappingCategory::getStatus, StatusEnum.ENABLED.getCode())
                .eq(FeeAccrualFeeMappingCategory::getIsDeleted, YesNoEnum.NO.getCode())
                .last("LIMIT 1");  // 防止返回多条记录，取第一条

        FeeAccrualFeeMappingCategory category = categoryService.getOne(query);

        if (category == null) {
            dto.addError(String.format("第%d行：BSQ财务分类【%s】不存在或已禁用",
                    dto.getRowIndex(), dto.getFinanceCategoryName()));
            return;
        }

        // 校验是否为叶子节点（最下面一级，没有子分类）
        LambdaQueryWrapper<FeeAccrualFeeMappingCategory> childQuery = new LambdaQueryWrapper<>();
        childQuery.eq(FeeAccrualFeeMappingCategory::getParentId, category.getId())
                .eq(FeeAccrualFeeMappingCategory::getCategoryType, FeeMappingEnums.CategoryType.FINANCE.getCode())
                .eq(FeeAccrualFeeMappingCategory::getStatus, StatusEnum.ENABLED.getCode())
                .eq(FeeAccrualFeeMappingCategory::getIsDeleted, YesNoEnum.NO.getCode())
                .last("LIMIT 1");  // 只需要判断是否存在子分类，不需要查询所有

        long childCount = categoryService.count(childQuery);
        if (childCount > 0) {
            dto.addError(String.format("第%d行：BSQ财务分类【%s】只能是最小维度的分类，请不要选择中间层级（该分类下还有子分类）",
                    dto.getRowIndex(), dto.getFinanceCategoryName()));
            return;
        }

        // 所有校验通过，填充编码
        dto.setFinanceCategoryCode(category.getCategoryCode());
        log.debug("第{}行：财务分类校验通过 - {}（叶子节点）", dto.getRowIndex(), dto.getFinanceCategoryName());
    }

    /**
     * 校验数据库唯一性
     * 业务唯一键：服务商 + 收费项目 + 费用类型 + 费用名称 + 单位 + BSQ费用计提最小维度 + BSQ财务分类
     */
    private void validateDatabaseUniqueness(FeeMappingImportDTO dto) {
        // 根据唯一键查询数据库（包含 fee_type）
        FeeAccrualFeeMapping existingEntity = feeMappingService.getByUniqueKey(
                dto.getSpCode(),
                dto.getChargeItem(),
                dto.getFeeType(),
                dto.getFeeName(),
                dto.getUnit(),
                dto.getBsqFeeMinDimensionCode(),
                dto.getFinanceCategoryCode()
        );

        if (existingEntity != null) {
            // 构建详细的错误提示（包含所有关键字段，便于用户识别）
            String errorMsg = String.format(
                    "费用映射已存在，请重新检查导入。业务唯一键：服务商【%s】+ 收费项目【%s】+ 费用类型【%s】+ 费用名称【%s】+ 单位【%s】+ BSQ一级费用【%s】+ BSQ二级费用【%s】+ BSQ费用计提最小维度【%s】+ BSQ财务分类【%s】",
                    dto.getSpName(),
                    dto.getChargeItem(),
                    dto.getFeeType(),
                    dto.getFeeName(),
                    dto.getUnit(),
                    dto.getBsqFeeLevel1Name(),
                    dto.getBsqFeeLevel2Name(),
                    dto.getBsqFeeMinDimensionName(),
                    dto.getFinanceCategoryName()
            );
            dto.addError(errorMsg);
        }
    }

    /**
     * 保存有效数据并记录日志
     * 导入逻辑：直接新增（已通过唯一性校验，不存在重复数据）
     */
    private void saveValidData(List<FeeMappingImportDTO> validDataList, CommonTaskInfo task) {
        for (FeeMappingImportDTO dto : validDataList) {
            try {
                // 直接新增（已通过唯一性校验）
                FeeAccrualFeeMapping entity = new FeeAccrualFeeMapping();
                entity.setSpCode(dto.getSpCode());
                entity.setChargeItem(dto.getChargeItem());
                entity.setFeeType(dto.getFeeType());
                entity.setFeeName(dto.getFeeName());
                entity.setUnit(dto.getUnit());
                entity.setBsqFeeCode(dto.getBsqFeeMinDimensionCode());
                entity.setFinanceCategoryCode(dto.getFinanceCategoryCode());
                entity.setStatus(StatusEnum.ENABLED.getCode());
                entity.setLastUpdatedFrom(FeeMappingEnums.Source.IMPORT.getCode());
                entity.setIsDeleted(YesNoEnum.NO.getCode());
                
                feeMappingService.save(entity);
                
                // 记录操作日志（会自动将spCode转换为spName）
                feeMappingService.saveOperateLog(
                        entity.getId(),
                        OperateTypeEnum.IMPORT.getOperateType(),
                        null,
                        entity
                );
                
                log.debug("保存成功 - 行号: {}, 服务商: {}, 收费项目: {}", 
                        dto.getRowIndex(), dto.getSpName(), dto.getChargeItem());
            } catch (Exception e) {
                log.error("保存失败 - 行号: {}, 服务商: {}, 收费项目: {}, 错误: {}", 
                        dto.getRowIndex(), dto.getSpName(), dto.getChargeItem(), e.getMessage(), e);
                throw e;
            }
        }
        
        log.info("费用映射数据保存完成，共 {} 条", validDataList.size());
    }

    /**
     * 转换为Excel DTO（用于错误文件导出）
     */
    private List<FeeMappingExcelDTO> convertToExcelDTO(List<FeeMappingImportDTO> dataList) {
        return dataList.stream()
                .map(FeeMappingImportDTO::toExcelDTO)
                .collect(Collectors.toList());
    }

}
