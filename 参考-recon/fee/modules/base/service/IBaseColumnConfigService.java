package org.bsq.tms.fee.modules.base.service;

import java.util.List;

import org.bsq.tms.fee.modules.base.domain.dto.BaseColumnConfigQueryRequest;
import org.bsq.tms.fee.modules.base.domain.entity.BaseColumnConfig;
import org.bsq.tms.fee.modules.base.domain.vo.TableHeadEntity;

import com.baomidou.mybatisplus.extension.service.IService;

/**
 * 数据列字段配置 Service 接口
 */
public interface IBaseColumnConfigService extends IService<BaseColumnConfig> {

    /**
     * 查询列头配置
     *
     * @param request 查询参数
     * @return 列头列表
     */
    List<TableHeadEntity> queryAllTableHead(BaseColumnConfigQueryRequest request);

    /**
     * 获取导出的字段
     *
     * @param thList 报表配置的所有字段
     * @param columnList 用户前端勾选的导出字段
     * @param isDetail 是否明细导出
     * @return
     */
    List<String> getExportColumnList(List<TableHeadEntity> thList, List<String> columnList, boolean isDetail);
}
