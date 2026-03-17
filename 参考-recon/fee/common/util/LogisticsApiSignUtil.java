package org.bsq.tms.fee.common.util;

import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.RandomUtil;
import cn.hutool.crypto.SecureUtil;
import com.alibaba.fastjson.JSON;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.fee.modules.ecang.domain.dto.LogisticsApiRequest;

import java.util.Map;
import java.util.Objects;
import java.util.StringJoiner;
import java.util.TreeMap;

/**
 * 物流接口签名工具类
 * 参考EC仓签名逻辑
 * 
 * @author AI Assistant
 * @date 2025-10-23
 */
@Slf4j
public class LogisticsApiSignUtil {


    public static String  generateSign(LogisticsApiRequest apiRequest, String appSecret) {
        String json = JSON.toJSONString(apiRequest);
        Map<String,Object> unsortedMap = JSON.parseObject(json, Map.class);
        TreeMap<String, Object> sortedMapByKey = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        sortedMapByKey.putAll(unsortedMap);

        StringJoiner paramJoiner = new StringJoiner("&");
        for (Map.Entry<String, Object> entry : sortedMapByKey.entrySet()) {
            if (Objects.isNull(entry.getValue())) {
                continue;
            }
            paramJoiner.add(entry.getKey() + "=" + entry.getValue().toString());
        }
        return SecureUtil.md5(paramJoiner.toString() + appSecret);
    }

    /**
     * 生成签名
     * 
     * @param bizContent 业务内容对象
     * @param appSecret 应用密钥
     * @return 包含签名的请求参数Map
     */
    public static Map<String, Object> generateSignedRequest(Object bizContent, 
                                                             String appKey,
                                                             String appSecret
                                                             ) {
        // 构建签名参数
        Map<String, Object> params = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        params.put("appKey", appKey);
        params.put("timestamp", DateUtil.current());
        params.put("nonceStr", RandomUtil.randomString(16));
        params.put("signType", "MD5");
        
        // 如果bizContent不为空，转为JSON字符串
        if (bizContent != null) {
            String bizContentStr = JSON.toJSONString(bizContent);
            params.put("bizContent", bizContentStr);
        }
        
        // 生成签名
        String sign = generateSign(params, appSecret);
        params.put("sign", sign);
        
        log.debug("生成签名成功，签名：{}", sign);
        
        return params;
    }

    /**
     * 生成签名字符串
     * 
     * @param params 参数Map（已排序）
     * @param appSecret 应用密钥
     * @return 签名字符串
     */
    private static String generateSign(Map<String, Object> params, String appSecret) {
        // 按key排序并拼接参数
        StringJoiner paramJoiner = new StringJoiner("&");
        for (Map.Entry<String, Object> entry : params.entrySet()) {
            if (Objects.isNull(entry.getValue())) {
                continue;
            }
            paramJoiner.add(entry.getKey() + "=" + entry.getValue().toString());
        }
        
        // 拼接应用密钥
        String signStr = paramJoiner.toString() + appSecret;
        
        log.debug("待签名字符串：{}", signStr);
        
        // MD5签名
        String sign = SecureUtil.md5(signStr);
        
        return sign;
    }

    /**
     * 验证签名
     * 
     * @param params 参数Map
     * @param appSecret 应用密钥
     * @return 是否验证通过
     */
    public static boolean verifySign(Map<String, Object> params, String appSecret) {
        if (params == null || !params.containsKey("sign")) {
            return false;
        }
        
        String receivedSign = params.get("sign").toString();
        params.remove("sign");
        
        String calculatedSign = generateSign(params, appSecret);
        
        return calculatedSign.equals(receivedSign);
    }

    /**
     * 生成随机字符串
     * 
     * @param length 长度
     * @return 随机字符串
     */
    public static String generateNonceStr(int length) {
        return RandomUtil.randomString(length);
    }

}

