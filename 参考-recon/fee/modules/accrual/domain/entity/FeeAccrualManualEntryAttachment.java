package org.bsq.tms.fee.modules.accrual.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.util.Date;
import lombok.Data;

/**
 * 费用计提补录附件表
 * @TableName fee_accrual_manual_entry_attachment
 */
@TableName(value ="fee_accrual_manual_entry_attachment")
@Data
public class FeeAccrualManualEntryAttachment {
    /**
     * 附件ID
     */
    @TableId(type = IdType.AUTO)
    private Long fileId;

    /**
     * 关联明细ID
     */
    private Long detailId;

    /**
     * 文件名
     */
    private String fileName;

    /**
     * 文件地址
     */
    private String fileUrl;

    /**
     * 文件类型
     */
    private String fileType;

    /**
     * 文件大小(Byte)
     */
    private Long fileSize;

    /**
     * 上传人
     */
    private String createdBy;

    /**
     * 上传时间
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