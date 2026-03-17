package org.bsq.tms.fee.modules.storage.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.util.Date;
import lombok.Data;

/**
 * 仓租/账单导入记录
 * @TableName storage_bill_import_record
 */
@TableName(value ="storage_bill_import_record")
@Data
public class StorageBillImportRecord {
    /**
     * 主键
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * common_task_info.id
     */
    private Long taskId;

    /**
     * 导入类型：BILL/RENT
     */
    private String importType;

    /**
     * 服务商编码
     */
    private String vendorCode;

    /**
     * 服务商名称
     */
    private String vendorName;

    /**
     * 发票号
     */
    private String invoiceNo;

    /**
     * 国家代码
     */
    private String countryCode;

    /**
     * 导入起始日期
     */
    private Date startDate;

    /**
     * 导入结束日期
     */
    private Date endDate;

    /**
     * 导入年月（日期格式，存储年月第一天）
     */
    private Date importYearMonth;

    /**
     * 状态：VALID/INVALID/DELETED
     */
    private String status;

    /**
     * 处理状态：PENDING/PROCESSING/SUCCESS/FAILED
     */
    private String processStatus;

    /**
     * 异常描述列表(JSON数组)
     */
    private Object exceptionSummary;

    /**
     * 上传文件名
     */
    private String fileName;

    /**
     * 扩展信息
     */
    private Object extJson;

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
     * 逻辑删除标识：0-正常 1-删除
     */
    private Integer isDeleted;
}