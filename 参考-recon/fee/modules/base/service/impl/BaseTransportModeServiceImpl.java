package org.bsq.tms.fee.modules.base.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.bsq.tms.common.service.IOperationLogSaveService;
import org.bsq.tms.fee.common.enums.StatusEnum;
import org.bsq.tms.fee.modules.base.domain.dto.BaseTransportModeQueryParam;
import org.bsq.tms.fee.modules.base.domain.dto.BaseTransportModeSaveParam;
import org.bsq.tms.fee.modules.base.domain.dto.BaseTransportModeStatusUpdateParam;
import org.bsq.tms.fee.modules.base.domain.entity.BaseTransportMode;
import org.bsq.tms.fee.modules.base.domain.vo.TransportModeVO;
import org.bsq.tms.fee.modules.base.mapper.BaseTransportModeMapper;
import org.bsq.tms.fee.modules.base.service.IBaseTransportModeService;
import org.bsq.tms.fee.modules.pricecard.domain.dto.BaseTransportModeCompareDTO;
import org.bsq.tms.fee.modules.pricecard.domain.dto.BaseTransportModeCompareStatusDTO;
import org.jeecg.bestqi.dict.DictHandler;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

import static org.bsq.tms.fee.common.enums.BusinessLogTypeEnum.BASE_TRANSPORT_MODE;
import static org.bsq.tms.fee.common.enums.OperateTypeEnum.*;
import static org.bsq.tms.fee.common.enums.StatusEnum.getValueByCode;

/**
 * 基础配置-运输方式 Service实现类
 *
 * @author tms
 * @since 2025-11-10
 */
