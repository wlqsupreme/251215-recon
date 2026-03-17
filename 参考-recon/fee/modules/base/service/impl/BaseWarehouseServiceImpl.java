package org.bsq.tms.fee.modules.base.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.fee.modules.base.domain.entity.BaseWarehouse;
import org.bsq.tms.fee.modules.base.mapper.BaseWarehouseMapper;
import org.bsq.tms.fee.modules.base.service.IBaseWarehouseService;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 仓库Service实现类
 *
 * @author tms
 * @since 2024-10-09
 */
@Slf4j
@Service
@Primary
public class BaseWarehouseServiceImpl extends ServiceImpl<BaseWarehouseMapper, BaseWarehouse> implements IBaseWarehouseService {

    @Resource
    private BaseWarehouseMapper baseWarehouseMapper;


    @Override
    public List<String> getActiveWarehouseCodes() {
        LambdaQueryWrapper<BaseWarehouse> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(BaseWarehouse::getWarehouseStatus, 1);
        return baseWarehouseMapper.selectList(queryWrapper).stream().map(BaseWarehouse::getStoreCode).filter(StrUtil::isNotBlank).collect(Collectors.toList());
    }

    @Override
    public BaseWarehouse getByWarehouseCode(String warehouseCode) {
        List<BaseWarehouse> baseWarehouses = baseWarehouseMapper.queryWarehouseList(warehouseCode);
        return baseWarehouses.size() > 0 ? baseWarehouses.get(0) : null;
    }


}

