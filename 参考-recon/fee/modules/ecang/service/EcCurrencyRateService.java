package org.bsq.tms.fee.modules.ecang.service;

/**
 * @Author：qh --- @Date：2025/11/5  15:34
 */
public interface EcCurrencyRateService {

    /**
     * 推送货币汇率至易仓
     * @param currencyCode 本币(必填)
     * @param transCurrencyCode 交换币种(非必填)
     */
    void pushCurrencyRate(String currencyCode, String transCurrencyCode);
}
