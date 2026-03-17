package org.bsq.tms.fee.modules.accrual.domain.validator;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.bsq.tms.fee.common.enums.FeeMappingEnums;
import org.bsq.tms.fee.common.enums.StatusEnum;
import org.bsq.tms.fee.modules.accrual.domain.dto.FeeMappingCategoryCreateRequest;
import org.bsq.tms.fee.modules.accrual.domain.entity.FeeAccrualFeeMapping;
import org.bsq.tms.fee.modules.accrual.domain.entity.FeeAccrualFeeMappingCategory;
import org.bsq.tms.fee.modules.accrual.domain.assembler.FeeMappingCategoryAssembler;
import org.bsq.tms.fee.modules.accrual.domain.dto.FeeMappingCategoryUpdateRequest;
import org.bsq.tms.fee.modules.accrual.service.FeeAccrualManualEntryAppService;
import org.bsq.tms.fee.modules.accrual.service.IFeeAccrualFeeMappingCategoryService;
import org.bsq.tms.fee.modules.accrual.service.IFeeMappingService;
import org.springframework.stereotype.Component;

/**
 * 分类业务校验器
 */
@Component
@RequiredArgsConstructor
public class FeeMappingCategoryValidator {

    private static final int MAX_CATEGORY_LEVEL = 4;

    private final IFeeAccrualFeeMappingCategoryService categoryService;
    private final IFeeMappingService feeMappingService;

    public FeeAccrualFeeMappingCategory validateForCreate(FeeMappingCategoryCreateRequest request) {
        FeeAccrualFeeMappingCategory parent = resolveParent(request.parentId());
        validateCategoryType(parent, request.categoryType());
        int level = calculateLevel(parent);
        if (level > MAX_CATEGORY_LEVEL) {
            throw new IllegalArgumentException("分类层级最多支持四级");
        }
        ensureNameUnique(request.categoryName(), request.parentId(), request.categoryType(), null);
        ensureCodeUnique(request.categoryCode(), request.categoryType(), null);

        String path = buildPath(parent, request.categoryCode(), request.categoryName());
        FeeAccrualFeeMappingCategory entity = FeeMappingCategoryAssembler
                .toEntityForCreate(request, level, path);

        if (parent != null) {
            entity.setParentId(parent.getId());
        } else {
            entity.setParentId(0L);
        }
        return entity;
    }

    public FeeAccrualFeeMappingCategory validateForUpdate(FeeMappingCategoryUpdateRequest request) {
        FeeAccrualFeeMappingCategory exist = categoryService.getById(request.categoryId());
        if (exist == null) {
            throw new IllegalArgumentException("分类不存在");
        }
        ensureNameUnique(request.categoryName(), exist.getParentId(),
                FeeMappingEnums.CategoryType.valueOf(exist.getCategoryType()), exist.getId());
        ensureCodeUnique(request.categoryCode(),
                FeeMappingEnums.CategoryType.valueOf(exist.getCategoryType()), exist.getId());

        if (Objects.equals(StatusEnum.DISABLED.getCode(), request.status())
                && isCategoryReferenced(exist)) {
            throw new IllegalArgumentException("分类已被费用映射引用，无法停用");
        }

        FeeMappingCategoryAssembler.applyUpdate(exist, request);
        return exist;
    }

    public FeeAccrualFeeMappingCategory validateForDelete(Long categoryId) {
        FeeAccrualFeeMappingCategory exist = categoryService.getById(categoryId);
        if (exist == null) {
            throw new IllegalArgumentException("分类不存在");
        }
        long childCount = categoryService.count(Wrappers.<FeeAccrualFeeMappingCategory>lambdaQuery()
                .eq(FeeAccrualFeeMappingCategory::getParentId, categoryId));
        if (childCount > 0) {
            throw new IllegalArgumentException("存在子分类，请先删除子分类");
        }
        if (isCategoryReferenced(exist)) {
            throw new IllegalArgumentException("分类已被费用映射引用，无法删除");
        }
        if (isManualReferenced(exist)) {
            throw new IllegalArgumentException("分类已被费用补录引用，无法删除");
        }
        return exist;
    }

    public FeeAccrualFeeMappingCategory validateForUpdate(Long categoryId) {
        FeeAccrualFeeMappingCategory exist = categoryService.getById(categoryId);
        if (exist == null) {
            throw new IllegalArgumentException("分类不存在");
        }
        long childCount = categoryService.count(Wrappers.<FeeAccrualFeeMappingCategory>lambdaQuery()
                .eq(FeeAccrualFeeMappingCategory::getParentId, categoryId));
        if (childCount > 0) {
            throw new IllegalArgumentException("存在子分类，请先修改子分类");
        }
        if (isCategoryReferenced(exist)) {
            throw new IllegalArgumentException("分类已被费用映射引用，无法修改");
        }
        if (isManualReferenced(exist)) {
            throw new IllegalArgumentException("分类已被费用补录引用，无法修改");
        }
        return exist;
    }

