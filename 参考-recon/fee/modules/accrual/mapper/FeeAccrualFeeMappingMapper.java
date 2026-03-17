package org.bsq.tms.fee.modules.accrual.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.bsq.tms.fee.modules.accrual.domain.dto.FeeMappingListQueryParam;
import org.bsq.tms.fee.modules.accrual.domain.dto.FeeMappingListQueryResultDTO;
import org.bsq.tms.fee.modules.accrual.domain.entity.FeeAccrualFeeMapping;

import java.util.List;
import java.util.Map;

/**
* @author linyinghao
* @description 针对表【fee_accrual_fee_mapping(费用映射配置表)】的数据库操作Mapper
* @createDate 2025-11-10 10:28:48
*/
@Mapper
public interface FeeAccrualFeeMappingMapper extends BaseMapper<FeeAccrualFeeMapping> {

    /**
     * 查询费用映射列表（关联分类表）
     * MyBatis-Plus 会自动识别第一个 IPage 参数并添加分页逻辑
     * 
     * @param page 分页对象（必须是第一个参数）
     * @param param 查询条件
     * @return 分页结果
     */
    IPage<FeeMappingListQueryResultDTO> queryFeeMappingList(IPage<FeeMappingListQueryResultDTO> page, 
                                                              @Param("param") FeeMappingListQueryParam param);

    /**
     * 根据费用分类和费用项查询BSQ费用编码
     * @param feeType 费用分类
     * @param feeName 费用名称（费用项）
     * @return BSQ费用编码
     */
    String queryBsqFeeCode(@Param("feeType") String feeType,
                           @Param("feeName") String feeName);

    /**
     * 批量查询BSQ费用编码
     *
     * @param feeCategory 费用分类
     * @param feeItems 费用项列表
     * @return Map<费用项, BSQ费用编码>
     */
    List<Map<String, String>> batchQueryBsqFeeCodes(@Param("feeCategory") String feeCategory,
                                                    @Param("feeItems") List<String> feeItems);
}




