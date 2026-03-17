package org.bsq.tms.fee.modules.accrual.service.impl;

import java.util.*;
import java.util.stream.Collectors;

import org.bsq.tms.fee.common.enums.BusinessLogTypeEnum;
import org.bsq.tms.fee.common.enums.FeeMappingEnums;
import org.bsq.tms.fee.common.enums.OperateTypeEnum;
import org.bsq.tms.fee.common.enums.StatusEnum;
import org.bsq.tms.fee.common.enums.YesNoEnum;
import org.bsq.tms.fee.common.feign.BaseSupplierFeignService;
import org.bsq.tms.common.service.IOperationLogSaveService;
import org.bsq.tms.fee.modules.accrual.domain.dto.*;
import org.bsq.tms.fee.modules.accrual.mapper.FeeAccrualManualEntryMapper;
import org.bsq.tms.fee.modules.accrual.service.IFeeMappingService;
import org.bsq.tms.fee.modules.accrual.domain.entity.FeeAccrualFeeMapping;
import org.bsq.tms.fee.modules.accrual.domain.entity.FeeAccrualFeeMappingCategory;
import org.bsq.tms.fee.modules.accrual.domain.vo.FeeMappingDetailVO;
import org.bsq.tms.fee.modules.accrual.domain.vo.FeeMappingListVO;
import org.bsq.tms.fee.modules.accrual.mapper.FeeAccrualFeeMappingMapper;
import org.bsq.tms.fee.modules.accrual.service.IFeeAccrualFeeMappingCategoryService;
import org.bsq.tms.base.feign.supplier.api.dto.BaseSupplierApiDTO;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.util.CollectionUtils;

/**
 * 费用映射 Service实现类
 *
 * @author tms
 * @since 2025-11-18
 */
