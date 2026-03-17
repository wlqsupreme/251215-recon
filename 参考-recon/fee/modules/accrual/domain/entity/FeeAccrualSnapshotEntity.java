package org.bsq.tms.fee.modules.accrual.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Date;

@TableName(value ="fee_accrual_snapshot_1")
@Data
public class FeeAccrualSnapshotEntity {
    /**
     * 计提快照ID
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    private LocalDate snapshotDate;

    /**
     * 计费日期
     */
    private LocalDate billingDate;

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
     * 状态 SUCCESS/PENDING/FAILED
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
    private LocalDateTime calcTime;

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
