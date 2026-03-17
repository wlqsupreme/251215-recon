package org.bsq.tms.fee.modules.accrual.service;

import com.baomidou.mybatisplus.extension.service.IService;
import org.bsq.tms.fee.modules.accrual.domain.entity.FeeAccrualManualEntryAttachment;

import java.util.List;

/**
* @author linyinghao
* @description 针对表【fee_accrual_manual_entry_attachment(费用计提补录附件表)】的数据库操作Service
* @createDate 2025-11-10 10:28:48
*/
public interface FeeAccrualManualEntryAttachmentService extends IService<FeeAccrualManualEntryAttachment> {

    List<FeeAccrualManualEntryAttachment> getListByDetailId(List<Long> detailIds);
}