@Slf4j
@Service
public class FeeMappingServiceImpl extends ServiceImpl<FeeAccrualFeeMappingMapper, FeeAccrualFeeMapping>
        implements IFeeMappingService {

    @Resource
    private IFeeAccrualFeeMappingCategoryService categoryService;

    @Resource
    private IOperationLogSaveService operationLogSaveService;

    @Resource
    private BaseSupplierFeignService baseSupplierFeignService;

    @Resource
    private FeeAccrualManualEntryMapper manualEntryMapper;

    @Override
    public IPage<FeeMappingListVO> pageList(FeeMappingListQueryParam param) {
        log.info("查询费用映射列表，页码: {}, 每页: {}", param.getPageNo(), param.getPageSize());

        // 1. 创建分页对象
        Page<FeeMappingListQueryResultDTO> page = new Page<>(param.getPageNo(), param.getPageSize());

        // 2. 根据参数控制是否查询总数（导出场景设置为false以提高性能）
        if (param.getSearchCount() != null && !param.getSearchCount()) {
            page.setSearchCount(false);
            log.debug("关闭count查询，提高查询性能");
        }

        // 3. 使用自定义SQL查询（MyBatis-Plus自动添加分页和count）
        IPage<FeeMappingListQueryResultDTO> pageResult = baseMapper.queryFeeMappingList(page, param);

        // 4. 收集所有需要查询的 category_code（从 category_path 解析）
        Set<String> categoryCodes = new HashSet<>();
        for (FeeMappingListQueryResultDTO dto : pageResult.getRecords()) {
            String bsqCategoryPath = dto.getBsqCategoryPath();
            if (StrUtil.isNotBlank(bsqCategoryPath)) {
                String[] pathParts = bsqCategoryPath.split("/");
                categoryCodes.addAll(Arrays.asList(pathParts));
            }
        }

        // 5. 批量查询 category_code 对应的 category_name
        Map<String, String> codeToNameMap = new HashMap<>();
        if (!categoryCodes.isEmpty()) {
            LambdaQueryWrapper<FeeAccrualFeeMappingCategory> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.in(FeeAccrualFeeMappingCategory::getCategoryCode, categoryCodes)
                    .eq(FeeAccrualFeeMappingCategory::getCategoryType, "FEE")
                    .eq(FeeAccrualFeeMappingCategory::getStatus, StatusEnum.ENABLED.getCode())
                    .eq(FeeAccrualFeeMappingCategory::getIsDeleted, YesNoEnum.NO.getCode());
            List<FeeAccrualFeeMappingCategory> categories = categoryService.list(queryWrapper);
            
            codeToNameMap = categories.stream()
                    .collect(Collectors.toMap(
                            FeeAccrualFeeMappingCategory::getCategoryCode,
                            FeeAccrualFeeMappingCategory::getCategoryName,
                            (v1, v2) -> v1  // 如果有重复，保留第一个
                    ));
            log.debug("批量查询分类名称完成，共查询到 {} 个分类", codeToNameMap.size());
        }

        // 6. 转换为 VO（使用 category_name 而不是 category_code）
        Map<String, String> finalCodeToNameMap = codeToNameMap;
        List<FeeMappingListVO> voList = pageResult.getRecords().stream().map(dto -> {
            FeeMappingListVO vo = new FeeMappingListVO();
            vo.setId(dto.getId());
            vo.setSpCode(dto.getSpCode());
            vo.setSpName(dto.getSpName());
            vo.setChargeItem(dto.getChargeItem());
            vo.setFeeType(dto.getFeeType());
            vo.setFeeName(dto.getFeeName());
            vo.setUnit(dto.getUnit());
            vo.setBsqFeeCode(dto.getBsqFeeCode());
            vo.setFinanceCategoryCode(dto.getFinanceCategoryCode());
            vo.setStatus(dto.getStatus());
            vo.setUpdatedTime(dto.getUpdatedTime());
            
            // 解析 BSQ 费用分类的 category_path，并转换为 category_name
            String bsqCategoryPath = dto.getBsqCategoryPath();
            if (StrUtil.isNotBlank(bsqCategoryPath)) {
                String[] pathParts = bsqCategoryPath.split("/");
                if (pathParts.length >= 1) {
                    String code = pathParts[0];
                    vo.setBsqFeeLevel1Name(finalCodeToNameMap.getOrDefault(code, code));  // 优先使用 name，找不到则使用 code
                }
                if (pathParts.length >= 2) {
                    String code = pathParts[1];
                    vo.setBsqFeeLevel2Name(finalCodeToNameMap.getOrDefault(code, code));
                }
                if (pathParts.length >= 3) {
                    String code = pathParts[2];
                    vo.setBsqFeeMinDimensionName(finalCodeToNameMap.getOrDefault(code, code));
                }
            }
            
            // 财务分类名称（已经在 SQL 中查询）
            vo.setFinanceCategoryName(dto.getFinanceCategoryName());
            
            return vo;
        }).collect(Collectors.toList());

        // 6. 构造返回分页结果
        Page<FeeMappingListVO> resultPage = new Page<>(param.getPageNo(), param.getPageSize());
        resultPage.setRecords(voList);
        resultPage.setTotal(pageResult.getTotal());

        log.info("费用映射列表查询完成，返回记录数: {}", voList.size());
        return resultPage;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createFeeMapping(FeeMappingCreateParam param) {
        log.info("开始创建费用映射，服务商编码: {}, 收费项目: {}", param.getSpCode(), param.getChargeItem());

        // 校验分类编码是否存在
        validateCategoryExists(param.getBsqFeeCode());
        validateCategoryExists(param.getFinanceCategoryCode());

        // 校验唯一性（包含费用类型）
        validateUniqueness(null, param.getSpCode(), param.getChargeItem(), param.getFeeType(),
                param.getFeeName(), param.getUnit(), param.getBsqFeeCode(), param.getFinanceCategoryCode());

        // 创建实体
        FeeAccrualFeeMapping entity = new FeeAccrualFeeMapping();
        BeanUtils.copyProperties(param, entity);
        entity.setStatus(StatusEnum.ENABLED.getCode());  // 默认启用
        entity.setLastUpdatedFrom(FeeMappingEnums.Source.UI.getCode());
        entity.setIsDeleted(YesNoEnum.NO.getCode());

        this.save(entity);

        // 保存操作日志
        saveOperateLog(entity.getId(), OperateTypeEnum.CREATE.getOperateType() , null, entity);

        log.info("费用映射创建成功，ID: {}", entity.getId());
        return entity.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateFeeMapping(FeeMappingUpdateParam param) {
        log.info("开始编辑费用映射，ID: {}", param.getId());

        // 查询原记录
        FeeAccrualFeeMapping oldEntity = this.getById(param.getId());
        if (oldEntity == null || oldEntity.getIsDeleted().equals(YesNoEnum.YES.getCode())) {
            throw new IllegalArgumentException("费用映射不存在");
        }

        // 校验分类编码是否存在
        validateCategoryExists(param.getBsqFeeCode());
        validateCategoryExists(param.getFinanceCategoryCode());

        // 校验唯一性（排除自己，使用原记录的spCode，包含费用类型）
        validateUniqueness(param.getId(), oldEntity.getSpCode(), param.getChargeItem(), param.getFeeType(),
                param.getFeeName(), param.getUnit(), param.getBsqFeeCode(), param.getFinanceCategoryCode());

        // 更新实体（注意：spCode不可编辑，使用原记录的值）
        FeeAccrualFeeMapping entity = new FeeAccrualFeeMapping();
        BeanUtils.copyProperties(param, entity);
        entity.setSpCode(oldEntity.getSpCode());  // 保持原服务商编码不变
        entity.setLastUpdatedFrom(FeeMappingEnums.Source.UI.getCode());

        this.updateById(entity);

        // 查询最新记录用于日志
        FeeAccrualFeeMapping newEntity = this.getById(param.getId());

        // 保存操作日志
        saveOperateLog(entity.getId(), OperateTypeEnum.UPDATE.getOperateType(), oldEntity, newEntity);

        log.info("费用映射编辑成功，ID: {}", param.getId());
    }

    @Override
    public FeeMappingDetailVO getDetail(Long id) {
        log.info("查询费用映射详情，ID: {}", id);

        FeeAccrualFeeMapping entity = this.getById(id);
        if (entity == null || entity.getIsDeleted().equals(YesNoEnum.YES.getCode())) {
            throw new IllegalArgumentException("费用映射不存在");
        }

        FeeMappingDetailVO vo = new FeeMappingDetailVO();
        BeanUtils.copyProperties(entity, vo);
 

        // 查询分类层级信息
        Map<String, CategoryHierarchyDTO> categoryHierarchyMap = buildCategoryHierarchyMap(Collections.singletonList(entity));
        
        // 填充费用分类层级信息
        CategoryHierarchyDTO bsqFeeHierarchy = categoryHierarchyMap.get(buildCategoryKey(entity.getBsqFeeCode(), FeeMappingEnums.CategoryType.FEE.getCode()));
        if (bsqFeeHierarchy != null) {
            vo.setBsqFeeLevel1Code(bsqFeeHierarchy.getLevel1Code());
            vo.setBsqFeeLevel1Name(bsqFeeHierarchy.getLevel1Name());
            vo.setBsqFeeLevel2Code(bsqFeeHierarchy.getLevel2Code());
            vo.setBsqFeeLevel2Name(bsqFeeHierarchy.getLevel2Name());
            vo.setBsqFeeMinDimensionCode(bsqFeeHierarchy.getLevel3Code());
            vo.setBsqFeeMinDimensionName(bsqFeeHierarchy.getLevel3Name());
        }
        
        // 填充财务分类信息（单层级）
        CategoryHierarchyDTO financeCategoryHierarchy = categoryHierarchyMap.get(buildCategoryKey(entity.getFinanceCategoryCode(), FeeMappingEnums.CategoryType.FINANCE.getCode()));
        if (financeCategoryHierarchy != null) {
            vo.setFinanceCategoryCode(entity.getFinanceCategoryCode());
            // 取最细维度名称
            String financeCategoryName = financeCategoryHierarchy.getLevel3Name();
            if (StrUtil.isBlank(financeCategoryName)) {
                financeCategoryName = financeCategoryHierarchy.getLevel2Name();
            }
            if (StrUtil.isBlank(financeCategoryName)) {
                financeCategoryName = financeCategoryHierarchy.getLevel1Name();
            }
            vo.setFinanceCategoryName(financeCategoryName);
        }

        log.info("费用映射详情查询完成，ID: {}", id);
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateStatus(FeeMappingStatusUpdateParam param) {
        log.info("开始批量更新费用映射状态，数量: {}, 状态: {}", param.getIds().size(), param.getStatus());

        // 查询待更新的记录
        List<FeeAccrualFeeMapping> entities = this.listByIds(param.getIds());
        if (entities.isEmpty()) {
            throw new IllegalArgumentException("费用映射不存在");
        }

        // 过滤已删除的记录
        List<FeeAccrualFeeMapping> validEntities = entities.stream()
                .filter(e -> e.getIsDeleted().equals(YesNoEnum.NO.getCode()))
                .collect(Collectors.toList());

        if (validEntities.isEmpty()) {
            throw new IllegalArgumentException("费用映射不存在或已删除");
        }

        // 批量更新状态
        LambdaUpdateWrapper<FeeAccrualFeeMapping> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.in(FeeAccrualFeeMapping::getId, validEntities.stream()
                        .map(FeeAccrualFeeMapping::getId)
                        .collect(Collectors.toList()))
                .set(FeeAccrualFeeMapping::getStatus, param.getStatus());

        this.update(updateWrapper);

        // 保存操作日志
        String operateType = param.getStatus().equals(StatusEnum.ENABLED.getCode()) ?
                OperateTypeEnum.ENABLE.getOperateType() : OperateTypeEnum.DISABLE.getOperateType();

        for (FeeAccrualFeeMapping oldEntity : validEntities) {
            FeeAccrualFeeMapping newEntity = new FeeAccrualFeeMapping();
            BeanUtils.copyProperties(oldEntity, newEntity);
            newEntity.setStatus(param.getStatus());

            saveOperateLog(oldEntity.getId(), operateType, oldEntity, newEntity);
        }

        log.info("费用映射状态更新成功，影响记录数: {}", validEntities.size());
    }

    /**
     * 校验分类编码是否存在
     */
    private void validateCategoryExists(String categoryCode) {
        LambdaQueryWrapper<FeeAccrualFeeMappingCategory> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(FeeAccrualFeeMappingCategory::getCategoryCode, categoryCode)
                .eq(FeeAccrualFeeMappingCategory::getStatus, StatusEnum.ENABLED.getCode())
                .eq(FeeAccrualFeeMappingCategory::getIsDeleted, YesNoEnum.NO.getCode());

        long count = categoryService.count(queryWrapper);
        if (count == 0) {
            throw new IllegalArgumentException("分类编码不存在或已禁用: " + categoryCode);
        }
    }

    /**
     * 校验唯一性：同一服务商+收费项目+费用类型+费用名称+单位+bsq_fee_code+finance_category_code不能重复
     */
    private void validateUniqueness(Long excludeId, String spCode, String chargeItem, String feeType,
                                     String feeName, String unit, String bsqFeeCode, String financeCategoryCode) {
        LambdaQueryWrapper<FeeAccrualFeeMapping> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(FeeAccrualFeeMapping::getSpCode, spCode)
                .eq(FeeAccrualFeeMapping::getChargeItem, chargeItem)
                .eq(FeeAccrualFeeMapping::getFeeType, feeType)
                .eq(FeeAccrualFeeMapping::getFeeName, feeName)
                .eq(FeeAccrualFeeMapping::getUnit, unit)
                .eq(FeeAccrualFeeMapping::getBsqFeeCode, bsqFeeCode)
                .eq(FeeAccrualFeeMapping::getFinanceCategoryCode, financeCategoryCode)
                .eq(FeeAccrualFeeMapping::getIsDeleted, YesNoEnum.NO.getCode());

        if (excludeId != null) {
            queryWrapper.ne(FeeAccrualFeeMapping::getId, excludeId);
        }

        long count = this.count(queryWrapper);
        if (count > 0) {
            throw new IllegalArgumentException("该费用映射配置已存在，不能重复添加");
        }
    }

    /**
     * 构建分类层级映射
     * 根据最小维度code，查询完整的分类层级信息
     */
    private Map<String, CategoryHierarchyDTO> buildCategoryHierarchyMap(List<FeeAccrualFeeMapping> mappings) {
        // 映射 code -> categoryType，费用分类用 FEE，财务分类用 FINANCE
        Map<String, String> codeTypeMap = new HashMap<>();
        for (FeeAccrualFeeMapping mapping : mappings) {
            if (StrUtil.isNotBlank(mapping.getBsqFeeCode())) {
                codeTypeMap.put(mapping.getBsqFeeCode(), FeeMappingEnums.CategoryType.FEE.getCode());
            }
            if (StrUtil.isNotBlank(mapping.getFinanceCategoryCode())) {
                codeTypeMap.put(mapping.getFinanceCategoryCode(), FeeMappingEnums.CategoryType.FINANCE.getCode());
            }
        }

        if (codeTypeMap.isEmpty()) {
            return Collections.emptyMap();
        }

        return queryCategoryHierarchy(codeTypeMap);
    }

    /**
     * 构建单个分类的完整层级信息（最多3级）
     * 根据最小维度code，通过category_path向上查询所有父级
     */
    private CategoryHierarchyDTO buildSingleCategoryHierarchy(String categoryCode, String categoryType) {
        if (StrUtil.isBlank(categoryCode) || StrUtil.isBlank(categoryType)) {
            return null;
        }

        // 查询当前分类
        LambdaQueryWrapper<FeeAccrualFeeMappingCategory> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(FeeAccrualFeeMappingCategory::getCategoryCode, categoryCode)
                .eq(FeeAccrualFeeMappingCategory::getCategoryType, categoryType)
                .eq(FeeAccrualFeeMappingCategory::getStatus, StatusEnum.ENABLED.getCode())
                .eq(FeeAccrualFeeMappingCategory::getIsDeleted, YesNoEnum.NO.getCode());

        FeeAccrualFeeMappingCategory currentCategory = categoryService.getOne(queryWrapper);
        if (currentCategory == null) {
            return null;
        }

        CategoryHierarchyDTO hierarchy = new CategoryHierarchyDTO();

        // 解析category_path获取所有父级code
        // category_path格式: code1/code2/code3/code4
        String categoryPath = currentCategory.getCategoryPath();
        if (StrUtil.isNotBlank(categoryPath)) {
            String[] pathCodes = categoryPath.split("/");

            // 查询所有相关的分类
            Set<String> allCodes = new HashSet<>(Arrays.asList(pathCodes));
            LambdaQueryWrapper<FeeAccrualFeeMappingCategory> allQueryWrapper = new LambdaQueryWrapper<>();
            allQueryWrapper.in(FeeAccrualFeeMappingCategory::getCategoryCode, allCodes)
                    .eq(FeeAccrualFeeMappingCategory::getCategoryType, categoryType)
                    .eq(FeeAccrualFeeMappingCategory::getIsDeleted, YesNoEnum.NO.getCode());

            List<FeeAccrualFeeMappingCategory> allCategories = categoryService.list(allQueryWrapper);

            // 按level分组
            Map<Integer, FeeAccrualFeeMappingCategory> levelMap = allCategories.stream()
                    .collect(Collectors.toMap(
                            FeeAccrualFeeMappingCategory::getCategoryLevel,
                            cat -> cat,
                            (v1, v2) -> v1));

            // 填充各级信息（最多3级）
            FeeAccrualFeeMappingCategory level1 = levelMap.get(1);
            if (level1 != null) {
                hierarchy.setLevel1Code(level1.getCategoryCode());
                hierarchy.setLevel1Name(level1.getCategoryName());
            }

            FeeAccrualFeeMappingCategory level2 = levelMap.get(2);
            if (level2 != null) {
                hierarchy.setLevel2Code(level2.getCategoryCode());
                hierarchy.setLevel2Name(level2.getCategoryName());
            }

            FeeAccrualFeeMappingCategory level3 = levelMap.get(3);
            if (level3 != null) {
                hierarchy.setLevel3Code(level3.getCategoryCode());
                hierarchy.setLevel3Name(level3.getCategoryName());
            }
        }

        return hierarchy;
    }

    /**
     * 保存操作日志
     * 参考 BaseTransportModeServiceImpl 的实现
     */
    @Override
    public void saveOperateLog(Long id, String operationType, FeeAccrualFeeMapping before, FeeAccrualFeeMapping after) {
        try {
            // 判断是启用/禁用操作还是新增/修改操作
            boolean isStatusOperation = OperateTypeEnum.ENABLE.getOperateType().equals(operationType) 
                    || OperateTypeEnum.DISABLE.getOperateType().equals(operationType);
            
            if (isStatusOperation) {
                // 启用/禁用操作：使用状态对比DTO
                saveStatusOperateLog(id, operationType, before, after);
            } else {
                // 新增/修改操作：使用完整对比DTO
                saveFullOperateLog(id, operationType, before, after);
            }
        } catch (Exception e) {
            log.error("保存费用映射操作日志失败，ID: {}, 操作类型: {}", id, operationType, e);
        }
    }

    /**
     * 保存启用/禁用操作日志
     */
    private void saveStatusOperateLog(Long id, String operationType, FeeAccrualFeeMapping before, FeeAccrualFeeMapping after) {
        // 旧数据
        FeeMappingCompareStatusDTO beforeDTO = null;
        if (before != null) {
            beforeDTO = new FeeMappingCompareStatusDTO();
            beforeDTO.setId(before.getId());
            beforeDTO.setStatus(StatusEnum.getValueByCode(before.getStatus()));
        }

        // 新数据
        FeeMappingCompareStatusDTO afterDTO = new FeeMappingCompareStatusDTO();
        afterDTO.setId(after.getId());
        afterDTO.setStatus(StatusEnum.getValueByCode(after.getStatus()));

        // 保存操作日志
        operationLogSaveService.saveOperationLog(
                BusinessLogTypeEnum.FEE_MAPPING.getCode(),
                id,
                operationType,
                beforeDTO,
                afterDTO
        );
    }

    /**
     * 保存新增/修改操作日志
     */
    private void saveFullOperateLog(Long id, String operationType, FeeAccrualFeeMapping before, FeeAccrualFeeMapping after) {
        // 收集需要查询的服务商编码和分类编码
        Set<String> spCodes = new HashSet<>();
        Map<String, String> categoryCodeTypeMap = new HashMap<>();

        if (before != null) {
            if (StrUtil.isNotBlank(before.getSpCode())) {
                spCodes.add(before.getSpCode());
            }
            if (StrUtil.isNotBlank(before.getBsqFeeCode())) {
                categoryCodeTypeMap.put(before.getBsqFeeCode(), FeeMappingEnums.CategoryType.FEE.getCode());
            }
            if (StrUtil.isNotBlank(before.getFinanceCategoryCode())) {
                categoryCodeTypeMap.put(before.getFinanceCategoryCode(), FeeMappingEnums.CategoryType.FINANCE.getCode());
            }
        }

        if (after != null) {
            if (StrUtil.isNotBlank(after.getSpCode())) {
                spCodes.add(after.getSpCode());
            }
            if (StrUtil.isNotBlank(after.getBsqFeeCode())) {
                categoryCodeTypeMap.put(after.getBsqFeeCode(), FeeMappingEnums.CategoryType.FEE.getCode());
            }
            if (StrUtil.isNotBlank(after.getFinanceCategoryCode())) {
                categoryCodeTypeMap.put(after.getFinanceCategoryCode(), FeeMappingEnums.CategoryType.FINANCE.getCode());
            }
        }

        // 批量查询服务商名称
        Map<String, String> spCodeToNameMap = querySupplierNames(spCodes);

        // 批量查询分类信息
        Map<String, CategoryHierarchyDTO> categoryHierarchyMap = queryCategoryHierarchy(categoryCodeTypeMap);

        // 旧数据
        FeeMappingCompareDTO beforeDTO = null;
        if (before != null) {
            beforeDTO = buildCompareDTO(before, spCodeToNameMap, categoryHierarchyMap);
        }

        // 新数据
        FeeMappingCompareDTO afterDTO = buildCompareDTO(after, spCodeToNameMap, categoryHierarchyMap);

        // 保存操作日志
        operationLogSaveService.saveOperationLog(
                BusinessLogTypeEnum.FEE_MAPPING.getCode(),
                id,
                operationType,
                beforeDTO,
                afterDTO
        );
    }

    /**
     * 查询服务商名称（根据 spCode）
     * 使用统一的 BaseSupplierFeignService 封装 Feign 调用
     */
    private Map<String, String> querySupplierNames(Set<String> spCodes) {
        if (CollUtil.isEmpty(spCodes)) {
            return Collections.emptyMap();
        }

        // 新增/编辑/导入后日志记录场景：此处持有的是服务商编码集合，必须调用“按编码查询”的远程接口
        List<BaseSupplierApiDTO> supplierList = baseSupplierFeignService.listByCodes(new ArrayList<>(spCodes));
        if (CollUtil.isEmpty(supplierList)) {
            return Collections.emptyMap();
        }
        return supplierList.stream()
                .filter(dto -> StrUtil.isNotBlank(dto.getSpCode()) && StrUtil.isNotBlank(dto.getSpName()))
                .collect(Collectors.toMap(BaseSupplierApiDTO::getSpCode, BaseSupplierApiDTO::getSpName, (v1, v2) -> v2));
    }

    /**
     * 批量查询分类层级信息
     */
    private Map<String, CategoryHierarchyDTO> queryCategoryHierarchy(Map<String, String> categoryCodeTypeMap) {
        if (CollUtil.isEmpty(categoryCodeTypeMap)) {
            return Collections.emptyMap();
        }

        Map<String, CategoryHierarchyDTO> resultMap = new HashMap<>();

        for (Map.Entry<String, String> entry : categoryCodeTypeMap.entrySet()) {
            CategoryHierarchyDTO hierarchy = buildSingleCategoryHierarchy(entry.getKey(), entry.getValue());
            if (hierarchy != null) {
                String mapKey = buildCategoryKey(entry.getKey(), entry.getValue());
                if (mapKey != null) {
                    resultMap.put(mapKey, hierarchy);
                }
            }
        }

        return resultMap;
    }

    /**
     * 构建 CompareDTO
     */
    private FeeMappingCompareDTO buildCompareDTO(FeeAccrualFeeMapping entity,
                                                  Map<String, String> spCodeToNameMap,
                                                  Map<String, CategoryHierarchyDTO> categoryHierarchyMap) {
        FeeMappingCompareDTO dto = new FeeMappingCompareDTO();
        dto.setId(entity.getId());
        dto.setSpName(spCodeToNameMap.getOrDefault(entity.getSpCode(), entity.getSpCode())); // 如果查不到名称，显示编码
        dto.setChargeItem(entity.getChargeItem());
        dto.setFeeType(entity.getFeeType());
        dto.setFeeName(entity.getFeeName());
        dto.setUnit(entity.getUnit());

        // 填充BSQ费用分类路径（格式：一级/二级/最小维度）
        CategoryHierarchyDTO bsqHierarchy = categoryHierarchyMap.get(buildCategoryKey(entity.getBsqFeeCode(), FeeMappingEnums.CategoryType.FEE.getCode()));
        if (bsqHierarchy != null) {
            String bsqPath = buildCategoryPath(
                    bsqHierarchy.getLevel1Name(),
                    bsqHierarchy.getLevel2Name(),
                    bsqHierarchy.getLevel3Name()
            );
            dto.setBsqFeeCategoryPath(bsqPath);
        }

        // 填充财务分类路径（格式：一级/二级/最小维度）
        CategoryHierarchyDTO financeHierarchy = categoryHierarchyMap.get(buildCategoryKey(entity.getFinanceCategoryCode(), FeeMappingEnums.CategoryType.FINANCE.getCode()));
        if (financeHierarchy != null) {
            String financePath = buildCategoryPath(
                    financeHierarchy.getLevel1Name(),
                    financeHierarchy.getLevel2Name(),
                    financeHierarchy.getLevel3Name()
            );
            dto.setFinanceCategoryPath(financePath);
        }

        return dto;
    }

    /**
     * 构建分类路径（格式：一级/二级/最小维度）
     */
    private String buildCategoryPath(String level1, String level2, String level3) {
        List<String> pathParts = new ArrayList<>();
        
        if (StrUtil.isNotBlank(level1)) {
            pathParts.add(level1);
        }
        if (StrUtil.isNotBlank(level2)) {
            pathParts.add(level2);
        }
        if (StrUtil.isNotBlank(level3)) {
            pathParts.add(level3);
        }
        
        return pathParts.isEmpty() ? "" : String.join("/", pathParts);
    }

    /**
     * 分类Map的键：code + categoryType，防止不同类型但同code的冲突
     */
    private String buildCategoryKey(String code, String categoryType) {
        if (StrUtil.isBlank(code) || StrUtil.isBlank(categoryType)) {
            return null;
        }
        return code + "|" + categoryType;
    }

    @Override
    public FeeAccrualFeeMapping getListBySpCodeAndFeeCode(String spCode, String feeCode) {
        LambdaQueryWrapper<FeeAccrualFeeMapping> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(FeeAccrualFeeMapping::getSpCode, spCode).eq(FeeAccrualFeeMapping::getBsqFeeCode, feeCode)
            .eq(FeeAccrualFeeMapping::getIsDeleted, YesNoEnum.NO.getCode());
        return baseMapper.selectOne(queryWrapper);
    }

    @Override
    public List<FeeAccrualFeeMapping> getListBySpCode(Collection<String> spCode) {
        return baseMapper
            .selectList(new LambdaQueryWrapper<FeeAccrualFeeMapping>().in(FeeAccrualFeeMapping::getSpCode, spCode)
                .eq(FeeAccrualFeeMapping::getIsDeleted, YesNoEnum.NO.getCode()));
    }

    @Override
    public int countManualEntriesByFeeCategoryCode(List<String> codeList) {
        return manualEntryMapper.queryCountByCategoryCode(codeList.size() > 0 ? codeList.get(0) : null, codeList.size() > 1 ? codeList.get(1) : null, codeList.size() > 2 ? codeList.get(2) : null);
    }

    @Override
    public FeeAccrualFeeMapping getByUniqueKey(String spCode, String chargeItem, String feeType, String feeName,
                                                String unit, String bsqFeeCode, String financeCategoryCode) {
        LambdaQueryWrapper<FeeAccrualFeeMapping> query = new LambdaQueryWrapper<>();
        query.eq(FeeAccrualFeeMapping::getSpCode, spCode)
                .eq(FeeAccrualFeeMapping::getChargeItem, chargeItem)
                .eq(FeeAccrualFeeMapping::getFeeType, feeType)
                .eq(FeeAccrualFeeMapping::getFeeName, feeName)
                .eq(FeeAccrualFeeMapping::getUnit, unit)
                .eq(FeeAccrualFeeMapping::getBsqFeeCode, bsqFeeCode)
                .eq(FeeAccrualFeeMapping::getFinanceCategoryCode, financeCategoryCode)
                .eq(FeeAccrualFeeMapping::getIsDeleted, YesNoEnum.NO.getCode());
        return this.getOne(query);
    }

    /*@Override
    @Transactional(rollbackFor = Exception.class)
    public FeeAccrualFeeMapping saveOrUpdateByUniqueKey(String spCode, String chargeItem, String feeType,
                                                          String feeName, String unit, String bsqFeeCode,
                                                          String financeCategoryCode, String operateType) {
        // 1. 校验分类编码是否存在
        validateCategoryExists(bsqFeeCode);
        validateCategoryExists(financeCategoryCode);

        // 2. 根据唯一键查询是否已存在
        FeeAccrualFeeMapping existingEntity = getByUniqueKey(spCode, chargeItem, feeName, unit, bsqFeeCode, financeCategoryCode);

        if (existingEntity != null) {
            // 已存在，执行更新操作
            log.debug("检测到重复数据，执行更新操作 - ID: {}, 服务商: {}, 收费项目: {}",
                    existingEntity.getId(), spCode, chargeItem);

            // 记录更新前的数据
            FeeAccrualFeeMapping beforeEntity = new FeeAccrualFeeMapping();
            BeanUtils.copyProperties(existingEntity, beforeEntity);

            // 更新字段（只更新费用类型，其他唯一键字段不变）
            existingEntity.setFeeType(feeType);
            existingEntity.setStatus(StatusEnum.ENABLED.getCode());  // 默认启用
            existingEntity.setLastUpdatedFrom(FeeMappingEnums.Source.IMPORT.getCode());

            // 保存到数据库
            this.updateById(existingEntity);

            // 记录操作日志
            saveOperateLog(existingEntity.getId(), operateType, beforeEntity, existingEntity);

            return existingEntity;
        } else {
            // 不存在，执行新增操作
            log.debug("新增数据 - 服务商: {}, 收费项目: {}", spCode, chargeItem);

            // 构建实体对象
            FeeAccrualFeeMapping entity = new FeeAccrualFeeMapping();
            entity.setSpCode(spCode);
            entity.setChargeItem(chargeItem);
            entity.setFeeType(feeType);
            entity.setFeeName(feeName);
            entity.setUnit(unit);
            entity.setBsqFeeCode(bsqFeeCode);
            entity.setFinanceCategoryCode(financeCategoryCode);
            entity.setStatus(StatusEnum.ENABLED.getCode());  // 默认启用
            entity.setLastUpdatedFrom(FeeMappingEnums.Source.IMPORT.getCode());
            entity.setIsDeleted(YesNoEnum.NO.getCode());

            // 保存到数据库
            this.save(entity);

            // 记录操作日志
            saveOperateLog(entity.getId(), operateType, null, entity);

            return entity;
        }
    }*/

    /**
     * 根据费用分类和费用项查询三级分类
     *
     * @param feeType 收费项目（费用分类）
     * @param feeName 费用名称（费用项）
     * @return 三级分类DTO
     */
    @Override
    public FeeCategoryLevelDTO queryFeeCategoryLevels(String feeType, String feeName) {
        // 参数校验

        try {
            // 步骤1：根据费用分类和费用项查询BSQ费用编码
            String bsqFeeCode = baseMapper.queryBsqFeeCode(feeType, feeName);

            if (StrUtil.isBlank(bsqFeeCode)) {
                log.warn("未找到费项映射: feeType={}, feeName={}",
                        feeType, feeName);
                return null;
            }

            // 步骤2：根据BSQ费用编码查询分类信息
            LambdaQueryWrapper<FeeAccrualFeeMappingCategory> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(FeeAccrualFeeMappingCategory::getCategoryCode, bsqFeeCode)
                    .eq(FeeAccrualFeeMappingCategory::getCategoryType, "FEE")
                    .eq(FeeAccrualFeeMappingCategory::getStatus, StatusEnum.ENABLED.getCode())
                    .eq(FeeAccrualFeeMappingCategory::getIsDeleted, YesNoEnum.NO.getCode())
                    .last("LIMIT 1");

            FeeAccrualFeeMappingCategory category = categoryService.getOne(queryWrapper);

            if (category == null || StrUtil.isBlank(category.getCategoryPath())) {
                log.warn("未找到费用分类路径: bsqFeeCode={}", bsqFeeCode);
                return buildDefaultLevels(bsqFeeCode, null);
            }

            // 步骤3：解析分类路径为三级分类
            return parseCategoryPath(category.getCategoryPath(), bsqFeeCode);

        } catch (Exception e) {
            log.error("查询费项分类失败: feeType={}, feeName={}",
                    feeType, feeName, e);
            return null;
        }
    }

    /**
     * 批量查询费项分类
     * 性能优化：一次性查询所有费用项的分类信息
     *
     * @param feeCategory 费用分类（如"出库费"）
     * @param feeItems 费用项列表（如["拣货费", "包装费"]）
     * @return Map<费用项, 三级分类DTO>
     */
    @Override
    public Map<String, FeeCategoryLevelDTO> batchQueryFeeCategoryLevels(String feeCategory, List<String> feeItems) {
        log.info("批量查询费项分类: feeCategory={}, feeItemCount={}", feeCategory, feeItems.size());

        Map<String, FeeCategoryLevelDTO> resultMap = new HashMap<>();

        if (CollectionUtils.isEmpty(feeItems)) {
            return resultMap;
        }

        try {
            // 去重
            List<String> distinctFeeItems = feeItems.stream().distinct().collect(Collectors.toList());

            // 步骤1：批量查询BSQ费用编码
            List<Map<String, String>> bsqFeeCodeMaps = baseMapper.batchQueryBsqFeeCodes(feeCategory, distinctFeeItems);

            if (CollectionUtils.isEmpty(bsqFeeCodeMaps)) {
                log.warn("批量查询BSQ费用编码为空: feeCategory={}", feeCategory);
                return resultMap;
            }

            // 转换为Map<费用项, BSQ费用编码>
            Map<String, String> feeItemToBsqCodeMap = new HashMap<>();
            for (Map<String, String> map : bsqFeeCodeMaps) {
                String feeItem = map.get("feeItem");
                String bsqFeeCode = map.get("bsqFeeCode");
                if (StrUtil.isNotBlank(feeItem) && StrUtil.isNotBlank(bsqFeeCode)) {
                    feeItemToBsqCodeMap.put(feeItem, bsqFeeCode);
                }
            }

            log.debug("批量查询BSQ费用编码成功: mappingCount={}", feeItemToBsqCodeMap.size());

            // 步骤2：批量查询分类信息
            List<String> bsqFeeCodes = new ArrayList<>(feeItemToBsqCodeMap.values());

            if (CollectionUtils.isEmpty(bsqFeeCodes)) {
                return resultMap;
            }

            LambdaQueryWrapper<FeeAccrualFeeMappingCategory> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.in(FeeAccrualFeeMappingCategory::getCategoryCode, bsqFeeCodes)
                    .eq(FeeAccrualFeeMappingCategory::getCategoryType, "FEE")
                    .eq(FeeAccrualFeeMappingCategory::getStatus, StatusEnum.ENABLED.getCode())
                    .eq(FeeAccrualFeeMappingCategory::getIsDeleted, YesNoEnum.NO.getCode());

            List<FeeAccrualFeeMappingCategory> categories = categoryService.list(queryWrapper);

            // 构建BSQ费用编码到分类路径的映射
            Map<String, String> bsqCodeToCategoryPathMap = new HashMap<>();
            for (FeeAccrualFeeMappingCategory category : categories) {
                if (StrUtil.isNotBlank(category.getCategoryPath())) {
                    bsqCodeToCategoryPathMap.put(category.getCategoryCode(), category.getCategoryPath());
                }
            }

            log.debug("批量查询分类路径成功: categoryCount={}", categories.size());

            // 步骤3：组装结果
            for (Map.Entry<String, String> entry : feeItemToBsqCodeMap.entrySet()) {
                String feeItem = entry.getKey();
                String bsqFeeCode = entry.getValue();
                String categoryPath = bsqCodeToCategoryPathMap.get(bsqFeeCode);

                FeeCategoryLevelDTO levelDTO;
                if (StrUtil.isNotBlank(categoryPath)) {
                    levelDTO = parseCategoryPath(categoryPath, bsqFeeCode);
                } else {
                    levelDTO = buildDefaultLevels(bsqFeeCode, null);
                    log.debug("未找到费用分类路径: bsqFeeCode={}", bsqFeeCode);
                }

                resultMap.put(feeItem, levelDTO);
            }

            log.info("批量查询费项分类完成: feeCategory={}, resultCount={}/{}", 
                    feeCategory, resultMap.size(), distinctFeeItems.size());

            return resultMap;

        } catch (Exception e) {
            log.error("批量查询费项分类失败: feeCategory={}", feeCategory, e);
            return resultMap;
        }
    }

    /**
     * 解析分类路径为三级分类
     *
     * @param categoryPath 分类路径（格式：level1/level2/level3）
     * @param bsqFeeCode BSQ费用编码
     * @return 三级分类DTO
     */
    private FeeCategoryLevelDTO parseCategoryPath(String categoryPath, String bsqFeeCode) {
        // 按"/"分割路径
        String[] levels = categoryPath.split("/");

        FeeCategoryLevelDTO.FeeCategoryLevelDTOBuilder builder = FeeCategoryLevelDTO.builder()
                .bsqFeeCode(bsqFeeCode)
                .categoryPath(categoryPath);

        // 根据层级数量设置各级分类
        if (levels.length >= 1) {
            builder.level1(levels[0].trim());
        }
        if (levels.length >= 2) {
            builder.level2(levels[1].trim());
        }
        if (levels.length >= 3) {
            builder.level3(levels[2].trim());
        }

        FeeCategoryLevelDTO result = builder.build();

        log.debug("费项分类映射成功: bsqFeeCode={}, level1={}, level2={}, level3={}",
                bsqFeeCode, result.getLevel1(), result.getLevel2(), result.getLevel3());

        return result;
    }

    /**
     * 构建默认的分类层级（当未找到分类路径时）
     *
     * @param bsqFeeCode BSQ费用编码
     * @param categoryPath 分类路径
     * @return 三级分类DTO
     */
    private FeeCategoryLevelDTO buildDefaultLevels(String bsqFeeCode, String categoryPath) {
        return FeeCategoryLevelDTO.builder()
                .bsqFeeCode(bsqFeeCode)
                .categoryPath(categoryPath)
                .level1(null)
                .level2(null)
                .level3(null)
                .build();
    }
}

