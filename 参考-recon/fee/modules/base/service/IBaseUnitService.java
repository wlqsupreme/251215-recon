package org.bsq.tms.fee.modules.base.service;

import org.bsq.tms.fee.modules.base.domain.dto.BaseUnitQueryParam;
import org.bsq.tms.fee.modules.base.domain.dto.BaseUnitSaveParam;
import org.bsq.tms.fee.modules.base.domain.dto.BaseUnitStatusUpdateParam;
import org.bsq.tms.fee.modules.base.domain.entity.BaseUnit;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;

/**
 * 基础配置-计费单位 Service接口
 *
 * @author tms
 * @since 2025-11-10
 */
public interface IBaseUnitService extends IService<BaseUnit> {

    /**
     * 根据ID查询单位
     *
     * @param unitId 单位ID
     * @return 单位信息
     */
    BaseUnit getByUnitId(Long unitId);

    /**
     * 保存计费单位（创建或编辑）
     *
     * @param param 计费单位保存参数
     * @return 单位ID
     */
    Long saveUnit(BaseUnitSaveParam param);

    /**
     * 校验单位名称是否已存在
     *
     * @param unitName 单位名称
     * @param unitId 单位ID（编辑时排除自己）
     * @return true-已存在，false-不存在
     */
    boolean checkUnitNameExists(String unitName, Long unitId);

    /**
     * 分页查询计费单位列表
     *
     * @param param 查询参数
     * @return 分页结果
     */
    IPage<BaseUnit> queryList(BaseUnitQueryParam param);

    /**
     * 更新计费单位状态
     *
     * @param param 状态更新参数
     */
    void updateStatus(BaseUnitStatusUpdateParam param);

}
