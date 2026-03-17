package org.bsq.tms.fee.modules.accrual.mapper;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.bsq.tms.fee.modules.accrual.domain.dto.ManualEntryQueryRequest;
import org.bsq.tms.fee.modules.accrual.domain.entity.FeeAccrualManualEntry;
import org.bsq.tms.fee.modules.accrual.domain.vo.ManualEntryListVO;

/**
* @author linyinghao
* @description 针对表【fee_accrual_manual_entry(费用计提补录单头表)】的数据库操作Mapper
* @createDate 2025-11-10 10:28:48
*/
@Mapper
public interface FeeAccrualManualEntryMapper extends BaseMapper<FeeAccrualManualEntry> {

    IPage<ManualEntryListVO> selectManualEntryPage(Page<ManualEntryListVO> page,
                                                   @Param("req") ManualEntryQueryRequest req,
                                                   @Param("orderColumn") String orderColumn,
                                                   @Param("orderType") String orderType);
    @InterceptorIgnore(tenantLine = "true")
    String selectMaxEntryNo(@Param("prefix") String prefix);

    List<Long> selectManualEntryIds(@Param("req") ManualEntryQueryRequest req);

    int queryCountByCategoryCode(@Param("codeOne")String codeOne, @Param("codeTwo")String codeTwo, @Param("codeThree")String codeThree);
}
