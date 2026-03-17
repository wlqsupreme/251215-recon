package org.bsq.tms.fee.modules.base.service;

import java.util.List;
import java.util.Set;

import org.bsq.tms.fee.modules.base.domain.dto.BaseTransportModeQueryParam;
import org.bsq.tms.fee.modules.base.domain.dto.BaseTransportModeSaveParam;
import org.bsq.tms.fee.modules.base.domain.dto.BaseTransportModeStatusUpdateParam;
import org.bsq.tms.fee.modules.base.domain.entity.BaseTransportMode;
import org.bsq.tms.fee.modules.base.domain.vo.TransportModeVO;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;

/**
 * 基础配置-运输方式 Service接口
 *
 * @author tms
 * @since 2025-11-10
 */
public interface IBaseTransportModeService extends IService<BaseTransportMode> {

    /**
     * 根据ID查询运输方式
     *
     * @param transportId 运输方式ID
     * @return 运输方式信息
     */
    BaseTransportMode getByTransportId(Long transportId);

    /**
     * 保存运输方式（创建或编辑）
     *
     * @param param 运输方式保存参数
     * @return 运输方式ID
     */
    Long saveTransportMode(BaseTransportModeSaveParam param);

    /**
     * 校验运输方式名称是否已存在
     *
     * @param transportName 运输方式名称
     * @param transportId 运输方式ID（编辑时排除自己）
     * @return true-已存在，false-不存在
     */
    boolean checkTransportNameExists(String transportName, Long transportId);

    /**
     * 校验运输方式编码是否已存在
     *
     * @param transportCode 运输方式编码
     * @param transportId 运输方式ID（编辑时排除自己）
     * @return true-已存在，false-不存在
     */
    boolean checkTransportCodeExists(String transportCode, Long transportId);

    /**
     * 分页查询运输方式列表
     *
     * @param param 查询参数
     * @return 分页结果
     */
    IPage<TransportModeVO> queryList(BaseTransportModeQueryParam param);

    /**
     * 更新运输方式状态
     *
     * @param param 状态更新参数
     */
    void updateStatus(BaseTransportModeStatusUpdateParam param);

    /**
     * 根据运输方式编码查询运输方式
     * 
     * @param transportCode
     * @return
     */
    BaseTransportMode getByTransportCode(String transportCode);

    /**
     * 根据运输方式编码查询运输方式
     * 
     * @param transportMethods
     * @return
     */
    List<BaseTransportMode> getByTransportModeCodes(Set<String> transportMethods);
}
