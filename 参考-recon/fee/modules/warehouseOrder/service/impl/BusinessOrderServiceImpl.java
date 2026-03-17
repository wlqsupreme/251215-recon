package org.bsq.tms.fee.modules.warehouseOrder.service.impl;

import cn.hutool.core.collection.CollUtil;
import jakarta.annotation.Priority;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.fee.modules.warehouseOrder.dto.BusinessOrderExtrasParam;
import org.bsq.tms.fee.modules.warehouseOrder.dto.BusinessOrderParam;
import org.bsq.tms.fee.modules.warehouseOrder.entity.WarehouseOrder;
import org.bsq.tms.fee.modules.warehouseOrder.entity.WarehouseOrderDetail;
import org.bsq.tms.fee.modules.warehouseOrder.service.IBusinessOrderService;
import org.bsq.tms.fee.modules.warehouseOrder.service.IWarehouseOrderDetailService;
import org.bsq.tms.fee.modules.warehouseOrder.service.IWarehouseOrderService;
import org.springframework.beans.BeanUtils;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Objects;

/**
 * 业务单据处理 Service 实现类
 */
@Service
@Slf4j
@Primary
public class BusinessOrderServiceImpl implements IBusinessOrderService {

    @Resource
    private IWarehouseOrderService warehouseOrderService;

    @Resource
    private IWarehouseOrderDetailService warehouseOrderDetailService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean pushBusinessOrder(BusinessOrderParam request) {
        log.info("开始处理业务单据推送，businessCode: {}, businessType: {}",
                request.getBusinessCode(), request.getBusinessType());

        try {
            // 1. 转换并保存主表数据
            WarehouseOrder order = convertToWarehouseOrder(request);
            List<WarehouseOrder> orderList = new ArrayList<>();
            orderList.add(order);

            boolean orderSaved = warehouseOrderService.saveOrUpdateBatchByUniqueKey(orderList);
            if (!orderSaved) {
                log.error("保存仓库单据失败，businessCode: {}", request.getBusinessCode());
                return false;
            }

            // 2. 获取保存后的主表ID（通过业务唯一键查询）
            WarehouseOrder savedOrder = warehouseOrderService.lambdaQuery()
                    .eq(WarehouseOrder::getBusinessCode, request.getBusinessCode())
                    .eq(WarehouseOrder::getBusinessType, request.getBusinessType())
                    .eq(WarehouseOrder::getWarehouseCode, request.getWarehouseCode())
                    .one();

            if (Objects.isNull(savedOrder)) {
                log.error("获取保存的仓库单据失败，businessCode: {}", request.getBusinessCode());
                return false;
            }

            // 3. 转换并保存明细数据
            List<WarehouseOrderDetail> detailList = convertToWarehouseOrderDetails(request, savedOrder.getId());
            boolean detailSaved = warehouseOrderDetailService.saveOrUpdateBatchByUniqueKey(detailList);
            if (!detailSaved) {
                log.error("保存仓库单据明细失败，businessCode: {}", request.getBusinessCode());
                return false;
            }

            log.info("业务单据推送成功，businessCode: {}, businessType: {}, 明细数量: {}",
                    request.getBusinessCode(), request.getBusinessType(), request.getDetails().size());

            return true;

        } catch (Exception e) {
            log.error("业务单据推送失败，businessCode: {}, businessType: {}",
                    request.getBusinessCode(), request.getBusinessType(), e);
            throw e;
        }
    }

    /**
     * 转换请求为仓库单据实体
     */
    private WarehouseOrder convertToWarehouseOrder(BusinessOrderParam request) {
        WarehouseOrder order = new WarehouseOrder();
        BeanUtils.copyProperties(request, order);

        // 设置创建和更新时间
        Date now = new Date();
        order.setCreatedTime(now);
        order.setUpdatedTime(now);

        return order;
    }

