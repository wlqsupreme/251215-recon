package org.bsq.tms.fee.modules.accrual.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.bsq.tms.fee.modules.accrual.domain.entity.FeeAccrualFeeMappingCategory;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;

import java.util.List;

/**
* @author linyinghao
* @description 针对表【fee_accrual_fee_mapping_category(费用分类树（业务/财务多级分类）)】的数据库操作Mapper
* @createDate 2025-11-10 10:28:48
*/
@Mapper
public interface FeeAccrualFeeMappingCategoryMapper extends BaseMapper<FeeAccrualFeeMappingCategory> {

    /**
     * 批量查询分类信息（根据 category_code 列表和分类类型）
     * @author sylvie.wang
     * @date 2025-12-29
     * @param categoryCodes category_code 列表
     * @param categoryType 分类类型："FEE" 或 "BIZ"
     * @return 分类信息列表（包含 category_code, category_name, category_level, parent_id, category_path）
     */
    List<FeeAccrualFeeMappingCategory> selectByCodesAndType(
            @Param("categoryCodes") List<String> categoryCodes,
            @Param("categoryType") String categoryType);
}