@Slf4j
@Service
public class BaseTransportModeServiceImpl extends ServiceImpl<BaseTransportModeMapper, BaseTransportMode>
    implements IBaseTransportModeService {

    @Resource
    private BaseTransportModeMapper baseTransportModeMapper;
    @Resource
    private IOperationLogSaveService operationLogSaveService;
    @Resource
    private DictHandler dictHandler;
    private static final String PRICE_CARD_TOB_DELIVERY_METHOD = "price_card_tob_delivery_method";
    private static final String PRICE_CARD_DELIVERY_METHOD = "price_card_delivery_method";
    private static final String SELF_DELIVERY = "self_delivery";

    @Override
    public BaseTransportMode getByTransportId(Long transportId) {
        if (transportId == null) {
            return null;
        }
        return baseTransportModeMapper.selectById(transportId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long saveTransportMode(BaseTransportModeSaveParam param) {
        BaseTransportMode transportMode = new BaseTransportMode();
        BeanUtils.copyProperties(param, transportMode);

        // 创建/编辑
        log.info("创建/编辑运输方式,运输方式名称: {},运输方式ID: {}", param.getTransportName(), param.getTransportId());

        // 保存日志 判断创建/编辑
        if (param.getTransportId() == null) {
            this.save(transportMode);
            saveOperateLog(transportMode.getTransportId(), CREATE.getOperateType() + "运输方式", null, transportMode);
        } else {
            BaseTransportMode old = getByTransportId(param.getTransportId());
            if (Objects.isNull(old)) {
                throw new IllegalArgumentException("运输方式不存在");
            }
            this.updateById(transportMode);
            saveOperateLog(transportMode.getTransportId(), UPDATE.getOperateType() + "运输方式", old, transportMode);
        }
        log.info("运输方式创建/编辑成功,运输方式名称: {},运输方式ID: {}", transportMode.getTransportName(), transportMode.getTransportId());
        return transportMode.getTransportId();
    }

    @Override
    public boolean checkTransportNameExists(String transportName, Long transportId) {
        if (StringUtils.isBlank(transportName)) {
            return false;
        }

        LambdaQueryWrapper<BaseTransportMode> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(BaseTransportMode::getTransportName, transportName);

        // 编辑时排除自己
        if (transportId != null) {
            queryWrapper.ne(BaseTransportMode::getTransportId, transportId);
        }

        long count = baseTransportModeMapper.selectCount(queryWrapper);
        return count > 0;
    }

    @Override
    public boolean checkTransportCodeExists(String transportCode, Long transportId) {
        if (StringUtils.isBlank(transportCode)) {
            return false;
        }

        LambdaQueryWrapper<BaseTransportMode> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(BaseTransportMode::getTransportCode, transportCode);

        // 编辑时排除自己
        if (transportId != null) {
            queryWrapper.ne(BaseTransportMode::getTransportId, transportId);
        }

        long count = baseTransportModeMapper.selectCount(queryWrapper);
        return count > 0;
    }

    @Override
    public IPage<TransportModeVO> queryList(BaseTransportModeQueryParam param) {
        log.info("查询运输方式列表 - 页码: {}, 每页: {}, 状态: {}, 运输方式名称: {}, 归属大类: {}", param.getPageNo(), param.getPageSize(),
            param.getStatus(), param.getTransportName(), param.getTransportCategory());

        Page<BaseTransportMode> page = new Page<>(param.getPageNo(), param.getPageSize());

        LambdaQueryWrapper<BaseTransportMode> wrapper = new LambdaQueryWrapper<>();

        // 运输方式名称精确匹配
        if (StrUtil.isNotBlank(param.getTransportName())) {
            wrapper.eq(BaseTransportMode::getTransportName, param.getTransportName());
        }

        // 归属大类筛选
        if (StrUtil.isNotBlank(param.getTransportCategory())) {
            wrapper.eq(BaseTransportMode::getTransportCategory, param.getTransportCategory());
        }

        // 状态筛选
        if (param.getStatus() != null) {
            wrapper.eq(BaseTransportMode::getStatus, param.getStatus());
        }

        // 排序
        if ("asc".equalsIgnoreCase(param.getOrder())) {
            wrapper.orderByAsc(getColumnByField(param.getColumn()));
        } else {
            wrapper.orderByDesc(getColumnByField(param.getColumn()));
        }

        IPage<BaseTransportMode> result = baseTransportModeMapper.selectPage(page, wrapper);
        log.info("查询运输方式列表成功 - 总数: {}, 当前页记录数: {}", result.getTotal(), result.getRecords().size());

        // 使用 Spring 的 BeanUtils 进行转换
        return page.convert(entity -> {
            TransportModeVO vo = new TransportModeVO();
            BeanUtils.copyProperties(entity, vo);
            return vo;
        });
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateStatus(BaseTransportModeStatusUpdateParam param) {
        log.info("更新运输方式状态，运输方式ID: {}, 状态: {}", param.getTransportId(), param.getStatus());

        // 校验运输方式是否存在
        BaseTransportMode existTransportMode = this.getById(param.getTransportId());
        if (Objects.isNull(existTransportMode)) {
            log.error("运输方式不存在,ID: {}", param.getTransportId());
            throw new IllegalArgumentException("运输方式不存在");
        }

        String operateType =
            param.getStatus().equals(StatusEnum.ENABLED.getCode()) ? ENABLE.getOperateType() : DISABLE.getOperateType();

        // 旧数据
        BaseTransportModeCompareStatusDTO beforeDTO = new BaseTransportModeCompareStatusDTO();
        beforeDTO.setId(existTransportMode.getTransportId());
        beforeDTO.setStatus(getValueByCode(existTransportMode.getStatus()));

        // 使用LambdaUpdateWrapper只更新status字段
        LambdaUpdateWrapper<BaseTransportMode> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(BaseTransportMode::getTransportId, param.getTransportId()).set(BaseTransportMode::getStatus,
            param.getStatus());

        // 执行更新
        this.update(updateWrapper);

        // 新数据
        BaseTransportModeCompareStatusDTO nowDTO = new BaseTransportModeCompareStatusDTO();
        nowDTO.setId(param.getTransportId());
        nowDTO.setStatus(getValueByCode(param.getStatus()));

        // 保存操作日志
        operationLogSaveService.saveOperationLog(BASE_TRANSPORT_MODE.getCode(), param.getTransportId(), operateType,
            beforeDTO, nowDTO);
        log.info("运输方式状态更新成功，运输方式ID: {}, 状态: {}", param.getTransportId(), param.getStatus());
    }

    @Override
    public BaseTransportMode getByTransportCode(String transportCode) {
        return baseTransportModeMapper.selectOne(
            new LambdaQueryWrapper<BaseTransportMode>().eq(BaseTransportMode::getTransportCode, transportCode)
                .eq(BaseTransportMode::getStatus, StatusEnum.ENABLED.getCode()));
    }

    @Override
    public List<BaseTransportMode> getByTransportModeCodes(Set<String> transportMethods) {
        return baseTransportModeMapper.selectList(
            new LambdaQueryWrapper<BaseTransportMode>().in(BaseTransportMode::getTransportCode, transportMethods)
                .eq(BaseTransportMode::getStatus, StatusEnum.ENABLED.getCode()));
    }

    /**
     * 根据字段名获取对应的列
     */
    private com.baomidou.mybatisplus.core.toolkit.support.SFunction<BaseTransportMode, ?>
        getColumnByField(String field) {
        if (StrUtil.isBlank(field)) {
            return BaseTransportMode::getTransportId;
        }
        return switch (field) {
            case "transportName" -> BaseTransportMode::getTransportName;
            case "transportCategory" -> BaseTransportMode::getTransportCategory;
            case "transportCode" -> BaseTransportMode::getTransportCode;
            case "status" -> BaseTransportMode::getStatus;
            case "createdTime" -> BaseTransportMode::getCreatedTime;
            case "updatedTime" -> BaseTransportMode::getUpdatedTime;
            default -> BaseTransportMode::getTransportId;
        };
    }

    private void saveOperateLog(Long id, String operationType, BaseTransportMode before, BaseTransportMode now) {

        Map<String, Map<String, String>> dictTextMap = dictHandler.
                queryDictCodeToItemValueToTextByCodeList(Lists.newArrayList(PRICE_CARD_TOB_DELIVERY_METHOD, PRICE_CARD_DELIVERY_METHOD, SELF_DELIVERY));
        log.info("从字段表获取到的数据:{}", dictTextMap);
        Map<String, String> transportModeMap = new HashMap<>();
        Map<String, String> selfDeliveryMap = new HashMap<>();
        if (CollUtil.isNotEmpty(dictTextMap) && dictTextMap.containsKey(PRICE_CARD_TOB_DELIVERY_METHOD)
                && dictTextMap.containsKey(PRICE_CARD_DELIVERY_METHOD) && dictTextMap.containsKey(SELF_DELIVERY)) {
            transportModeMap.putAll(dictTextMap.get(PRICE_CARD_TOB_DELIVERY_METHOD));
            transportModeMap.putAll(dictTextMap.get(PRICE_CARD_DELIVERY_METHOD));
            selfDeliveryMap = dictTextMap.get(SELF_DELIVERY);
        }
        // 旧数据
        BaseTransportModeCompareDTO beforeDTO = null;
        if (before != null) {
            beforeDTO = new BaseTransportModeCompareDTO();
            BeanUtils.copyProperties(before, beforeDTO);

            beforeDTO.setTransportCategory(transportModeMap.get(String.valueOf(before.getTransportCategory())));
            beforeDTO.setSelfDelivery(selfDeliveryMap.get(String.valueOf(before.getSelfDelivery())));
        }
        // 新数据
        BaseTransportModeCompareDTO nowDTO = new BaseTransportModeCompareDTO();
        BeanUtils.copyProperties(now, nowDTO);
        nowDTO.setTransportCategory(transportModeMap.get(String.valueOf(now.getTransportCategory())));
        nowDTO.setSelfDelivery(selfDeliveryMap.get(String.valueOf(now.getSelfDelivery())));

        // 保存操作日志
        operationLogSaveService.saveOperationLog(BASE_TRANSPORT_MODE.getCode(), id, operationType, beforeDTO, nowDTO);

    }
}
