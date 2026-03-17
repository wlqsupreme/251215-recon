package org.bsq.tms.fee.modules.accrual.domain.entity;

import com.baomidou.mybatisplus.annotation.*;

import java.math.BigDecimal;
import java.util.Date;
import lombok.Data;

/**
 * 费用计提补录单头表
 * @TableName fee_accrual_manual_entry
 */
@TableName(value ="fee_accrual_manual_entry")
@Data
public class FeeAccrualManualEntry {
    /**
     * 补录单ID
     */
    @TableId(type = IdType.AUTO)
    private Long entryId;

    /**
     * 补录单号 BLyyyyMMddXXXX
     */
    private String entryNo;

    /**
     * 计费日期
     */
    private Date billingDate;

    /**
     * 所属月份 YYYY-MM
     */
    private String accrualMonth;

    /**
     * 仓库代码
     */
    private String warehouseCode;

    /**
     * 国家
     */
    private String country;

    /**
     * 币种
     */
    private String currency;

    /**
     * 销售渠道
     */
    private String channel;

    /**
     * 店铺编码
     */
    @TableField(value = "store_code", updateStrategy = FieldStrategy.ALWAYS)
    private String storeCode;

    /**
     * 一级业务类型
     */
    @TableField(value = "biz_type_level1", updateStrategy = FieldStrategy.ALWAYS)
    private String bizTypeLevel1;

    /**
     * 二级业务类型
     */
    @TableField(value = "biz_type_level2", updateStrategy = FieldStrategy.ALWAYS)
    private String bizTypeLevel2;

    /**
     * 三级业务类型
     */
    @TableField(value = "biz_type_level3", updateStrategy = FieldStrategy.ALWAYS)
    private String bizTypeLevel3;

    /**
     * 系统出库号
     */
    private String systemOutboundNo;

    /**
     * 海外仓单号
     */
    private String overseasOrderNo;

    /**
     * 平台订单号
     */
    private String platformOrderNo;

    /**
     * isa号
     */
    private String isa;

    /**
     * 业务单号/备注
     */
    private String bizDocNo;

    /**
     * 单据合计金额
     */
    private BigDecimal totalAmount;

    /**
     * 是否存在附件
     */
    private Integer attachmentFlag;

    /**
     * 是否已参与计提 1-是 0-否
     */
    private Integer accrualFlag;

    /**
     * 参与计提时间
     */
    private Date accrualTime;

    /**
     * 是否已失效 0 正常 1 失效
     */
    private Integer invalidFlag;

    /**
     * 失效时间
     */
    private Date invalidTime;

    /**
     * 失效操作人
     */
    private String invalidBy;

    /**
     * 最新失败摘要
     */
    private String lastErrorMessage;

    /**
     * 备注
     */
    private String remark;

    /**
     * 最近导入批次号
     */
    private String lastImportBatch;

    /**
     * 创建人
     */
    private String createdBy;

    /**
     * 创建时间
     */
    private Date createdTime;

    /**
     * 修改人
     */
    private String updatedBy;

    /**
     * 修改时间
     */
    private Date updatedTime;
}