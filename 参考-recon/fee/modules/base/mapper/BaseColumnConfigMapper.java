package org.bsq.tms.fee.modules.base.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.bsq.tms.fee.modules.base.domain.entity.BaseColumnConfig;
import org.bsq.tms.fee.modules.base.domain.vo.TableHeadEntity;

import java.util.List;

/**
 * 数据列字段配置 Mapper
 */
@Mapper
public interface BaseColumnConfigMapper extends BaseMapper<BaseColumnConfig> {

    /**
     * 查询报告列头配置
     *
     * @param reportName 报告名称
     * @param list ID集合
     * @param export 导出标识
     * @return 列头信息
     */
    List<TableHeadEntity> queryAllTableHead(@Param("reportName") String reportName, @Param("list") List<Long> list,
                                            @Param("export") String export);
}


