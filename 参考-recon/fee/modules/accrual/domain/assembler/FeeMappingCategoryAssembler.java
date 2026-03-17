package org.bsq.tms.fee.modules.accrual.domain.assembler;

import cn.hutool.core.collection.CollUtil;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import lombok.experimental.UtilityClass;
import org.bsq.tms.fee.common.enums.FeeMappingEnums;
import org.bsq.tms.fee.common.enums.StatusEnum;
import org.bsq.tms.fee.modules.accrual.domain.dto.FeeMappingCategoryCreateRequest;
import org.bsq.tms.fee.modules.accrual.domain.entity.FeeAccrualFeeMappingCategory;
import org.bsq.tms.fee.modules.accrual.domain.vo.FeeMappingCategoryDetailVO;
import org.bsq.tms.fee.modules.accrual.domain.vo.FeeMappingCategoryTreeNodeVO;
import org.bsq.tms.fee.modules.accrual.domain.dto.FeeMappingCategoryUpdateRequest;

/**
 * 分类装配器
 */
@UtilityClass
public class FeeMappingCategoryAssembler {

    public FeeAccrualFeeMappingCategory toEntityForCreate(FeeMappingCategoryCreateRequest request, int level,
                                                          String path) {
        FeeAccrualFeeMappingCategory entity = new FeeAccrualFeeMappingCategory();
        entity.setParentId(request.parentId());
        entity.setCategoryLevel(level);
        entity.setCategoryCode(request.categoryCode());
        entity.setCategoryName(request.categoryName());
        entity.setCategoryPath(path);
        entity.setCategoryType(request.categoryType().getCode());
        entity.setSortOrder(request.sortOrder());
        entity.setStatus(StatusEnum.ENABLED.getCode());
        entity.setRemark(request.remark());
        return entity;
    }

    public void applyUpdate(FeeAccrualFeeMappingCategory entity, FeeMappingCategoryUpdateRequest request) {
        entity.setCategoryName(request.categoryName());
        entity.setCategoryCode(request.categoryCode());
        entity.setSortOrder(request.sortOrder());
        entity.setRemark(request.remark());
    }

    public FeeMappingCategoryDetailVO toDetailVO(FeeAccrualFeeMappingCategory entity) {
        return new FeeMappingCategoryDetailVO(
                entity.getId(),
                entity.getParentId(),
                entity.getCategoryLevel(),
                entity.getCategoryCode(),
                entity.getCategoryName(),
                entity.getCategoryPath(),
                entity.getCategoryType(),
                entity.getSortOrder(),
                entity.getStatus(),
                entity.getRemark()
        );
    }

    public List<FeeMappingCategoryTreeNodeVO> buildTree(List<FeeAccrualFeeMappingCategory> categories) {
        if (CollUtil.isEmpty(categories)) {
            return new ArrayList<>();
        }
        Map<Long, FeeMappingCategoryTreeNodeVO> nodes = new HashMap<>();
        for (FeeAccrualFeeMappingCategory category : categories) {
            nodes.put(category.getId(), toTreeNode(category));
        }
        List<FeeMappingCategoryTreeNodeVO> roots = new ArrayList<>();
        for (FeeAccrualFeeMappingCategory category : categories) {
            Long parentId = category.getParentId();
            FeeMappingCategoryTreeNodeVO current = nodes.get(category.getId());
            if (parentId == null || parentId == 0L || !nodes.containsKey(parentId)) {
                roots.add(current);
                continue;
            }
            FeeMappingCategoryTreeNodeVO parent = nodes.get(parentId);
            parent.children().add(current);
        }
        return roots.stream()
                .peek(FeeMappingCategoryAssembler::sortChildrenRecursive)
                .sorted(Comparator.comparing(node -> Objects.requireNonNullElse(node.sortOrder(), 0)))
                .collect(Collectors.toList());
    }

    private FeeMappingCategoryTreeNodeVO toTreeNode(FeeAccrualFeeMappingCategory category) {
        return new FeeMappingCategoryTreeNodeVO(
                category.getId(),
                category.getParentId(),
                category.getCategoryLevel(),
                category.getCategoryCode(),
                category.getCategoryName(),
                category.getCategoryPath(),
                category.getCategoryType(),
                category.getSortOrder(),
                category.getStatus(),
                category.getRemark(),
                new ArrayList<>()
        );
    }

    private void sortChildrenRecursive(FeeMappingCategoryTreeNodeVO node) {
        if (CollUtil.isEmpty(node.children())) {
            return;
        }
        node.children().sort(Comparator.comparing(child -> Objects.requireNonNullElse(child.sortOrder(), 0)));
        node.children().forEach(FeeMappingCategoryAssembler::sortChildrenRecursive);
    }
}

