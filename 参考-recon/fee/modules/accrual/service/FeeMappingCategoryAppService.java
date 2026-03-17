package org.bsq.tms.fee.modules.accrual.service;

import java.util.Collection;
import java.util.List;

import org.bsq.tms.fee.modules.accrual.domain.dto.FeeMappingCategoryCreateRequest;
import org.bsq.tms.fee.modules.accrual.domain.dto.FeeMappingCategoryDeleteRequest;
import org.bsq.tms.fee.modules.accrual.domain.dto.FeeMappingCategoryTreeQueryRequest;
import org.bsq.tms.fee.modules.accrual.domain.dto.FeeMappingCategoryUpdateRequest;
import org.bsq.tms.fee.modules.accrual.domain.entity.FeeAccrualFeeMappingCategory;
import org.bsq.tms.fee.modules.accrual.domain.vo.FeeMappingCategoryDetailVO;
import org.bsq.tms.fee.modules.accrual.domain.vo.FeeMappingCategoryTreeNodeVO;

/**
 * 费用映射分类应用服务
 */
public interface FeeMappingCategoryAppService {

    /**
     * 查询分类树
     */
    List<FeeMappingCategoryTreeNodeVO> queryCategoryTree(FeeMappingCategoryTreeQueryRequest request);

    /**
     * 新增分类
     */
    Long createCategory(FeeMappingCategoryCreateRequest request);

    /**
     * 更新分类
     */
    void updateCategory(FeeMappingCategoryUpdateRequest request);

    /**
     * 删除分类
     */
    void deleteCategory(FeeMappingCategoryDeleteRequest request);

    /**
     * 查询分类详情
     */
    FeeMappingCategoryDetailVO queryCategoryDetail(Long categoryId);

    /**
     * 根据分类编码查询分类1(最上级)
     * 
     * @param code
     * @return
     */
    FeeAccrualFeeMappingCategory getCategory1ByCode(String code);

    /**
     * 根据分类编码查询分类
     * 
     * @param code
     * @return
     */
    FeeAccrualFeeMappingCategory getCategoryByCode(String code);

    /**
     * 根据分类编码列表查询分类
     * 
     * @param codes
     * @return
     */
    List<FeeAccrualFeeMappingCategory> getCategoryList(Collection<String> codes);
}

