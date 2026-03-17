package org.bsq.tms.fee.modules.base.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;

/**
 * 动态列表头实体
 */
@Data
@Schema(description = "动态列表头实体")
public class TableHeadEntity implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "主键ID")
    private Long id;

    @Schema(description = "字段名")
    private String colName;

    @Schema(description = "字段中文名")
    private String colNameCn;

    @Schema(description = "一级表头")
    private String firstHeader;

    @Schema(description = "字段排序")
    private Integer colOrder;

    @Schema(description = "报告名")
    private String reportName;

    @Schema(description = "汇总标识")
    private Integer summaryFlag;

    @Schema(description = "汇总计算公式")
    private String summaryFormula;

    @Schema(description = "展示备注")
    private String helpMessage;

    @Schema(description = "固定列标识")
    private String fixed;

    @Schema(description = "是否排序字段")
    private Integer sorted;

    @Schema(description = "是否显示，1是，0否")
    private Integer hidden;

    @Schema(description = "特殊取值字段")
    private String specialColumn;

    @Schema(description = "对齐方式")
    private String align;

    @Schema(description = "是否百分比展示")
    private Integer isPercentage;

    @Schema(description = "默认展示配置")
    private Integer defaultDisplay;

    @Schema(description = "分析图表字段标识")
    private Integer mapFlag;

    @Schema(description = "饼图字段标识")
    private Integer pieChartFlag;
}


