package org.bsq.tms.fee.common.util;

import cn.hutool.core.bean.BeanUtil;
import com.alibaba.qlexpress4.Express4Runner;
import com.alibaba.qlexpress4.InitOptions;
import com.alibaba.qlexpress4.QLOptions;
import com.alibaba.qlexpress4.QLResult;
import lombok.experimental.UtilityClass;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Map;
import java.util.function.Function;

/**
 * @author: William
 * @description: QlExpress表达式工具类
 * @date: 2025/2/26
 */
@Slf4j
@UtilityClass
public class QlExpressUtil {
    private final Express4Runner express4Runner = new Express4Runner(InitOptions.DEFAULT_OPTIONS);

    static {
        /*
         * ceilTo注册 向上取整到指定步长：ceilTo(value) * step
         * 场景：
         * - 不足1 lb 按 1lb计算：ceilTo(weightLb)
         * - 包装/最小计量单位：ceilTo(pieces)
         */
        express4Runner.addFunction("ceilTo", (Function<Object, BigDecimal>) (right) -> {
            BigDecimal s;
            if (right == null) {
                s = BigDecimal.ZERO;
            } else if (right instanceof BigDecimal) {
                s = (BigDecimal) right;
            } else {
                // Convert Double or other numeric types to BigDecimal
                s = new BigDecimal(right.toString());
            }
            if (s.signum() <= 0) {
                throw new IllegalArgumentException("ceilTo step must be > 0");
            }
            //return s.setScale(0, RoundingMode.CEILING);
            return s;
        });
    }

    public static Boolean evaluateExpression(String expression, Object context) {
        if (StringUtils.isEmpty(expression)) {
            return Boolean.TRUE;
        }
        QLOptions options = QLOptions.builder().cache(true).build();
        // context转为map
        Map<String, Object> expressContext = BeanUtil.beanToMap(context);
        try {
            return (Boolean) express4Runner.execute(expression, expressContext, options).getResult();
        } catch (Exception e) {
            log.error("规则匹配失败");
            return Boolean.FALSE;
        }
    }

    public static BigDecimal evaluateNumberExpression(String expression, Object context) {
        if (StringUtils.isEmpty(expression)) {
            return BigDecimal.ZERO;
        }
        QLOptions options = QLOptions.builder().cache(true).build();
        // context转为map
        Map<String, Object> expressContext = BeanUtil.beanToMap(context);
        try {
            QLResult execute = express4Runner.execute(expression, expressContext, options);
            return new BigDecimal(execute.getResult().toString());
        } catch (Exception e) {
            log.error("规则匹配失败");
            return BigDecimal.ZERO;
        }
    }
}
