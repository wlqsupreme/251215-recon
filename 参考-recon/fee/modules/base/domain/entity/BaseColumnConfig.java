package org.bsq.tms.fee.modules.base.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 数据列字段配置表
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("base_column_config")
@Schema(description = "数据列字段配置")
public class BaseColumnConfig implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 自增主键
     */
    @TableId(type = IdType.AUTO)
    @Schema(description = "自增主键")
    private Long id;

    /**
     * 字段名
     */
    @Schema(description = "字段名")
    private String colName;

    /**
     * 字段中文名
     */
    @Schema(description = "字段中文名")
    private String colNameCn;

    /**
     * 一级表头（父级表头），用于Excel二级表头展示
     */
    @Schema(description = "一级表头")
    private String firstHeader;

    /**
     * 字段排序
     */
    @Schema(description = "字段排序")
    private Integer colOrder;

    /**
     * 报告名
     */
    @Schema(description = "报告名")
    private String reportName;

    /**
     * 汇总标识
     */
    @Schema(description = "汇总标识")
    private Integer summaryFlag;

    /**
     * 汇总计算公式
     */
    @Schema(description = "汇总计算公式")
    private String summaryFormula;

    /**
     * 对齐方式
     */
    @Schema(description = "前端展示对齐方式")
    private String align;

    /**
     * 是否映射为分析图表字段
     */
    @Schema(description = "是否作为分析图表字段")
    private Integer mapFlag;

    /**
     * 是否作为饼图字段
     */
    @Schema(description = "是否作为饼图字段")
    private Integer pieChartFlag;

    /**
     * 特殊取值字段
     */
    @Schema(description = "特殊取值字段")
    private String specialColumn;

    /**
     * 是否显示（1是，0否）
     */
    @Schema(description = "是否显示（1是，0否）")
    private Integer hidden;

    /**
     * 前端展示备注
     */
    @Schema(description = "前端展示备注")
    private String helpMessage;

    /**
     * 前端固定字段
     */
    @Schema(description = "前端固定字段")
    private String fixedColumn;

    /**
     * 是否排序字段
     */
    @Schema(description = "是否排序字段")
    private Integer sorted;

    /**
     * 是否百分比展示
     */
    @Schema(description = "是否百分比展示")
    private Integer isPercentage;

    /**
     * 默认展示配置
     */
    @Schema(description = "默认展示配置")
    private Integer defaultDisplay;

    /**
     * 更新人
     */
    @Schema(description = "更新人")
    private String updatedBy;

    /**
     * 更新时间
     */
    @Schema(description = "更新时间")
    private LocalDateTime updatedTime;

    /**
     * 创建人
     */
    @Schema(description = "创建人")
    private String createdBy;

    /**
     * 创建时间
     */
    @Schema(description = "创建时间")
    private LocalDateTime createdTime;
}


