package org.bsq.tms.fee.modules.accrual.domain.dto;

import lombok.Data;
import org.bsq.tms.common.log.annotation.ChangeField;
import org.bsq.tms.common.log.annotation.ChangeObject;

import java.math.BigDecimal;

/**
 * 费用补录单明细对比DTO（用于操作日志）
 * 参照 TobPriceCardItemExportCompareDTO 结构
 * 
 * @author tms
 * @since 2025-11-25
 */
@Data
@ChangeObject(value = "补录单明细", asTableRow = true)
public class ManualEntryItemCompareDTO {

    @ChangeField(name = "补录单ID", primaryKey = true, order = 1)
    private Long entryId;

    @ChangeField(name = "补录单号", compare = true, order = 2)
    private String entryNo;

    @ChangeField(name = "计费日期", compare = true, order = 3)
    private String billingDate;

    @ChangeField(name = "仓库代码", compare = true, order = 4)
    private String warehouseCode;

    @ChangeField(name = "国家", compare = true, order = 5)
    private String country;

    @ChangeField(name = "销售渠道", compare = true, order = 6)
    private String channel;

    @ChangeField(name = "店铺编码", compare = true, order = 7)
    private String storeCode;

    @ChangeField(name = "币种", compare = true, order = 8)
    private String currency;

    @ChangeField(name = "系统出库号", compare = true, order = 9)
    private String systemOutboundNo;

    @ChangeField(name = "平台订单号", compare = true, order = 10)
    private String platformOrderNo;

    @ChangeField(name = "海外仓单号", compare = true, order = 11)
    private String overseasOrderNo;

    @ChangeField(name = "一级业务类型", compare = true, order = 12)
    private String bizTypeLevel1;

    @ChangeField(name = "二级业务类型", compare = true, order = 13)
    private String bizTypeLevel2;

    @ChangeField(name = "三级业务类型", compare = true, order = 14)
    private String bizTypeLevel3;

    @ChangeField(name = "单据合计金额", compare = true, order = 15)
    private BigDecimal totalAmount;

    @ChangeField(name = "明细行数", compare = true, order = 16)
    private Integer detailCount;

    @ChangeField(name = "所属月份", compare = true, order = 17)
    private String accrualMonth;

    @ChangeField(name = "业务单号/备注", compare = true, order = 18)
    private String bizDocNo;
}
