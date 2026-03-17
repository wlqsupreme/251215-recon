package org.bsq.tms.fee.modules.accrual.service;

import com.baomidou.mybatisplus.extension.service.IService;
import org.bsq.tms.fee.modules.accrual.domain.dto.AccrualTaskContext;
import org.bsq.tms.fee.modules.accrual.domain.dto.StandardizedRecord;
import org.bsq.tms.fee.modules.accrual.domain.entity.FeeWaitingAccrualSnapshot;

import java.util.List;
import java.util.Map;

/**
 * 待计提数据宽表主表 Service
 *
 * @author tms
 * @description 针对表【fee_waiting_accrual_snapshot(待计提数据宽表主表)】的数据库操作Service
 */
public interface FeeWaitingAccrualSnapshotService extends IService<FeeWaitingAccrualSnapshot> {


    Map<Long, List<StandardizedRecord>> saveSnapshots(List<StandardizedRecord> processedRecords, AccrualTaskContext context);

}
