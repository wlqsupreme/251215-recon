package org.bsq.tms.fee.modules.accrual.domain.dto;

import lombok.Data;
import org.bsq.tms.common.log.annotation.ChangeField;
import org.bsq.tms.common.log.annotation.ChangeObject;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * 费用补录单对比DTO - 用于操作日志记录
 *
 * @author tms
 * @since 2025-11-25
 */
@Data
@ChangeObject
public class ManualEntryCompareDTO implements Serializable {

    @Serial
    private static final long serialVersionUID = 7811443922338726907L;
    @ChangeField(name = "补录单ID", primaryKey = true, order = 0)
    private Long entryId;

    @ChangeField(name = "计费日期", compare = true, order = 2)
    private String billingDate;

    @ChangeField(name = "所属年月", compare = true, order = 3)
    private String accrualMonth;

    @ChangeField(name = "仓库", compare = true, order = 5)
    private String warehouse;

    @ChangeField(name = "国家", compare = true, order = 6)
    private String country;

    @ChangeField(name = "币种", compare = true, order = 7)
    private String currency;

    @ChangeField(name = "销售渠道", compare = true, order = 8)
    private String channel;

    @ChangeField(name = "店铺", compare = true, order = 10)
    private String shop;

    @ChangeField(name = "业务类型列表", compare = true, order = 17)
    private String bizTypeList;

    @ChangeField(name = "系统出库号", compare = true, order = 18)
    private String systemOutboundNo;

    @ChangeField(name = "海外仓单号", compare = true, order = 19)
    private String overseasOrderNo;

    @ChangeField(name = "平台订单号", compare = true, order = 20)
    private String platformOrderNo;

    @ChangeField(name = "补录单明细", compare = true, renderAsTable = true, order = 27)
    private List<DetailItemDTO> items;

    @Data
    @ChangeObject
    public static class DetailItemDTO {
        @ChangeField(name = "补录单明细ID", primaryKey = true, order = 0)
        private Long detailId;

        @ChangeField(name = "海外SKU", compare = true, order = 1)
        private String overseasSku;

        @ChangeField(name = "ITEM", compare = true, order = 2)
        private String itemCode;

        @ChangeField(name = "Model", compare = true, order = 3)
        private String model;

        @ChangeField(name = "一级费用类型", compare = true, order = 4)
        private String feeTypeLevel1;

        @ChangeField(name = "二级费用类型", compare = true, order = 5)
        private String feeTypeLevel2;

        @ChangeField(name = "最小费用项", compare = true, order = 6)
        private String feeTypeLevel3;

        @ChangeField(name = "计费数量", compare = true, order = 7)
        private BigDecimal quantity;

        @ChangeField(name = "计费单位", compare = true, order = 8)
        private String unit;

        @ChangeField(name = "费用单价", compare = true, order = 9)
        private BigDecimal unitPrice;

        @ChangeField(name = "费用总价", compare = true, order = 10)
        private BigDecimal amount;

        @ChangeField(name = "备注", compare = true, order = 13)
        private String remark;

        @ChangeField(name = "附件列表", compare = true, renderAsTable = true, order = 14)
        private List<AttachmentItemDTO> attachments;

    }

    @ChangeObject
    @Data
    public static class AttachmentItemDTO {
        @ChangeField(name = "附件ID", primaryKey = true, order = 0)
        private Long attachmentId;

        @ChangeField(name = "附件", compare = true, htmlTag = "a-link", linkTextField = "fileName", order = 1)
        private String fileUrl;

        @ChangeField(name = "文件名", htmlTag = "a-text", order = 2)
        private String fileName;

    }
}
