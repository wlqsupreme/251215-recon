package org.bsq.tms.fee.modules.accrual.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import org.bsq.tms.fee.modules.accrual.domain.dto.AccrualSnapshotQueryRequest;
import org.bsq.tms.fee.modules.accrual.domain.dto.AccrualTaskContext;
import org.bsq.tms.fee.modules.accrual.domain.dto.StandardizedRecord;
import org.bsq.tms.fee.modules.accrual.domain.entity.FeeAccrualManualEntry;
import org.bsq.tms.fee.modules.accrual.domain.entity.FeeWaitingAccrualDetail;
import org.bsq.tms.fee.modules.accrual.domain.vo.AccrualDetailListVO;
import org.bsq.tms.fee.modules.accrual.domain.vo.AccrualStatisticsVO;

import java.util.Date;
import java.util.List;
import java.util.Map;

/**
 * 待计提明细表 Service
 *
 * @author tms
 * @description 针对表【fee_waiting_accrual_detail(待计提明细表)】的数据库操作Service
 */
public interface FeeWaitingAccrualDetailService extends IService<FeeWaitingAccrualDetail> {

    /**
     * 明细列表分页查询（以明细表为主，LEFT JOIN 快照表）
     *
     * @param page    分页对象
     * @param request 查询条件
     * @return 明细列表分页结果
     */
    IPage<AccrualDetailListVO> pageDetailList(Page<AccrualDetailListVO> page, AccrualSnapshotQueryRequest request);

    /**
     * 查询统计信息（不分页）
     *
     * @param request 查询条件
     * @return 统计信息
     */
    AccrualStatisticsVO getStatistics(AccrualSnapshotQueryRequest request);

    /**
     * 游标方式查询导出列表，按id升序并限制条数
     */
    List<AccrualDetailListVO> listDetailForExport(AccrualSnapshotQueryRequest request);

    /**
     * 将处理后的记录写入数据库
     *
     * @param snapshotIdToRecords 快照ID到记录的映射
     * @param context             任务上下文
     * @return 写入成功的记录数
     */
    int writeProcessedRecordsWithSnapshot(Map<Long, List<StandardizedRecord>> snapshotIdToRecords, AccrualTaskContext context);

    /**
     * 将处理后的记录写入数据库
     *
     * @param records 记录列表
     * @param context 任务上下文
     * @return 写入成功的记录数
     */
    int writeDetailResults(List<StandardizedRecord> records, AccrualTaskContext context);


    /**
     * 将处理后的记录写入数据库
     *
     * @param entry    手工录入项
     * @param now      当前时间
     * @param operator 操作人
     */
    void writeToAccrualTables(FeeAccrualManualEntry entry, Date now, String operator);

}