    private FeeAccrualFeeMappingCategory resolveParent(Long parentId) {
        if (parentId == null || parentId <= 0) {
            return null;
        }
        FeeAccrualFeeMappingCategory parent = categoryService.getById(parentId);
        if (parent == null) {
            throw new IllegalArgumentException("父级分类不存在");
        }
        return parent;
    }

    private void validateCategoryType(FeeAccrualFeeMappingCategory parent,
                                      FeeMappingEnums.CategoryType selectType) {
        if (parent == null) {
            return;
        }
        if (!StrUtil.equals(parent.getCategoryType(), selectType.getCode())) {
            throw new IllegalArgumentException("父子分类类型必须一致");
        }
    }

    private int calculateLevel(FeeAccrualFeeMappingCategory parent) {
        if (parent == null) {
            return 1;
        }
        return Objects.requireNonNullElse(parent.getCategoryLevel(), 0) + 1;
    }

    private void ensureNameUnique(String categoryName, Long parentId, FeeMappingEnums.CategoryType type,
                                  Long excludeId) {
        long count = categoryService.count(Wrappers.<FeeAccrualFeeMappingCategory>lambdaQuery()
                .eq(FeeAccrualFeeMappingCategory::getCategoryType, type.getCode())
                .eq(FeeAccrualFeeMappingCategory::getParentId, parentId == null ? 0L : parentId)
                .eq(FeeAccrualFeeMappingCategory::getCategoryName, categoryName)
                .ne(excludeId != null, FeeAccrualFeeMappingCategory::getId, excludeId));
        if (count > 0) {
            throw new IllegalArgumentException("同层级下分类名称已存在");
        }
    }

    private void ensureCodeUnique(String categoryCode, FeeMappingEnums.CategoryType type, Long excludeId) {
        if (StrUtil.isBlank(categoryCode)) {
            return;
        }
        long count = categoryService.count(Wrappers.<FeeAccrualFeeMappingCategory>lambdaQuery()
                .eq(FeeAccrualFeeMappingCategory::getCategoryType, type.getCode())
                .eq(FeeAccrualFeeMappingCategory::getCategoryCode, categoryCode)
                .ne(excludeId != null, FeeAccrualFeeMappingCategory::getId, excludeId));
        if (count > 0) {
            throw new IllegalArgumentException("分类编码已存在");
        }
    }

    private String buildPath(FeeAccrualFeeMappingCategory parent, String categoryCode, String categoryName) {
        String selfCode = StrUtil.blankToDefault(categoryCode, categoryName);
        if (StrUtil.isBlank(selfCode)) {
            throw new IllegalArgumentException("分类编码和名称至少填写一项");
        }
        if (parent == null || StrUtil.isBlank(parent.getCategoryPath())) {
            return selfCode;
        }
        return parent.getCategoryPath() + "/" + selfCode;
    }

    private boolean isCategoryReferenced(FeeAccrualFeeMappingCategory category) {
        String code = category.getCategoryCode();
        if (StrUtil.isBlank(code)) {
            return false;
        }
        if (StrUtil.equals(category.getCategoryType(), FeeMappingEnums.CategoryType.FINANCE.getCode())) {
            return feeMappingService.count(Wrappers.<FeeAccrualFeeMapping>lambdaQuery()
                    .eq(FeeAccrualFeeMapping::getFinanceCategoryCode, code)
                    .last("limit 1")) > 0;
        }
        // 业务分类：检查 bsqFeeCode 字段（新表结构只存储最小维度编码）
        // 如果当前分类code在费用映射的bsqFeeCode中存在，说明被引用
        return feeMappingService.count(Wrappers.<FeeAccrualFeeMapping>lambdaQuery()
                .eq(FeeAccrualFeeMapping::getBsqFeeCode, code)
                .last("limit 1")) > 0;
    }

    private boolean isManualReferenced(FeeAccrualFeeMappingCategory category) {
        String path = category.getCategoryPath();
        if (StrUtil.isBlank(path)) {
            return false;
        }
        List<String> codeList = Arrays.asList(path.split("/"));
        if (StrUtil.equals(category.getCategoryType(), FeeMappingEnums.CategoryType.BIZ.getCode())) {
            return feeMappingService.countManualEntriesByFeeCategoryCode(codeList) > 0;
        }
        return false;
    }
}

