package org.bsq.tms.fee.common.constants;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;

/**
 * 库存相关API常量类
 */
@Component
@Slf4j
@RefreshScope
public class ImsApiConstants {

    /**
     * API基础URL
     */
    @Value("${ims.base-url:http://172.16.113.134:30304/ims}")
    private String baseUrl;

    /**
     * 海外库存日汇总列表接口路径
     */
    public static final String OVERSEA_INV_DAILY_SUMMARY_PATH = "/overseaInvDailySummary/list";

    /**
     * 完整的海外库存日汇总列表接口URL
     */
    private volatile static String overseaInvDailySummaryUrl;

    /**
     * 初始化方法，组装完整URL
     */
    @PostConstruct
    public void init() {
        synchronized (ImsApiConstants.class) {
            if (overseaInvDailySummaryUrl == null) {
                overseaInvDailySummaryUrl = baseUrl + OVERSEA_INV_DAILY_SUMMARY_PATH;
                log.info("初始化库存API配置，海外库存日汇总接口URL：{}", overseaInvDailySummaryUrl);
            }
        }
    }

    /**
     * 获取海外库存日汇总列表接口URL
     * @return 完整的API URL
     */
    public static String getOverseaInvDailySummaryUrl() {
        return overseaInvDailySummaryUrl;
    }

    /**
     * 获取基础URL
     * @return 基础URL
     */
    public String getBaseUrl() {
        return baseUrl;
    }
}