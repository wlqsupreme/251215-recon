package org.bsq.tms.fee.modules.ecang.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.bsq.tms.fee.modules.ecang.domain.entity.AllotOrderTrialDetail;

import java.util.List;

@Mapper
public interface AllotOrderTrialDetailMapper extends BaseMapper<AllotOrderTrialDetail> {

    int batchInsert(@Param("list") List<AllotOrderTrialDetail> list);

}
