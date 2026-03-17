package org.bsq.tms.fee.common.feign;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.bsq.tms.base.feign.supplier.api.BaseSupplierFeignClient;
import org.bsq.tms.base.feign.supplier.api.dto.BaseSupplierApiDTO;
import org.springframework.stereotype.Service;

/**
 * 服务商 Feign 查询公共服务
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class BaseSupplierFeignService {

    private final BaseSupplierFeignClient baseSupplierFeignClient;

    public List<BaseSupplierApiDTO> listByNames(List<String> spNames) {
        if (CollUtil.isEmpty(spNames)) {
            return Collections.emptyList();
        }
        try {
            List<BaseSupplierApiDTO> result = baseSupplierFeignClient.listByNames(spNames);
            return result != null ? result : Collections.emptyList();
        } catch (Exception e) {
            log.error("调用tms-base服务商名称查询接口失败, 请求: {}", spNames, e);
            return Collections.emptyList();
        }
    }

    /**
     * 根据服务商编码批量查询服务商信息
     * 对应 tms-base 提供的 /api/supplier/listByCodes 接口
     */
    public List<BaseSupplierApiDTO> listByCodes(List<String> spCodes) {
        if (CollUtil.isEmpty(spCodes)) {
            return Collections.emptyList();
        }
        try {
            List<BaseSupplierApiDTO> result = baseSupplierFeignClient.listByCodes(spCodes);
            return result != null ? result : Collections.emptyList();
        } catch (Exception e) {
            log.error("调用tms-base服务商编码查询接口失败, 请求: {}", spCodes, e);
            return Collections.emptyList();
        }
    }

}

