package org.bsq.tms.fee.modules.accrual.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.util.Date;
import lombok.Data;

/**
 * 费用分类树（业务/财务多级分类）
 * @TableName fee_accrual_fee_mapping_category
 */
@TableName(value ="fee_accrual_fee_mapping_category")
@Data
public class FeeAccrualFeeMappingCategory {
    /**
     * 分类ID
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 父级分类ID
     */
    private Long parentId;

    /**
     * 分类层级 1~4
     */
    private Integer categoryLevel;

    /**
     * 分类编码
     */
    private String categoryCode;

    /**
     * 分类名称
     */
    private String categoryName;

    /**
     * 层级路径 code1/code2/...
     */
    private String categoryPath;

    /**
     * 分类类型 BIZ/FINANCE
     */
    private String categoryType;

    /**
     * 排序
     */
    private Integer sortOrder;

    /**
     * 启用状态 0禁用 1启用
     */
    private Integer status;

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
     * 删除标志
     */
    private Integer isDeleted;

    /**
     * 修改时间
     */
    private Date updatedTime;
}