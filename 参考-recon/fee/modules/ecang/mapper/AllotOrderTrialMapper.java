package org.bsq.tms.fee.modules.ecang.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.bsq.tms.fee.modules.ecang.domain.entity.AllotOrderTrial;

import java.util.List;

@Mapper
public interface AllotOrderTrialMapper extends BaseMapper<AllotOrderTrial> {
    /**
     * 批量插入试算结果
     *
     * @param calculationList 试算结果列表
     * @return 插入成功的记录数
     */
    int batchInsert(List<AllotOrderTrial> list);
}
