package org.bsq.tms.fee.modules.accrual.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import org.bsq.tms.fee.modules.accrual.domain.dto.ManualEntryExportRequest;
import org.bsq.tms.fee.modules.accrual.domain.dto.ManualEntryImportRequest;
import org.bsq.tms.fee.modules.accrual.domain.dto.ManualEntryInvalidRequest;
import org.bsq.tms.fee.modules.accrual.domain.dto.ManualEntryParticipateRequest;
import org.bsq.tms.fee.modules.accrual.domain.dto.ManualEntryQueryRequest;
import org.bsq.tms.fee.modules.accrual.domain.dto.ManualEntryReaccrualRequest;
import org.bsq.tms.fee.modules.accrual.domain.dto.ManualEntrySaveRequest;
import org.bsq.tms.fee.modules.accrual.domain.vo.ManualEntryDetailVO;
import org.bsq.tms.fee.modules.accrual.domain.vo.ManualEntryListVO;
import org.bsq.tms.fee.modules.accrual.domain.vo.ManualEntryBizInfoVO;

import java.time.LocalDate;
import java.util.List;

public interface FeeAccrualManualEntryAppService {

    /**
     * 生成补录单编号
     */
    String generateEntryNo(LocalDate billingDate);


    /**
     * 分页查询补录单
     */
    IPage<ManualEntryListVO> pageManualEntries(ManualEntryQueryRequest request);

    /**
     * 新建补录单
     */
    Long createManualEntry(ManualEntrySaveRequest request);

    /**
     * 编辑补录单
     */
    void updateManualEntry(ManualEntrySaveRequest request);

    /**
     * 查询补录单详情
     */
    ManualEntryDetailVO queryDetail(Long entryId);

    /**
     * 补录单参与计提
     */
    void participateAccrual(ManualEntryParticipateRequest request);

    /**
     * 失效补录单
     */
    void invalidManualEntry(ManualEntryInvalidRequest request);

    /**
     * 提交导入任务
     */
    Long submitImportTask(ManualEntryImportRequest request);

    /**
     * 提交导出任务
     */
    Long submitExportTask(ManualEntryExportRequest request);

    /**
     * 重新计提
     */
    void reaccrual(ManualEntryReaccrualRequest request);

    /**
     * 根据系统业务单号查询业务信息
     * @param businessCode 系统业务单号
     * @return 业务信息列表
     */
    ManualEntryBizInfoVO queryBizInfo(String businessCode);
}

