package org.bsq.tms.fee.modules.accrual.domain.dto;

import java.math.BigDecimal;
import java.util.Date;

import org.bsq.tms.common.log.annotation.ChangeField;
import org.bsq.tms.common.log.annotation.ChangeObject;

import lombok.Data;

/**
 * 对比DTO
 * 
 * @author tms
 * @since 2025-11-12
 */
@Data
@ChangeObject
public class AccrualSnapshotCompareDTO {

    @ChangeField(name = "计提ID", primaryKey = true, order = 0)
    private Long accrualId;

    @ChangeField(name = "计费日期", order = 1)
    private Date billingDate;

    @ChangeField(name = "仓库代码", order = 2)
    private String warehouseCode;

    @ChangeField(name = "一级业务类型", order = 3)
    private String bizTypeLevel1;

    @ChangeField(name = "二级业务类型", order = 4)
    private String bizTypeLevel2;

    @ChangeField(name = "三级业务类型", order = 5)
    private String bizTypeLevel3;

    @ChangeField(name = "总金额", order = 6)
    private BigDecimal totalAmount;

    @ChangeField(name = "币种", order = 7)
    private String currency;

    @ChangeField(name = "状态", order = 8)
    private String status;

    @ChangeField(name = "规则版本号", order = 9)
    private String ruleVersion;

    @ChangeField(name = "来源类型", order = 10)
    private String sourceType;

    @ChangeField(name = "完成时间", order = 11)
    private Date calcTime;

    @ChangeField(name = "备注信息", order = 12)
    private String remark;

}
