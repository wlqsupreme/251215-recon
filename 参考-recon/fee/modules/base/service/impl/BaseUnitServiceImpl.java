package org.bsq.tms.fee.modules.base.service.impl;

import static org.bsq.tms.fee.common.enums.BusinessLogTypeEnum.BASE_UNIT;
import static org.bsq.tms.fee.common.enums.OperateTypeEnum.*;
import static org.bsq.tms.fee.common.enums.StatusEnum.getValueByCode;

import java.util.Objects;

import org.bsq.tms.fee.common.enums.StatusEnum;
import org.bsq.tms.common.service.IOperationLogSaveService;
import org.bsq.tms.fee.modules.base.domain.dto.BaseUnitQueryParam;
import org.bsq.tms.fee.modules.base.domain.dto.BaseUnitSaveParam;
import org.bsq.tms.fee.modules.base.domain.dto.BaseUnitStatusUpdateParam;
import org.bsq.tms.fee.modules.base.domain.entity.BaseUnit;
import org.bsq.tms.fee.modules.base.mapper.BaseUnitMapper;
import org.bsq.tms.fee.modules.base.service.IBaseUnitService;
import org.bsq.tms.fee.modules.pricecard.domain.dto.BaseUnitCompareDTO;
import org.bsq.tms.fee.modules.pricecard.domain.dto.BaseUnitCompareStatusDTO;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.support.SFunction;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;

import cn.hutool.core.util.StrUtil;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;

/**
 * 基础配置-计费单位 Service实现类
 *
 * @author tms
 * @since 2025-11-10
 */
@Slf4j
@Service
public class BaseUnitServiceImpl extends ServiceImpl<BaseUnitMapper, BaseUnit> implements IBaseUnitService {

    @Resource
    private BaseUnitMapper baseUnitMapper;

    @Resource
    private IOperationLogSaveService operationLogSaveService;

