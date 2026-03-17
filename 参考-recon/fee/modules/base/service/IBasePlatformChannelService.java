package org.bsq.tms.fee.modules.base.service;

import java.util.List;
import java.util.Set;

import org.bsq.tms.fee.modules.base.domain.entity.BasePlatformChannel;

import com.baomidou.mybatisplus.extension.service.IService;

/**
 * 渠道平台关系表 Service 接口
 *
 * @author tms
 * @since 2025-11-19
 */
public interface IBasePlatformChannelService extends IService<BasePlatformChannel> {

    /**
     * 根据渠道代码列表查询渠道信息
     * 
     * @param channelCodes 渠道代码集合
     * @return 渠道信息列表
     */
    List<BasePlatformChannel> getByChannelCodes(Set<String> channelCodes);

    /**
     * 根据渠道代码查询渠道信息
     *
     * @param channelCode 渠道代码
     * @return 渠道信息
     */
    BasePlatformChannel getByChannelCode(String channelCode);
}
