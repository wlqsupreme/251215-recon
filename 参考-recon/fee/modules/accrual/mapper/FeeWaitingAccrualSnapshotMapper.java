package org.bsq.tms.fee.modules.accrual.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.bsq.tms.fee.modules.accrual.domain.entity.FeeWaitingAccrualSnapshot;

import java.util.List;

/**
 * 待计提数据宽表主表 Mapper
 * @author tms
 * @description 针对表【fee_waiting_accrual_snapshot(待计提数据宽表主表)】的数据库操作Mapper
 */
@Mapper
public interface FeeWaitingAccrualSnapshotMapper extends BaseMapper<FeeWaitingAccrualSnapshot> {
    /**
     * 将指定 business_code 列表的旧快照标记为待归档
     * 用于同一 business_code 存在新快照时，将旧快照标记为待归档
     *
     * @param businessCodes   business_code 列表
     * @param excludeIds      要排除的快照ID列表（当前批次新插入的ID）
     * @param archiveStatus   要设置的归档状态（1-待归档）
     * @return 更新的记录数
     */
    int updateWaitingArchiveStatusByBusinessCodesExcludingIds(
            @Param("businessCodes") List<String> businessCodes,
            @Param("excludeIds") List<Long> excludeIds,
            @Param("archiveStatus") Integer archiveStatus
    );

}
