package org.bsq.tms.fee.modules.accrual.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.bsq.tms.fee.modules.accrual.domain.dto.FeeMappingCategoryCreateRequest;
import org.bsq.tms.fee.modules.accrual.domain.dto.FeeMappingCategoryDeleteRequest;
import org.bsq.tms.fee.modules.accrual.domain.dto.FeeMappingCategoryTreeQueryRequest;
import org.bsq.tms.fee.modules.accrual.domain.dto.FeeMappingCategoryUpdateRequest;
import org.bsq.tms.fee.modules.accrual.domain.vo.FeeMappingCategoryDetailVO;
import org.bsq.tms.fee.modules.accrual.domain.vo.FeeMappingCategoryTreeNodeVO;
import org.bsq.tms.fee.modules.accrual.service.FeeMappingCategoryAppService;
import org.jeecg.common.api.vo.Result;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 费用映射分类接口
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/accrual/fee-category")
@Tag(name = "费用映射分类管理", description = "分类树查询、分类新增、编辑、删除、详情接口")
public class FeeMappingCategoryController {

    private final FeeMappingCategoryAppService categoryAppService;

    @PostMapping("/tree")
    @Operation(summary = "查询分类树", operationId = "feeMappingCategory_tree")
    public Result<List<FeeMappingCategoryTreeNodeVO>> tree(
            @Valid @RequestBody FeeMappingCategoryTreeQueryRequest request) {
        return Result.ok(categoryAppService.queryCategoryTree(request));
    }

    @PostMapping("/create")
    @Operation(summary = "新增分类", operationId = "feeMappingCategory_create")
    public Result<Long> create(@Valid @RequestBody FeeMappingCategoryCreateRequest request) {
        return Result.ok(categoryAppService.createCategory(request));
    }

    @PostMapping("/update")
    @Operation(summary = "编辑分类", operationId = "feeMappingCategory_update")
    public Result<Void> update(@Valid @RequestBody FeeMappingCategoryUpdateRequest request) {
        categoryAppService.updateCategory(request);
        return Result.ok();
    }

    @PostMapping("/delete")
    @Operation(summary = "删除分类", operationId = "feeMappingCategory_delete")
    public Result<Void> delete(@Valid @RequestBody FeeMappingCategoryDeleteRequest request) {
        categoryAppService.deleteCategory(request);
        return Result.ok();
    }

    @GetMapping("/detail")
    @Operation(summary = "分类详情", operationId = "feeMappingCategory_detail")
    public Result<FeeMappingCategoryDetailVO> detail(
            @RequestParam("categoryId") Long categoryId) {
        return Result.ok(categoryAppService.queryCategoryDetail(categoryId));
    }
}

