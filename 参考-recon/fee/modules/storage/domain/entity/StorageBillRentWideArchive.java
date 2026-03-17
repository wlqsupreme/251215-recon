package org.bsq.tms.fee.modules.storage.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.util.Date;

/**
 * 仓租归档表
 *
 * @TableName storage_bill_rent_wide_archive
 */
@TableName(value = "storage_bill_rent_wide_archive")
@Data
public class StorageBillRentWideArchive {
    /**
     * 主键ID
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 原始记录ID（来自storage_bill_rent_wide）
     */
    private Long originalId;

    /**
     * 归档批次ID（UUID）
     */
    private String archiveBatchId;

    /**
     * 业务主键
     */
    private String businessKey;

    /**
     * 归档原因：DUPLICATE_BATCH/MANUAL
     */
    private String archiveReason;

    /**
     * 归档时间
     */
    private Date archiveTime;

    /**
     * 归档状态：0-正常, 1-待归档, 2-已归档
     */
    private Integer archiveStatus;

    /**
     * 业务月份 (格式: YYYY-MM), 关键查询字段
     */
    private String month;

    /**
     * 计费日期
     */
    private Date billingDate;

    /**
     * 服务商名称
     */
    private String vendorName;


    /**
     * 服务商名称
     */
    private String vendorCode;

    /**
     * Sheet名称描述
     */
    private String sheetName;

    /**
     * 发票号
     */
    private String invoiceNo;

    /**
     * 国家代码
     */
    private String countryCode;

    /**
     * 仓库名称
     */
    private String warehouseName;

    /**
     * 入库单号
     */
    private String inboundOrderNo;

    /**
     * 库存类型
     */
    private String inventoryType;

    /**
     * 海外仓SKU
     */
    private String overseasSku;

    /**
     * 数量
     */
    private Integer quantity;

    /**
     * 库龄(天)
     */
    private Long storageAgeDays;

    /**
     * 长(cm)
     */
    private BigDecimal lengthCm;

    /**
     * 宽(cm)
     */
    private BigDecimal widthCm;

    /**
     * 高(cm)
     */
    private BigDecimal heightCm;

    /**
     * 尺寸CM(文本描述)
     */
    private String dimensionsCmText;

    /**
     * 单个体积(立方米)
     */
    private BigDecimal singleVolumeM3;

    /**
     * 合计体积(立方米)
     */
    private BigDecimal totalVolumeM3;

    /**
     * 合计体积(立方厘米)
     */
    private BigDecimal totalVolumeCm3;

    /**
     * 仓租费用
     */
    private BigDecimal storageRentFee;

    /**
     * 币种
     */
    private String currency;

    /**
     * 导入记录id
     */
    private Long recordId;

    /**
     * Excel原始行号（用于保持导入顺序）
     */
    private Integer excelRowNumber;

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
     * 数据来源, api 或者 excel
     */
    private String dataSource;

}