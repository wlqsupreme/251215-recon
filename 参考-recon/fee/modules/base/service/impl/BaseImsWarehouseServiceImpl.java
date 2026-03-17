package org.bsq.tms.fee.modules.base.service.impl;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.bsq.tms.common.utils.BeanUtils;
import org.bsq.tms.fee.modules.base.domain.dto.BaseImsWarehouseDTO;
import org.bsq.tms.fee.modules.base.domain.entity.BaseImsWarehouse;
import org.bsq.tms.fee.modules.base.mapper.BaseImsWarehouseMapper;
import org.bsq.tms.fee.modules.base.service.IBaseImsWarehouseService;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * IMS仓库信息表 Service实现
 */
@Service
@Slf4j
public class BaseImsWarehouseServiceImpl extends ServiceImpl<BaseImsWarehouseMapper, BaseImsWarehouse>
        implements IBaseImsWarehouseService {

    @Override
    public List<BaseImsWarehouse> listActiveWarehouses() {
        LambdaQueryWrapper<BaseImsWarehouse> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(BaseImsWarehouse::getIsDeleted, 0);
        return this.list(queryWrapper);
    }

    @Override
    public List<BaseImsWarehouseDTO> queryMainByWarehouseCodes(Set<String> warehouseCodes) {
        LambdaQueryWrapper<BaseImsWarehouse> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(BaseImsWarehouse::getIsDeleted, 0).eq(BaseImsWarehouse::getIsMain, 1);
        if (CollUtil.isNotEmpty(warehouseCodes)) {
            queryWrapper.in(BaseImsWarehouse::getWarehouseCode, warehouseCodes);
        }
        return BeanUtils.getCopyList(this.list(queryWrapper), BaseImsWarehouseDTO.class);
    }

    @Override
    public Map<String, BaseImsWarehouse> batchGetLatestActiveByOverseasCodes(Set<String> overseasCodes) {
        if (CollUtil.isEmpty(overseasCodes)) {
            return new HashMap<>();
        }

        LambdaQueryWrapper<BaseImsWarehouse> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.in(BaseImsWarehouse::getOverseasWarehouseCode, overseasCodes)
                .eq(BaseImsWarehouse::getIsDeleted, 0)
                .eq(BaseImsWarehouse::getIsMain, 1)
                .orderByDesc(BaseImsWarehouse::getUpdatedTime, BaseImsWarehouse::getCreatedTime);

        List<BaseImsWarehouse> list = this.list(queryWrapper);
        Map<String, BaseImsWarehouse> result = new HashMap<>();

        for (BaseImsWarehouse item : list) {
            String code = item.getOverseasWarehouseCode();
            if (StringUtils.isBlank(code)) {
                continue;
            }
            // 取同一overseasCode的第一条（最新）
            result.putIfAbsent(code, item);
        }

        if (result.size() < overseasCodes.size()) {
            Set<String> missing = overseasCodes.stream()
                    .filter(code -> !result.containsKey(code))
                    .collect(java.util.stream.Collectors.toSet());
            if (!missing.isEmpty()) {
                log.debug("未找到对应IMS仓库映射的overseasCode: {}", missing);
            }
        }

        return result;
    }
}

