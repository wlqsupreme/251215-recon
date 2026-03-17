package org.bsq.tms.fee.modules.ecang.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.fee.modules.ecang.domain.entity.EcChannelWarehouseBind;
import org.bsq.tms.fee.modules.ecang.mapper.EcChannelWarehouseBindMapper;
import org.bsq.tms.fee.modules.ecang.service.IEcChannelWarehouseBindService;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.Collections;
import java.util.List;

/**
 * 易仓仓库渠道映射 服务实现类
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class EcChannelWarehouseBindServiceImpl 
        extends ServiceImpl<EcChannelWarehouseBindMapper, EcChannelWarehouseBind> 
        implements IEcChannelWarehouseBindService {

    private final EcChannelWarehouseBindMapper bindMapper;

    @Override
    public List<String> getEcChannelsByWarehouseCode(String warehouseCode, String carrier) {
        if (!StringUtils.hasText(warehouseCode)) {
            log.warn("仓库代码为空，无法查询易仓渠道");
            return Collections.emptyList();
        }

        List<String> ecChannels = bindMapper.selectEcChannelsByWarehouseCode(warehouseCode, carrier);
        log.debug("根据仓库代码查询易仓渠道: warehouseCode={}, channelCount={}", 
                warehouseCode, ecChannels != null ? ecChannels.size() : 0);
        
        return ecChannels != null ? ecChannels : Collections.emptyList();
    }

    @Override
    public List<EcChannelWarehouseBind> getBindsByWarehouseCode(String warehouseCode) {
        if (!StringUtils.hasText(warehouseCode)) {
            log.warn("仓库代码为空，无法查询渠道绑定");
            return Collections.emptyList();
        }

        List<EcChannelWarehouseBind> binds = baseMapper.selectByWarehouseCode(warehouseCode);
        log.debug("根据仓库代码查询渠道绑定: warehouseCode={}, bindCount={}", 
                warehouseCode, binds != null ? binds.size() : 0);
        
        return binds != null ? binds : Collections.emptyList();
    }
}

