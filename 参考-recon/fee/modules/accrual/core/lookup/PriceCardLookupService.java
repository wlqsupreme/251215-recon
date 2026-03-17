package org.bsq.tms.fee.modules.accrual.core.lookup;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.fee.common.enums.PriceCardTypeEnum;
import org.bsq.tms.fee.modules.accrual.domain.dto.CarrierInfoDTO;
import org.bsq.tms.fee.modules.base.domain.entity.BaseBestqiSupplier;
import org.bsq.tms.fee.modules.base.domain.entity.BaseWarehouse;
import org.bsq.tms.fee.modules.base.mapper.BaseBestqiSupplierMapper;
import org.bsq.tms.fee.modules.base.mapper.BaseWarehouseMapper;
import org.bsq.tms.fee.modules.pricecard.domain.entity.PriceCard;
import org.bsq.tms.fee.modules.pricecard.domain.entity.PriceCardBinding;
import org.bsq.tms.fee.modules.pricecard.mapper.PriceCardBindingMapper;
import org.bsq.tms.fee.modules.pricecard.mapper.PriceCardMapper;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Objects;

/**
 * 价卡查询服务
 * 根据仓库代码或服务商编码反向查询关联的价卡ID
 * 
 * <p>核心功能：
 * <ul>
 *   <li>根据仓库代码查询仓库价卡ID</li>
 *   <li>根据服务商编码查询TOB价卡ID</li>
 *   <li>支持缓存，避免频繁查询数据库</li>
 * </ul>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PriceCardLookupService {

    private final BaseWarehouseMapper baseWarehouseMapper;
    private final BaseBestqiSupplierMapper baseBestqiSupplierMapper;
    private final PriceCardMapper priceCardMapper;
    private final PriceCardBindingMapper priceCardBindingMapper;

    /**
     * 根据仓库代码查询仓库价卡ID
     * 
     * <p>查询逻辑：
     * <pre>
     * 1. 根据仓库代码查询仓库ID
     * 2. 根据仓库ID查询价卡绑定关系（card_type='WAREHOUSE'）
     * 3. 返回最新的有效价卡ID
     * </pre>
     *
     * @param warehouseCode 仓库代码
     * @return 价卡ID，如果未找到则返回null
     */
    public PriceCard queryWarehousePriceCardId(String warehouseCode) {
        if (!StringUtils.hasText(warehouseCode)) {
            log.warn("仓库代码为空，无法查询价卡");
            return null;
        }

        log.debug("开始查询仓库价卡: warehouseCode={}", warehouseCode);

        try {
            // 1. 查询仓库ID
            LambdaQueryWrapper<BaseWarehouse> warehouseWrapper = new LambdaQueryWrapper<>();
            warehouseWrapper.select(BaseWarehouse::getId)
                    .eq(BaseWarehouse::getIsDeleted, 0)
                    .and(w -> w.eq(BaseWarehouse::getStoreCode, warehouseCode)
                            .or()
                            .eq(BaseWarehouse::getWarehouseCode, warehouseCode))
                    .last("LIMIT 1");

            BaseWarehouse warehouse = baseWarehouseMapper.selectOne(warehouseWrapper);
            if (warehouse == null) {
                log.warn("未找到仓库: warehouseCode={}", warehouseCode);
                return null;
            }

            Long warehouseId = warehouse.getId();
            log.debug("找到仓库: warehouseId={}, warehouseCode={}", warehouseId, warehouseCode);

            // 2. 查询价卡绑定关系
            LambdaQueryWrapper<PriceCardBinding> bindingWrapper = new LambdaQueryWrapper<>();
            bindingWrapper.select(PriceCardBinding::getPriceCardId)
                    .eq(PriceCardBinding::getReferenceId, warehouseId)
                    .eq(PriceCardBinding::getCardType, PriceCardTypeEnum.WAREHOUSE.getCode())
                    .eq(PriceCardBinding::getIsDeleted, 0)
                    .orderByDesc(PriceCardBinding::getUpdatedTime)
                    .last("LIMIT 1");

            PriceCardBinding binding = priceCardBindingMapper.selectOne(bindingWrapper);
            if (binding == null) {
                log.warn("未找到仓库价卡绑定关系: warehouseCode={}, warehouseId={}", warehouseCode, warehouseId);
                return null;
            }

            Long priceCardId = binding.getPriceCardId();

            // 3. 验证价卡是否有效
            LambdaQueryWrapper<PriceCard> priceCardWrapper = new LambdaQueryWrapper<>();
            priceCardWrapper
                    .eq(PriceCard::getId, priceCardId)
                    .eq(PriceCard::getStatus, 1)  // 启用状态
                    .eq(PriceCard::getIsDeleted, 0);

            PriceCard priceCard = priceCardMapper.selectOne(priceCardWrapper);
            if (priceCard == null) {
                log.warn("价卡无效或已禁用: priceCardId={}", priceCardId);
                return null;
            }

            log.info("成功查询到仓库价卡: warehouseCode={}, priceCardId={}", warehouseCode, priceCardId);
            return priceCard;

        } catch (Exception e) {
            log.error("查询仓库价卡失败: warehouseCode={}", warehouseCode, e);
            return null;
        }
    }

    /**
     * 根据服务商编码查询TOB价卡ID
     * 
     * <p>查询逻辑：
     * <pre>
     * 1. 根据服务商编码查询服务商ID
     * 2. 根据服务商ID查询价卡绑定关系（card_type='TOB'）
     * 3. 返回最新的有效价卡ID
     * </pre>
     *
     * @param supplierCode 服务商编码
     * @return 价卡ID，如果未找到则返回null
     */
    public CarrierInfoDTO queryTobPriceCardId(String supplierCode, String supplierType) {
        if (!StringUtils.hasText(supplierCode)) {
            log.warn("服务商编码为空，无法查询价卡");
            return null;
        }

        log.debug("开始查询TOB价卡: supplierCode={}", supplierCode);

        try {
            // 1. 查询服务商ID
            CarrierInfoDTO carrierInfoDTO = null;
            Long supplierId = null;

            if (Objects.equals(supplierType, "logisticsSupplier")) {
                carrierInfoDTO = baseBestqiSupplierMapper.selectBaseBestqiSupplierIdByLogisticsSupplier(supplierCode);
            } else {
                carrierInfoDTO = baseBestqiSupplierMapper.selectBaseBestqiSupplierIdByCarrierCode(supplierCode);
            }


            if (Objects.isNull(carrierInfoDTO)) {
                log.warn("未找到服务商: supplierCode={}", supplierCode);
                return carrierInfoDTO;
            }
            log.debug("找到服务商: supplierId={}, supplierCode={}", supplierId, supplierCode);

            // 2. 查询价卡绑定关系
            LambdaQueryWrapper<PriceCardBinding> bindingWrapper = new LambdaQueryWrapper<>();
            bindingWrapper.select(PriceCardBinding::getPriceCardId)
                    .eq(PriceCardBinding::getReferenceId, carrierInfoDTO.getSupplierId())
                    .eq(PriceCardBinding::getCardType, "tob")
                    .eq(PriceCardBinding::getIsDeleted, 0)
                    .orderByDesc(PriceCardBinding::getUpdatedTime)
                    .last("LIMIT 1");

            PriceCardBinding binding = priceCardBindingMapper.selectOne(bindingWrapper);
            if (binding == null) {
                log.warn("未找到TOB价卡绑定关系: supplierCode={}, supplierId={}", supplierCode, supplierId);
                return null;
            }

            Long priceCardId = binding.getPriceCardId();

            // 3. 验证价卡是否有效
            LambdaQueryWrapper<PriceCard> priceCardWrapper = new LambdaQueryWrapper<>();
            priceCardWrapper.select(PriceCard::getId)
                    .eq(PriceCard::getId, priceCardId)
                    .eq(PriceCard::getStatus, 1)  // 启用状态
                    .eq(PriceCard::getIsDeleted, 0);

            PriceCard priceCard = priceCardMapper.selectOne(priceCardWrapper);
            if (priceCard == null) {
                log.warn("价卡无效或已禁用: priceCardId={}", priceCardId);
                return null;
            }
            carrierInfoDTO.setPriceCardId(priceCardId);
            log.info("成功查询到TOB价卡: supplierCode={}, priceCardId={}", supplierCode, priceCardId);
            return carrierInfoDTO;

        } catch (Exception e) {
            log.error("查询TOB价卡失败: supplierCode={}", supplierCode, e);
            return null;
        }
    }

    public CarrierInfoDTO queryCarrierInfoDTO(String carrier) {
        return baseBestqiSupplierMapper.selectBaseBestqiSupplierIdByCarrierCode(carrier);
    }

}
