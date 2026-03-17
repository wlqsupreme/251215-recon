package org.bsq.tms.fee.modules.accrual.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.bsq.tms.fee.modules.accrual.domain.entity.FeeAccrualSnapshot;

import java.time.LocalDate;
import java.util.List;

/**
* @author linyinghao
* @description 针对表【fee_accrual_snapshot(费用计提快照表)】的数据库操作Mapper
* @createDate 2025-11-10 10:28:48
*/
@Mapper
public interface FeeAccrualSnapshotMapper extends BaseMapper<FeeAccrualSnapshot> {

    String getLastUpdateTime();

    /**
     * 将指定 business_code 列表以外的历史快照标记为待归档
     * 用于每批处理完后，将不在当前批次的历史数据标记为待归档
     *
     * @param businessCodes   当前批次的 business_code 列表（这些不更新）
     * @param billingDate     计费日期
     * @param warehouseCode   仓库编码（可选）
     * @param archiveStatus   要设置的归档状态（1-待归档）
     * @return 更新的记录数
     */
    int updateArchiveStatusExcludingBusinessCodes(
            @Param("businessCodes") List<String> businessCodes,
            @Param("billingDate") LocalDate billingDate,
            @Param("warehouseCode") String warehouseCode,
            @Param("archiveStatus") Integer archiveStatus
    );

    /**
     * 将指定 business_code 列表的旧快照标记为待归档
     * 用于同一 business_code 存在新快照时，将旧快照标记为待归档
     *
     * @param businessCodes   business_code 列表
     * @param excludeIds      要排除的快照ID列表（当前批次新插入的ID）
     * @param archiveStatus   要设置的归档状态（1-待归档）
     * @return 更新的记录数
     */
    int updateArchiveStatusByBusinessCodesExcludingIds(
            @Param("businessCodes") List<String> businessCodes,
            @Param("excludeIds") List<Long> excludeIds,
            @Param("archiveStatus") Integer archiveStatus
    );
}