    @Override
    public BaseUnit getByUnitId(Long unitId) {
        if (unitId == null) {
            return null;
        }
        return baseUnitMapper.selectById(unitId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long saveUnit(BaseUnitSaveParam param) {
        BaseUnit unit = new BaseUnit();
        BeanUtils.copyProperties(param, unit);

        // 创建/编辑
        log.info("创建/编辑计费单位,单位名称: {},单位ID: {}", param.getUnitName(), param.getUnitId());

        // 保存日志 判断创建/编辑
        if (param.getUnitId() == null) {
            this.save(unit);
            saveOperateLog(unit.getUnitId(), CREATE.getOperateType() + "单位", null, unit);
        } else {
            BaseUnit old = getByUnitId(param.getUnitId());
            if (Objects.isNull(old)) {
                throw new IllegalArgumentException("单位不存在");
            }
            this.updateById(unit);
            saveOperateLog(unit.getUnitId(), UPDATE.getOperateType() + "单位", old, unit);
        }
        log.info("计费单位创建/编辑成功,单位名称: {},单位ID: {}", unit.getUnitName(), unit.getUnitId());
        return unit.getUnitId();
    }

    @Override
    public boolean checkUnitNameExists(String unitName, Long unitId) {
        if (unitName == null || unitName.trim().isEmpty()) {
            return false;
        }

        LambdaQueryWrapper<BaseUnit> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(BaseUnit::getUnitName, unitName);

        // 编辑时排除自己
        if (unitId != null) {
            queryWrapper.ne(BaseUnit::getUnitId, unitId);
        }

        long count = baseUnitMapper.selectCount(queryWrapper);
        return count > 0;
    }

    @Override
    public IPage<BaseUnit> queryList(BaseUnitQueryParam param) {
        log.info("查询计费单位列表 - 页码: {}, 每页: {}, 状态: {}, 单位名称: {}", param.getPageNo(), param.getPageSize(),
            param.getStatus(), param.getUnitName());

        Page<BaseUnit> page = new Page<>(param.getPageNo(), param.getPageSize());

        LambdaQueryWrapper<BaseUnit> wrapper = new LambdaQueryWrapper<>();

        // 单位名称精确匹配
        if (StrUtil.isNotBlank(param.getUnitName())) {
            wrapper.eq(BaseUnit::getUnitName, param.getUnitName());
        }

        // 状态筛选（-1表示全部，不传状态条件）
        if (param.getStatus() != null && param.getStatus() != -1) {
            wrapper.eq(BaseUnit::getStatus, param.getStatus());
        }

        // 排序
        if ("asc".equalsIgnoreCase(param.getOrder())) {
            wrapper.orderByAsc(getColumnByField(param.getColumn()));
        } else {
            wrapper.orderByDesc(getColumnByField(param.getColumn()));
        }

        IPage<BaseUnit> result = baseUnitMapper.selectPage(page, wrapper);
        log.info("查询计费单位列表成功 - 总数: {}, 当前页记录数: {}", result.getTotal(), result.getRecords().size());

        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateStatus(BaseUnitStatusUpdateParam param) {
        log.info("更新计费单位状态，单位ID: {}, 状态: {}", param.getUnitId(), param.getStatus());

        // 校验单位是否存在
        BaseUnit existUnit = this.getById(param.getUnitId());
        if (Objects.isNull(existUnit)) {
            log.error("单位不存在,ID: {}", param.getUnitId());
            throw new IllegalArgumentException("单位不存在");
        }
        String operateType =
            param.getStatus().equals(StatusEnum.ENABLED.getCode()) ? ENABLE.getOperateType() : DISABLE.getOperateType();
        // 旧数据
        BaseUnitCompareStatusDTO beforeDTO = new BaseUnitCompareStatusDTO();
        beforeDTO.setId(existUnit.getUnitId());
        beforeDTO.setStatus(getValueByCode(existUnit.getStatus()));

        // 新数据
        BaseUnit unit = new BaseUnit();
        unit.setUnitId(param.getUnitId());
        unit.setStatus(param.getStatus());
        // 新数据
        BaseUnitCompareStatusDTO nowDTO = new BaseUnitCompareStatusDTO();
        nowDTO.setId(unit.getUnitId());
        nowDTO.setStatus(getValueByCode(unit.getStatus()));

        // 更新状态
        this.updateById(unit);

        // 保存操作日志
        operationLogSaveService.saveOperationLog(BASE_UNIT.getDescription(), unit.getUnitId(), operateType, beforeDTO,
            nowDTO);
        log.info("计费单位状态更新成功，单位ID: {}, 状态: {}", param.getUnitId(), param.getStatus());
    }

    /**
     * 根据字段名获取对应的列
     */
    private SFunction<BaseUnit, ?> getColumnByField(String field) {
        if (StrUtil.isBlank(field)) {
            return BaseUnit::getUnitId;
        }
        return switch (field) {
            case "unitName" -> BaseUnit::getUnitName;
            case "unitType" -> BaseUnit::getUnitType;
            case "status" -> BaseUnit::getStatus;
            case "createdTime" -> BaseUnit::getCreatedTime;
            case "updatedTime" -> BaseUnit::getUpdatedTime;
            default -> BaseUnit::getUnitId;
        };
    }

    private void saveOperateLog(Long id, String operationType, BaseUnit before, BaseUnit now) {
        BaseUnitCompareDTO beforeDTO = null;
        if (before != null) {
            beforeDTO = new BaseUnitCompareDTO();
            BeanUtils.copyProperties(before, beforeDTO);
        }
        BaseUnitCompareDTO nowDTO = new BaseUnitCompareDTO();
        BeanUtils.copyProperties(now, nowDTO);

        // 保存操作日志
        operationLogSaveService.saveOperationLog(BASE_UNIT.getDescription(), id, operationType, beforeDTO, nowDTO);
    }
}
