package org.bsq.tms.fee.common.util;

import com.alibaba.fastjson.JSON;
import org.bsq.tms.fee.common.config.EcangProperties;
import org.bsq.tms.fee.modules.ecang.domain.dto.EcangBaseRequestDTO;
import org.bsq.tms.fee.modules.ecang.domain.dto.LogisticsApiRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class EcangSignUtil {

    @Autowired
    private EcangProperties logisticsApiProperties;

    public String getSign(EcangBaseRequestDTO ecangRequestDTO){
        // 生成签名参数
        String paramJson = JSON.toJSONString(ecangRequestDTO);
        Object bizContent = JSON.parse(paramJson);
        Map<String, Object> signedParams = LogisticsApiSignUtil.generateSignedRequest(
                bizContent,
                logisticsApiProperties.getAppKey(),
                logisticsApiProperties.getAppSecret()
        );

        // 构建新的请求体
        LogisticsApiRequest apiRequest = new LogisticsApiRequest();
        apiRequest.setAppKey(logisticsApiProperties.getAppKey());
        apiRequest.setServiceId(logisticsApiProperties.getServiceId());
        apiRequest.setTimestamp((Long) signedParams.get("timestamp"));
        apiRequest.setNonceStr((String) signedParams.get("nonceStr"));
        apiRequest.setSignType((String) signedParams.get("signType"));
        apiRequest.setBizContent((String) signedParams.get("bizContent"));
        apiRequest.setInterfaceMethod(ecangRequestDTO.getInterfaceMethod());
        String sign = LogisticsApiSignUtil.generateSign(apiRequest, logisticsApiProperties.getAppSecret());
        apiRequest.setSign(sign);
        String newBody = JSON.toJSONString(apiRequest);
        return newBody;
    }

}
