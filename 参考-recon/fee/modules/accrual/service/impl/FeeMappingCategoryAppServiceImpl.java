package org.bsq.tms.fee.modules.accrual.service.impl;

import java.util.*;
import java.util.stream.Collectors;

import org.bsq.tms.common.service.IOperationLogSaveService;
import org.bsq.tms.fee.common.enums.StatusEnum;
import org.bsq.tms.fee.modules.accrual.domain.assembler.FeeMappingCategoryAssembler;
import org.bsq.tms.fee.modules.accrual.domain.dto.FeeMappingCategoryCreateRequest;
import org.bsq.tms.fee.modules.accrual.domain.dto.FeeMappingCategoryDeleteRequest;
import org.bsq.tms.fee.modules.accrual.domain.dto.FeeMappingCategoryTreeQueryRequest;
import org.bsq.tms.fee.modules.accrual.domain.dto.FeeMappingCategoryUpdateRequest;
import org.bsq.tms.fee.modules.accrual.domain.entity.FeeAccrualFeeMappingCategory;
import org.bsq.tms.fee.modules.accrual.domain.validator.FeeMappingCategoryValidator;
import org.bsq.tms.fee.modules.accrual.domain.vo.FeeMappingCategoryDetailVO;
import org.bsq.tms.fee.modules.accrual.domain.vo.FeeMappingCategoryTreeNodeVO;
import org.bsq.tms.fee.modules.accrual.service.FeeMappingCategoryAppService;
import org.bsq.tms.fee.modules.accrual.service.IFeeAccrualFeeMappingCategoryService;
import org.slf4j.MDC;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * 费用映射分类应用服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FeeMappingCategoryAppServiceImpl implements FeeMappingCategoryAppService {

    private static final String LOG_MODULE = "FEE_MAPPING_CATEGORY";

    private final IFeeAccrualFeeMappingCategoryService categoryService;
    private final FeeMappingCategoryValidator categoryValidator;
    private final IOperationLogSaveService operationLogSaveService;

    @Override
    public List<FeeMappingCategoryTreeNodeVO> queryCategoryTree(FeeMappingCategoryTreeQueryRequest request) {
        String traceId = Optional.ofNullable(MDC.get("traceId")).orElse("");
        log.info("【费用映射分类】查询分类树开始，traceId={}，categoryType={}，includeDisabled={}，keyword={}",
                traceId, request.categoryType(), request.includeDisabled(), request.keyword());

        LambdaQueryWrapper<FeeAccrualFeeMappingCategory> wrapper = Wrappers.lambdaQuery();
        wrapper.eq(FeeAccrualFeeMappingCategory::getCategoryType, request.categoryType().getCode());
        if (!Boolean.TRUE.equals(request.includeDisabled())) {
            wrapper.eq(FeeAccrualFeeMappingCategory::getStatus, StatusEnum.ENABLED.getCode());
        }
        wrapper.orderByAsc(FeeAccrualFeeMappingCategory::getSortOrder,
                FeeAccrualFeeMappingCategory::getId);
        List<FeeAccrualFeeMappingCategory> categories = categoryService.list(wrapper);

        if (StrUtil.isNotBlank(request.keyword())) {
            categories = filterByKeyword(categories, request.keyword());
        }

        List<FeeMappingCategoryTreeNodeVO> result = FeeMappingCategoryAssembler.buildTree(categories);
        log.info("【费用映射分类】查询分类树完成，traceId={}，节点数量={}", traceId, result.size());
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class, timeout = 30)
    public Long createCategory(FeeMappingCategoryCreateRequest request) {
        String traceId = Optional.ofNullable(MDC.get("traceId")).orElse("");
        log.info("【费用映射分类】新增分类开始，traceId={}，请求={}", traceId, request);

        FeeAccrualFeeMappingCategory entity = categoryValidator.validateForCreate(request);
        categoryService.save(entity);

        operationLogSaveService.saveOperationLog(LOG_MODULE, entity.getId(), "新增分类",
                null, request);
        log.info("【费用映射分类】新增分类完成，traceId={}，categoryId={}", traceId, entity.getId());
        return entity.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class, timeout = 30)
    public void updateCategory(FeeMappingCategoryUpdateRequest request) {
        String traceId = Optional.ofNullable(MDC.get("traceId")).orElse("");
        log.info("【费用映射分类】编辑分类开始，traceId={}，请求={}", traceId, request);
        categoryValidator.validateForUpdate(request.categoryId());
        FeeAccrualFeeMappingCategory beforeEntity = categoryService.getById(request.categoryId());
        if (beforeEntity == null) {
            throw new IllegalArgumentException("分类不存在");
        }
        FeeMappingCategoryDetailVO before = FeeMappingCategoryAssembler.toDetailVO(beforeEntity);

        FeeAccrualFeeMappingCategory entity = categoryValidator.validateForUpdate(request);
        categoryService.updateById(entity);

        FeeMappingCategoryDetailVO after = FeeMappingCategoryAssembler.toDetailVO(entity);
        operationLogSaveService.saveOperationLog(LOG_MODULE, entity.getId(), "编辑分类",
                before, after);
        log.info("【费用映射分类】编辑分类完成，traceId={}，categoryId={}", traceId, entity.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class, timeout = 30)
    public void deleteCategory(FeeMappingCategoryDeleteRequest request) {
        String traceId = Optional.ofNullable(MDC.get("traceId")).orElse("");
        log.info("【费用映射分类】删除分类开始，traceId={}，categoryId={}", traceId, request.categoryId());

        FeeAccrualFeeMappingCategory entity = categoryValidator.validateForDelete(request.categoryId());
        categoryService.removeById(request.categoryId());

        operationLogSaveService.saveOperationLog(LOG_MODULE, request.categoryId(), "删除分类",
                FeeMappingCategoryAssembler.toDetailVO(entity), null);
        log.info("【费用映射分类】删除分类完成，traceId={}，categoryId={}", traceId, request.categoryId());
    }

    @Override
    public FeeMappingCategoryDetailVO queryCategoryDetail(Long categoryId) {
        String traceId = Optional.ofNullable(MDC.get("traceId")).orElse("");
        log.info("【费用映射分类】查询分类详情，traceId={}，categoryId={}", traceId, categoryId);

        FeeAccrualFeeMappingCategory entity = categoryService.getById(categoryId);
        if (entity == null) {
            throw new IllegalArgumentException("分类不存在");
        }
        return FeeMappingCategoryAssembler.toDetailVO(entity);
    }

    private List<FeeAccrualFeeMappingCategory> filterByKeyword(List<FeeAccrualFeeMappingCategory> categories,
                                                               String keyword) {
        if (CollUtil.isEmpty(categories)) {
            return categories;
        }
        Map<Long, FeeAccrualFeeMappingCategory> categoryMap = categories.stream()
                .collect(Collectors.toMap(FeeAccrualFeeMappingCategory::getId, item -> item));
        Set<Long> retainIds = new HashSet<>();
        for (FeeAccrualFeeMappingCategory category : categories) {
            if (StrUtil.containsIgnoreCase(category.getCategoryName(), keyword)) {
                collectWithAncestors(category, categoryMap, retainIds);
            }
        }
        if (retainIds.isEmpty()) {
            return new ArrayList<>();
        }
        return categories.stream()
                .filter(item -> retainIds.contains(item.getId()))
                .collect(Collectors.toList());
    }

    private void collectWithAncestors(FeeAccrualFeeMappingCategory category,
                                      Map<Long, FeeAccrualFeeMappingCategory> categoryMap,
                                      Set<Long> retainIds) {
        Long currentId = category.getId();
        while (currentId != null && currentId > 0 && retainIds.add(currentId)) {
            FeeAccrualFeeMappingCategory current = categoryMap.get(currentId);
            if (current == null) {
                break;
            }
            currentId = Optional.ofNullable(current.getParentId()).orElse(0L);
        }
        // 根节点 (parentId = 0) 也需要保留
        retainIds.add(category.getId());
        if (category.getParentId() != null && category.getParentId() == 0L) {
            retainIds.add(category.getParentId());
        }
    }

    @Override
    public FeeAccrualFeeMappingCategory getCategory1ByCode(String code) {
        FeeAccrualFeeMappingCategory category =
            categoryService.getOne(new LambdaQueryWrapper<FeeAccrualFeeMappingCategory>()
                .eq(FeeAccrualFeeMappingCategory::getCategoryCode, code));
        if (category == null) {
            return null;
        }
        String[] split = category.getCategoryPath().split("/");
        return categoryService.getOne(new LambdaQueryWrapper<FeeAccrualFeeMappingCategory>()
            .eq(FeeAccrualFeeMappingCategory::getCategoryCode, split[0]));
    }

    @Override
    public FeeAccrualFeeMappingCategory getCategoryByCode(String code) {
        return categoryService.getOne(new LambdaQueryWrapper<FeeAccrualFeeMappingCategory>()
            .eq(FeeAccrualFeeMappingCategory::getCategoryCode, code).eq(FeeAccrualFeeMappingCategory::getIsDeleted, 0));
    }

    @Override
    public List<FeeAccrualFeeMappingCategory> getCategoryList(Collection<String> codes) {
        return categoryService.list(new LambdaQueryWrapper<FeeAccrualFeeMappingCategory>()
            .in(CollUtil.isNotEmpty(codes), FeeAccrualFeeMappingCategory::getCategoryCode, codes)
            .eq(FeeAccrualFeeMappingCategory::getIsDeleted, 0));
    }
}

