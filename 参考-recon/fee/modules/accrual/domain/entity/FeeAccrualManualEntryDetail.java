package org.bsq.tms.fee.modules.accrual.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.math.BigDecimal;
import java.util.Date;
import lombok.Data;

/**
 * 费用计提补录明细表
 * @TableName fee_accrual_manual_entry_detail
 */
@TableName(value ="fee_accrual_manual_entry_detail")
@Data
public class FeeAccrualManualEntryDetail {
    /**
     * 补录明细ID
     */
    @TableId(type = IdType.AUTO)
    private Long detailId;

    /**
     * 关联补录单ID
     */
    private Long entryId;

    /**
     * 行号，从1开始
     */
    private Integer lineNo;

    /**
     * 海外仓SKU
     */
    private String overseasSku;

    /**
     * ITEM
     */
    private String itemCode;

    /**
     * 型号
     */
    private String model;

    /**
     * 一级费用类型
     */
    private String feeTypeLevel1;

    /**
     * 二级费用类型
     */
    private String feeTypeLevel2;

    /**
     * 最小费用项
     */
    private String feeTypeLevel3;

    /**
     * 计费数量
     */
    private BigDecimal quantity;

    /**
     * 计费单位
     */
    private String unit;

    /**
     * 费用单价
     */
    private BigDecimal unitPrice;

    /**
     * 费用金额
     */
    private BigDecimal amount;

    /**
     * 重量(kg)
     */
    private BigDecimal weightKg;

    /**
     * 体积(m3)
     */
    private BigDecimal volumeCbm;

    /**
     * 长度(cm)
     */
    private BigDecimal lengthCm;

    /**
     * 宽度(cm)
     */
    private BigDecimal widthCm;

    /**
     * 高度(cm)
     */
    private BigDecimal heightCm;

    /**
     * 是否存在附件
     */
    private Integer attachmentFlag;

    /**
     * 是否已计提 1-是 0-否
     */
    private Integer accrualFlag;

    /**
     * 计提时间
     */
    private Date accrualTime;

    /**
     * 对应费用计提明细ID
     */
    private Long accrualDetailId;

    /**
     * 失败原因
     */
    private String errorMessage;

    /**
     * 备注
     */
    private String remark;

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