    /**
     * 转换请求为仓库单据明细实体列表
     */
    private List<WarehouseOrderDetail> convertToWarehouseOrderDetails(BusinessOrderParam request, Long orderId) {
        List<WarehouseOrderDetail> detailList = new ArrayList<>();
        Date now = new Date();

        for (BusinessOrderParam.BusinessOrderDetailParam detailRequest : request.getDetails()) {
            WarehouseOrderDetail detail = new WarehouseOrderDetail();
            detail.setOrderId(orderId);
            detail.setBusinessCode(request.getBusinessCode());
            detail.setBusinessType(request.getBusinessType());
            detail.setOverseasSku(detailRequest.getOverseasSku());
            detail.setItem(detailRequest.getItem());
            detail.setQuantity(detailRequest.getQuantity());
            detail.setProductLabel(detailRequest.getProductLabel());
            detail.setBoxLabel(detailRequest.getBoxLabel());
            detail.setPalletLabel(detailRequest.getPalletLabel());
            detail.setPalletQuantity(detailRequest.getPalletQuantity());
            detail.setExtraPalletQuantity(detailRequest.getExtraPalletQuantity());
            detail.setBoxQuantity(detailRequest.getBoxQuantity());
            detail.setCreatedTime(now);
            detail.setUpdatedTime(now);

            detailList.add(detail);
        }

        return detailList;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean pushBusinessOrderExtras(BusinessOrderExtrasParam request) {
        log.info("开始处理业务单据扩展信息推送，businessCode: {}, businessType: {}, overseasSku: {}, item: {}",
                request.getBusinessCode(), request.getBusinessType(), request.getOverseasSku(), request.getItem());

        try {
            // 1. 查询主表记录
            List<WarehouseOrder> list = warehouseOrderService.lambdaQuery()
                    .eq(WarehouseOrder::getBusinessCode, request.getBusinessCode())
                    .eq(WarehouseOrder::getBusinessType, request.getBusinessType())
                    .list();

            if (CollUtil.isEmpty(list)) {
                log.error("未找到对应的仓库单据，businessCode: {}, businessType: {}",
                        request.getBusinessCode(), request.getBusinessType());
                return false;
            }
            
            // 2. 处理每个订单
            list.forEach(existingOrder -> processOrder(existingOrder, request));
        } catch (Exception e) {
            log.error("业务单据扩展信息推送失败，businessCode: {}, businessType: {}, overseasSku: {}, item: {}",
                    request.getBusinessCode(), request.getBusinessType(), request.getOverseasSku(), request.getItem(), e);
            throw e;
        }
        return true;
    }
    
    /**
     * 处理单个订单的扩展信息更新
     * @param existingOrder 现有的订单
     * @param request 请求参数
     */
    private void processOrder(WarehouseOrder existingOrder, BusinessOrderExtrasParam request) {
        // 更新主表扩展字段（ISA号、是否整车）
        updateMainOrderFields(existingOrder, request);

        // 查询明细记录
        WarehouseOrderDetail existingDetail = warehouseOrderDetailService.lambdaQuery()
                .eq(WarehouseOrderDetail::getOrderId, existingOrder.getId())
                .eq(WarehouseOrderDetail::getOverseasSku, request.getOverseasSku())
                .eq(WarehouseOrderDetail::getItem, request.getItem())
                .one();

        if (Objects.isNull(existingDetail)) {
            log.error("未找到对应的仓库单据明细，businessCode: {}, overseasSku: {}, item: {}",
                    request.getBusinessCode(), request.getOverseasSku(), request.getItem());
            return;
        }

        // 更新明细表扩展字段（托盘/产品标相关）
        updateOrderDetailFields(existingDetail, request);
        
        log.info("业务单据扩展信息推送成功，businessCode: {}, businessType: {}, overseasSku: {}, item: {}",
                request.getBusinessCode(), request.getBusinessType(), request.getOverseasSku(), request.getItem());
    }
    
    /**
     * 更新主订单的扩展字段
     * @param existingOrder 现有订单
     * @param request 请求参数
     */
    private void updateMainOrderFields(WarehouseOrder existingOrder, BusinessOrderExtrasParam request) {
        if (request.getIsa() != null || request.getIsFullTruck() != null) {
            WarehouseOrder updateOrder = new WarehouseOrder();
            updateOrder.setId(existingOrder.getId());
            if (request.getIsa() != null) {
                updateOrder.setIsa(request.getIsa());
            }
            if (request.getIsFullTruck() != null) {
                updateOrder.setIsFullTruck(request.getIsFullTruck());
            }
            updateOrder.setUpdatedTime(new Date());

            boolean mainUpdated = warehouseOrderService.updateById(updateOrder);
            if (!mainUpdated) {
                log.error("更新仓库单据主表失败，businessCode: {}", request.getBusinessCode());
                return;
            }
            log.info("仓库单据主表更新成功，businessCode: {}", request.getBusinessCode());
        }
    }
    
    /**
     * 更新订单明细的扩展字段
     * @param existingDetail 现有明细
     * @param request 请求参数
     */
    private void updateOrderDetailFields(WarehouseOrderDetail existingDetail, BusinessOrderExtrasParam request) {
        WarehouseOrderDetail updateDetail = new WarehouseOrderDetail();
        updateDetail.setId(existingDetail.getId());
        updateDetail.setProductLabel(request.getProductLabel());
        updateDetail.setBoxLabel(request.getBoxLabel());
        updateDetail.setPalletLabel(request.getPalletLabel());
        updateDetail.setPalletQuantity(request.getPalletQuantity());
        updateDetail.setExtraPalletQuantity(request.getExtraPalletQuantity());
        updateDetail.setUpdatedTime(new Date());
        warehouseOrderDetailService.updateById(updateDetail);
    }
}
