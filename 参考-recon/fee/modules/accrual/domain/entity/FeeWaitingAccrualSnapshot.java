package org.bsq.tms.fee.modules.accrual.domain.entity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Date;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import lombok.Data;

/**
 * 待计提数据宽表主表
 * @TableName fee_waiting_accrual_snapshot
 */
@TableName(value ="fee_waiting_accrual_snapshot")
@Data
public class FeeWaitingAccrualSnapshot {
    /**
     * 计提快照ID
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 来源表ID
     */
    private Long sourceId;

    /**
     * 计费日期
     */
    private Date billingDate;

    /**
     * 业务单号
     */
    private String businessCode;

    /**
     * 任务ID
     */
    private String taskId;

    /**
     * 业务类型
     */
    private String businessType;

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
     * 状态 PENDING/FAILED
     */
    private String status;
    /**
     * 币种
     */
    private String currency;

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
     * 异常标记 0正常 1异常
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
}
