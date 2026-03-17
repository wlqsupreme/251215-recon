package org.bsq.tms.fee.modules.accrual.domain.entity;

import java.math.BigDecimal;
import java.util.Date;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import lombok.Data;

/**
 * 费用计提快照表
 * @TableName fee_accrual_snapshot
 */
@TableName(value ="fee_accrual_snapshot")
@Data
public class FeeAccrualSnapshot {
    /**
     * 计提快照ID
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 计提任务ID
     */
    private String taskId;

    /**
     * 单据号
     */
    private String businessCode;

    /**
     * 计费日期
     */
    private Date billingDate;

    /**
     * 仓库编码
     */
    private String warehouseCode;

    /**
     * 一级业务类型
     */
    private String bizTypeLevel1;

    /**
     * 二级业务类型
     */
    private String bizTypeLevel2;

    /**
     * 三级业务类型
     */
    private String bizTypeLevel3;

    /**
     * 计提总金额
     */
    private BigDecimal totalAmount;

    /**
     * 币种
     */
    private String currency;

    /**
     * 状态 SUCCESS
     */
    private String status;

    /**
     * 价卡或规则版本号
     */
    private String ruleVersion;

    /**
     * 来源类型 IMS/RENT/MANUAL
     */
    private String sourceType;

    /**
     * 完成时间
     */
    private Date calcTime;

    /**
     * 异常标记（0正常，1异常）
     */
    private Integer issueFlag;

    /**
     * 异常类型
     */
    private String issueType;

    /**
     * 备注
     */
    private String remark;

    /**
     * 归档状态：0-正常, 1-待归档, 2-已归档
     */
    private Integer archiveStatus;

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


    /**
     * 是否已对账 0-否 1-是
     */
    private Integer reconciledFlag;

    /**
     * 对账完成时间
     */
    private Date reconciledTime;
}