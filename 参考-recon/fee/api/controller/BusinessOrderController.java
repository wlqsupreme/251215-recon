package org.bsq.tms.fee.api.controller;

import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.fee.job.SyncStorageFeeBillDetailsJob;
import org.bsq.tms.fee.modules.warehouseOrder.dto.BusinessOrderExtrasParam;
import org.bsq.tms.fee.modules.warehouseOrder.dto.BusinessOrderParam;
import org.bsq.tms.fee.modules.warehouseOrder.service.IBusinessOrderService;
import org.jeecg.common.api.vo.Result;
import org.jeecg.config.shiro.IgnoreAuth;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 业务单据推送接口
 */
@RestController
@RequestMapping("/api/warehouseOrder")
@Slf4j
public class BusinessOrderController {

    @Resource
    private IBusinessOrderService businessOrderService;
    @Resource
    private SyncStorageFeeBillDetailsJob syncStorageFeeBillDetailsJob;

    @PostMapping("/syncStorageFeeBillDetailsJob")
    public Result<String> pushBusinessOrders() {
        syncStorageFeeBillDetailsJob.execute("2025-11-23,2025-11-30");
        return Result.OK("");
    }

    /**
     * 推送出/入/仓库单据
     * @param request 业务单据请求
     * @return 处理结果
     */
    @PostMapping("/pushBusinessOrders")
    @IgnoreAuth
    public Result<String> pushBusinessOrders(@Valid @RequestBody BusinessOrderParam request) {
        log.info("接收到业务单据推送请求，businessCode: {}, businessType: {}", 
                request.getBusinessCode(), request.getBusinessType());

        try {
            boolean success = businessOrderService.pushBusinessOrder(request);
            
            if (success) {
                return Result.OK("业务单据推送成功");
            } else {
                return Result.error("业务单据推送失败");
            }

        } catch (Exception e) {
            log.error("业务单据推送异常，businessCode: {}, businessType: {}", 
                    request.getBusinessCode(), request.getBusinessType(), e);
            return Result.error("业务单据推送失败: " + e.getMessage());
        }
    }

    /**
     * 推送出/入/仓库单据-更新辅助参数(托盘/产品标)
     * @param request 业务单据扩展信息请求
     * @return 处理结果
     */
    @PostMapping("/pushBusinessOrderExtras")
    @IgnoreAuth
    public Result<String> pushBusinessOrderExtras(@Valid @RequestBody BusinessOrderExtrasParam request) {
        log.info("接收到业务单据扩展信息推送请求，businessCode: {}, businessType: {}, overseasSku: {}, item: {}",
                request.getBusinessCode(), request.getBusinessType(), request.getOverseasSku(), request.getItem());

        try {
            boolean success = businessOrderService.pushBusinessOrderExtras(request);

            if (success) {
                return Result.OK("业务单据扩展信息推送成功");
            } else {
                return Result.error("业务单据扩展信息推送失败");
            }

        } catch (Exception e) {
            log.error("业务单据扩展信息推送异常，businessCode: {}, businessType: {}, overseasSku: {}, item: {}",
                    request.getBusinessCode(), request.getBusinessType(), request.getOverseasSku(), request.getItem(), e);
            return Result.error("业务单据扩展信息推送失败: " + e.getMessage());
        }
    }
}
