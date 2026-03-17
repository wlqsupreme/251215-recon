package org.bsq.tms.fee.modules.accrual.service;

import org.bsq.tms.fee.modules.accrual.domain.dto.AccrualListConfigSaveRequest;
import org.bsq.tms.fee.modules.accrual.domain.vo.AccrualListConfigVO;

/**
 * 费用计提列表配置应用服务
 */
public interface FeeAccrualListConfigAppService {

    /**
     * 查询列表配置
     *
     * @param templateName 模版名称
     * @return 配置
     */
    AccrualListConfigVO queryListConfig(String templateName);

    /**
     * 保存列表配置
     *
     * @param request 请求
     * @return 配置ID
     */
    Long saveListConfig(AccrualListConfigSaveRequest request);
}


