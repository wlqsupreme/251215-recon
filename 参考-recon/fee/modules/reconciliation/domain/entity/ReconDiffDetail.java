package org.bsq.tms.fee.modules.reconciliation.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.util.Date;

/**
 * 对账差异明细
 * @TableName recon_diff_detail
 */
@TableName(value ="recon_diff_detail")
@Data
public class ReconDiffDetail {
    /**
     * 主键
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 指向 recon_bill_view/recon_accrual_view.id
     */
    private Long reconViewId;

    /**
     * bill|accrual
     */
    private String perspective;

    /**
     * 账单宽表ID
     */
    private Long storageBillWideId;

    /**
     * 计提快照ID
     */
    private Long feeAccrualSnapshotId;

    /**
     * 计提明细ID
     */
    private Long feeAccrualDetailId;

    /**
     */
    private String diffType;

    /**
     * 账单值（统一单位）
     */
    private BigDecimal billValue;

    /**
     * 计提值（统一单位）
     */
    private BigDecimal accrualValue;

    /**
     * 单位/度量单位
     */
    private String unit;

    /**
     * 账单币种
     */
    private String billCurrency;

    /**
     * 计提币种
     */
    private String accrualCurrency;

    /**
     * 差异=账单-计提
     */
    private BigDecimal diffAmount;

    /**
     * 比例阈值快照
     */
    private BigDecimal thresholdRatio;

    /**
     * 绝对值阈值快照
     */
    private BigDecimal thresholdAbs;

    /**
     * 是否超阈
     */
    private Integer hitFlag;

    /**
     * 补充说明
     */
    private String remark;

    /**
     * 创建时间
     */
    private Date createdTime;

    /**
     * 创建人
     */
    private String createdBy;

    /**
     * 更新时间
     */
    private Date updatedTime;

    /**
     * 更新人
     */
    private String updatedBy;

    /**
     * 逻辑删除 0/1
     */
    private Integer isDeleted;

    /**
     * 打标来源：0-系统打标, 1-用户打标
     */
    private Integer tagSource;
}