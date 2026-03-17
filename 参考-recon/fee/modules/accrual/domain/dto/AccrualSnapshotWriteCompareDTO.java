package org.bsq.tms.fee.modules.accrual.domain.dto;

import lombok.Data;
import org.bsq.tms.common.log.annotation.ChangeField;
import org.bsq.tms.common.log.annotation.ChangeObject;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * 计提快照写入对比DTO - 用于补录数据写入计提表的操作日志记录
 *
 * @author tms
 * @since 2025-11-25
 */
@Data
@ChangeObject
public class AccrualSnapshotWriteCompareDTO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ChangeField(name = "计提快照ID", primaryKey = true, order = 0)
    private Long accrualId;

    @ChangeField(name = "一级业务类型", compare = true, order = 3)
    private String bizTypeLevel1;

    @ChangeField(name = "二级业务类型", compare = true, order = 4)
    private String bizTypeLevel2;

    @ChangeField(name = "三级业务类型", compare = true, order = 5)
    private String bizTypeLevel3;

    @ChangeField(name = "总金额", compare = true, order = 6)
    private BigDecimal totalAmount;

    @ChangeField(name = "币种", compare = true, order = 7)
    private String currency;

    @ChangeField(name = "状态", compare = true, order = 8)
    private String status;

    @ChangeField(name = "完成时间", compare = true, order = 10)
    private String calcTime;

    @ChangeField(name = "备注", compare = true, order = 12)
    private String remark;

    @ChangeField(name = "计提明细", compare = true, renderAsTable = true, order = 27)
    private List<DetailItemDTO> items;

    @Data
    @ChangeObject
    public static class DetailItemDTO {
        @ChangeField(name = "明细ID", primaryKey = true, order = 0)
        private Long detailId;

        @ChangeField(name = "来源类型", compare = true, order = 2)
        private String sourceType;

        @ChangeField(name = "源业务单号", compare = true, order = 3)
        private String sourceDocNo;

        @ChangeField(name = "计费日期", compare = true, order = 5)
        private String billingDate;

        @ChangeField(name = "国家", compare = true, order = 6)
        private String country;

        @ChangeField(name = "仓库代码", compare = true, order = 7)
        private String warehouseCode;

        @ChangeField(name = "仓库名称", compare = true, order = 8)
        private String warehouseName;

        @ChangeField(name = "店铺", compare = true, order = 9)
        private String shop;

        @ChangeField(name = "销售渠道", compare = true, order = 10)
        private String channel;

        @ChangeField(name = "一级业务类型", compare = true, order = 11)
        private String bizTypeLevel1;

        @ChangeField(name = "二级业务类型", compare = true, order = 12)
        private String bizTypeLevel2;

        @ChangeField(name = "三级业务类型", compare = true, order = 13)
        private String bizTypeLevel3;

        @ChangeField(name = "系统出库单号", compare = true, order = 14)
        private String systemOutboundNo;

        @ChangeField(name = "海外仓订单号", compare = true, order = 15)
        private String overseasOrderNo;

        @ChangeField(name = "平台订单号", compare = true, order = 16)
        private String platformOrderNo;

        @ChangeField(name = "海外仓SKU", compare = true, order = 17)
        private String overseasSku;

        @ChangeField(name = "ITEM", compare = true, order = 18)
        private String itemCode;

        @ChangeField(name = "Model", compare = true, order = 19)
        private String model;

        @ChangeField(name = "一级费用类型", compare = true, order = 20)
        private String feeTypeLevel1;

        @ChangeField(name = "二级费用类型", compare = true, order = 21)
        private String feeTypeLevel2;

        @ChangeField(name = "三级费用类型", compare = true, order = 22)
        private String feeTypeLevel3;

        @ChangeField(name = "计提数量", compare = true, order = 23)
        private Integer quantity;

        @ChangeField(name = "费用单价", compare = true, order = 24)
        private BigDecimal unitPrice;

        @ChangeField(name = "费用金额", compare = true, order = 25)
        private BigDecimal amount;

        @ChangeField(name = "体积", compare = true, order = 26)
        private BigDecimal volumeCbm;

        @ChangeField(name = "重量", compare = true, order = 27)
        private BigDecimal weightKg;

        @ChangeField(name = "币种", compare = true, order = 28)
        private String currency;
    }

}
