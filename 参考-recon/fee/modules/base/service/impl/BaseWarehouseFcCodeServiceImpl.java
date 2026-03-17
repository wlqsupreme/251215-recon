package org.bsq.tms.fee.modules.base.service.impl;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.bsq.tms.fee.modules.base.domain.entity.BaseWarehouseFcCode;
import org.bsq.tms.fee.modules.base.mapper.BaseWarehouseFcCodeMapper;
import org.bsq.tms.fee.modules.base.service.IBaseWarehouseFcCodeService;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 仓库FC Code服务实现类
 */
@Service
@Slf4j
public class BaseWarehouseFcCodeServiceImpl extends ServiceImpl<BaseWarehouseFcCodeMapper, BaseWarehouseFcCode>
        implements IBaseWarehouseFcCodeService {

    @Override
    public String getWarehouseCodeByFcCode(String fcCode) {
        if (fcCode == null || fcCode.trim().isEmpty()) {
            return null;
        }

        BaseWarehouseFcCode entity = lambdaQuery()
                .eq(BaseWarehouseFcCode::getFcCode, fcCode)
                .eq(BaseWarehouseFcCode::getIsDeleted, 0)
                .last("LIMIT 1")
                .one();

        if (entity != null) {
            return entity.getWarehouseCode();
        }

        log.warn("未找到FC Code对应的仓库代码: {}", fcCode);
        return null;
    }

    @Override
    public Map<String, String> batchGetWarehouseCodeByFcCodes(Set<String> fcCodes) {
        if (CollUtil.isEmpty(fcCodes)) {
            return new HashMap<>();
        }

        // 批量查询
        List<BaseWarehouseFcCode> list = lambdaQuery()
                .in(BaseWarehouseFcCode::getFcCode, fcCodes)
                .eq(BaseWarehouseFcCode::getIsDeleted, 0)
                .list();

        // 转换为Map: fcCode -> warehouseCode
        // 过滤掉 fcCode 或 warehouseCode 为 null 的记录，避免 NPE
        Map<String, String> resultMap = list.stream()
                .filter(item -> item.getFcCode() != null && item.getWarehouseCode() != null)
                .collect(Collectors.toMap(
                        BaseWarehouseFcCode::getFcCode,
                        BaseWarehouseFcCode::getWarehouseCode,
                        (v1, v2) -> v1  // 如果有重复的fcCode，取第一个
                ));

        // 记录未找到的FC Code
        Set<String> notFoundFcCodes = fcCodes.stream()
                .filter(fcCode -> !resultMap.containsKey(fcCode))
                .collect(Collectors.toSet());

        if (!notFoundFcCodes.isEmpty()) {
            log.warn("以下FC Code未找到对应的仓库代码: {}", notFoundFcCodes);
        }

        log.debug("批量查询FC Code成功，查询数量: {}, 找到数量: {}", fcCodes.size(), resultMap.size());

        return resultMap;
    }

    @Override
    public Set<String> batchCheckFcCodesExist(Set<String> fcCodes) {
        if (CollUtil.isEmpty(fcCodes)) {
            return new java.util.HashSet<>();
        }

        // 批量查询存在的FC Code
        List<BaseWarehouseFcCode> list = lambdaQuery()
                .in(BaseWarehouseFcCode::getFcCode, fcCodes)
                .eq(BaseWarehouseFcCode::getIsDeleted, 0)
                .select(BaseWarehouseFcCode::getFcCode)  // 只查询FC Code字段，提高性能
                .list();

        // 提取存在的FC Code集合
        Set<String> existingFcCodes = list.stream()
                .map(BaseWarehouseFcCode::getFcCode)
                .filter(StringUtils::isNotBlank)
                .collect(Collectors.toSet());

        // 记录未找到的FC Code
        Set<String> notFoundFcCodes = fcCodes.stream()
                .filter(fcCode -> !existingFcCodes.contains(fcCode))
                .collect(Collectors.toSet());

        if (!notFoundFcCodes.isEmpty()) {
            log.warn("以下FC Code不存在: {}", notFoundFcCodes);
        }

        log.debug("批量检查FC Code存在性完成，查询数量: {}, 存在数量: {}", fcCodes.size(), existingFcCodes.size());

        return existingFcCodes;
    }

    @Override
    public String getFcCodeByWarehouseCode(String warehouseCode) {
        if (warehouseCode == null || warehouseCode.trim().isEmpty()) {
            return null;
        }

        BaseWarehouseFcCode entity = lambdaQuery()
                .eq(BaseWarehouseFcCode::getWarehouseCode, warehouseCode)
                .eq(BaseWarehouseFcCode::getIsDeleted, 0)
                .last("LIMIT 1")
                .one();

        if (entity != null) {
            return entity.getFcCode();
        }

        log.warn("未找到仓库代码对应的FC Code: {}", warehouseCode);
        return null;
    }

    @Override
    public Map<String, String> batchGetFcCodeByWarehouseCodes(Set<String> warehouseCodes) {
        if (CollUtil.isEmpty(warehouseCodes)) {
            return new HashMap<>();
        }

        // 批量查询
        List<BaseWarehouseFcCode> list = lambdaQuery()
                .in(BaseWarehouseFcCode::getWarehouseCode, warehouseCodes)
                .eq(BaseWarehouseFcCode::getIsDeleted, 0)
                .list();

        // 转换为Map: warehouseCode -> fcCode
        // 过滤掉 warehouseCode 或 fcCode 为 null 的记录，避免 NPE
        Map<String, String> resultMap = list.stream()
                .filter(item -> item.getWarehouseCode() != null && item.getFcCode() != null)
                .collect(Collectors.toMap(
                        BaseWarehouseFcCode::getWarehouseCode,
                        BaseWarehouseFcCode::getFcCode,
                        (v1, v2) -> v1  // 如果有重复的warehouseCode，取第一个
                ));

        // 记录未找到的仓库代码
        Set<String> notFoundWarehouseCodes = warehouseCodes.stream()
                .filter(warehouseCode -> !resultMap.containsKey(warehouseCode))
                .collect(Collectors.toSet());

        if (!notFoundWarehouseCodes.isEmpty()) {
            log.warn("以下仓库代码未找到对应的FC Code: {}", notFoundWarehouseCodes);
        }

        log.debug("批量查询仓库FC Code成功，查询数量: {}, 找到数量: {}", warehouseCodes.size(), resultMap.size());

        return resultMap;
    }

    @Override
    public BaseWarehouseFcCode getAddressByWarehouseCode(String warehouseCode) {
        if (warehouseCode == null || warehouseCode.trim().isEmpty()) {
            return null;
        }

        BaseWarehouseFcCode entity = lambdaQuery()
                .eq(BaseWarehouseFcCode::getFcCode, warehouseCode)
                .eq(BaseWarehouseFcCode::getIsDeleted, 0)
                .last("LIMIT 1")
                .one();

        if (entity == null) {
            log.warn("未找到仓库代码对应的地址信息: {}", warehouseCode);
        }

        return entity;
    }

    @Override
    public BaseWarehouseFcCode getAddressByFcCode(String fcCode) {
        if (fcCode == null || fcCode.trim().isEmpty()) {
            return null;
        }

        BaseWarehouseFcCode entity = lambdaQuery()
                .eq(BaseWarehouseFcCode::getFcCode, fcCode)
                .eq(BaseWarehouseFcCode::getIsDeleted, 0)
                .last("LIMIT 1")
                .one();

        if (entity == null) {
            log.warn("未找到FC Code对应的地址信息: {}", fcCode);
        }

        return entity;
    }
}

