package org.bsq.tms.fee.modules.base.service.impl;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import org.bsq.tms.fee.common.enums.YesNoEnum;
import org.bsq.tms.fee.modules.base.domain.dto.BaseColumnConfigQueryRequest;
import org.bsq.tms.fee.modules.base.domain.entity.BaseColumnConfig;
import org.bsq.tms.fee.modules.base.domain.vo.TableHeadEntity;
import org.bsq.tms.fee.modules.base.mapper.BaseColumnConfigMapper;
import org.bsq.tms.fee.modules.base.service.IBaseColumnConfigService;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;

import cn.hutool.core.collection.CollUtil;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;

/**
 * 数据列字段配置 Service 实现
 */
@Slf4j
@Service
@Primary
public class BaseColumnConfigServiceImpl extends ServiceImpl<BaseColumnConfigMapper, BaseColumnConfig>
    implements IBaseColumnConfigService {

    @Resource
    private BaseColumnConfigMapper baseColumnConfigMapper;

    @Override
    public List<TableHeadEntity> queryAllTableHead(BaseColumnConfigQueryRequest request) {
        log.info("查询报告列头，reportName: {}, ids: {}, export: {}", request.getReportName(), request.getList(),
            request.getExport());
        return baseColumnConfigMapper.queryAllTableHead(request.getReportName(), request.getList(),
            request.getExport());
    }

    @Override
    public List<String> getExportColumnList(List<TableHeadEntity> thList, List<String> columnList, boolean isDetail) {
        List<String> exportColumnList = CollUtil.isEmpty(columnList) ? new ArrayList<>() : new ArrayList<>(columnList);
        // 为空,默认导出未隐藏的列
        if (CollUtil.isEmpty(exportColumnList)) {
            exportColumnList = thList.stream().filter(th -> YesNoEnum.NO.getCode().equals(th.getHidden()))
                .map(TableHeadEntity::getColName).collect(Collectors.toList());
        } else {
            // 隐藏列不支持导出,移除
            exportColumnList.removeAll(thList.stream().filter(th -> YesNoEnum.YES.getCode().equals(th.getHidden()))
                .map(TableHeadEntity::getColName).toList());
        }

        return exportColumnList;
    }
}
