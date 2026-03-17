package org.bsq.tms.fee.modules.warehouseOrder.service;


import org.bsq.tms.fee.modules.warehouseOrder.dto.BusinessOrderExtrasParam;
import org.bsq.tms.fee.modules.warehouseOrder.dto.BusinessOrderParam;

/**
 * 业务单据处理 Service 接口
 */
public interface IBusinessOrderService {

    /**
     * 推送业务单据
     * @param request 业务单据请求
     * @return 是否处理成功
     */
    boolean pushBusinessOrder(BusinessOrderParam request);

    /**
     * 推送业务单据扩展信息（扁平化参数结构）
     * @param request 业务单据扩展信息请求
     * @return 是否处理成功
     */
    boolean pushBusinessOrderExtras(BusinessOrderExtrasParam request);
}
