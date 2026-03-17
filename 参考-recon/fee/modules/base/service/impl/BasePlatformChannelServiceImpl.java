package org.bsq.tms.fee.modules.base.service.impl;

import java.util.List;
import java.util.Set;

import cn.hutool.core.collection.CollUtil;
import org.bsq.tms.fee.modules.base.domain.entity.BasePlatformChannel;
import org.bsq.tms.fee.modules.base.mapper.BasePlatformChannelMapper;
import org.bsq.tms.fee.modules.base.service.IBasePlatformChannelService;
import org.springframework.stereotype.Service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;

import lombok.RequiredArgsConstructor;

/**
 * 渠道平台关系表 Service 实现类
 *
 * @author tms
 * @since 2025-11-19
 */
@Service
@RequiredArgsConstructor
public class BasePlatformChannelServiceImpl extends ServiceImpl<BasePlatformChannelMapper, BasePlatformChannel>
    implements IBasePlatformChannelService {

    @Override
    public List<BasePlatformChannel> getByChannelCodes(Set<String> channelCodes) {
        return baseMapper.selectList(new LambdaQueryWrapper<BasePlatformChannel>()
                .in(CollUtil.isNotEmpty(channelCodes), BasePlatformChannel::getChannelCode, channelCodes)
            .orderByDesc(BasePlatformChannel::getId));
    }

    @Override
    public BasePlatformChannel getByChannelCode(String channelCode) {

        return baseMapper.selectOne(new LambdaQueryWrapper<BasePlatformChannel>()
            .eq(BasePlatformChannel::getChannelCode, channelCode).last("LIMIT 1"));
    }
}
