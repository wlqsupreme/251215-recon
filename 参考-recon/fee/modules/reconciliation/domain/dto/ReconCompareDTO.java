package org.bsq.tms.fee.modules.reconciliation.domain.dto;

import lombok.Data;
import org.bsq.tms.common.log.annotation.ChangeField;
import org.bsq.tms.common.log.annotation.ChangeObject;

import java.io.Serial;
import java.io.Serializable;

/**
 * @description:  账单对账对比DTO - 用于操作日志记录
 * @author: Awei
 * @date: 2025/12/29
 */
@Data
@ChangeObject
public class ReconCompareDTO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ChangeField(name = "对账记录ID", primaryKey = true, order = 0)
    private Long reconBillViewId;

    @ChangeField(name = "备注", compare = true,order = 1)
    private String note;

    @ChangeField(name = "差异标记用户", compare = true,order = 2)
    private String userDiffFlagName;
}
