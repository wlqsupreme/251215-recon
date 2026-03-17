package org.bsq.tms.fee.common.util;

import com.google.common.collect.Lists;
import org.apache.commons.lang3.StringUtils;

import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.regex.Pattern;

import static java.util.stream.Collectors.toList;

/**
 * 批量查询参数拼接工具类
 *
 * @author kevin
 * @date 2022/9/27
 */
public class AssembleParamUtils {
    /**
     * 前端换行符
     */
    public static final String WRAP_CHARACTER = "\n";

    /**
     * 英文逗号分隔符
     */
    public static final String DOUHAO_CHARACTER = ",";
    public static final Pattern WRAP_PATTERN = Pattern.compile(WRAP_CHARACTER);
    public static final Pattern DOUHAO_PATTERN = Pattern.compile(DOUHAO_CHARACTER);

    /**
     * 默认分隔符参数组装
     *
     * @param supplier supplier
     * @param consumer consumer
     */
    public static void assembleParam(Supplier<String> supplier, Consumer<List<String>> consumer) {
        String singleParam = supplier.get();
        if (StringUtils.isNotBlank(singleParam)) {
            if (WRAP_PATTERN.matcher(singleParam).find()) {
                consumer.accept(Arrays.stream(StringUtils.split(singleParam, WRAP_CHARACTER)).collect(toList()));
            } else if (DOUHAO_PATTERN.matcher(singleParam).find()) {
                consumer.accept(Arrays.stream(StringUtils.split(singleParam, DOUHAO_CHARACTER)).collect(toList()));
            } else {
                consumer.accept(Lists.newArrayList(supplier.get()));
            }
        }
    }

    /**
     * 自定义分隔符参数组装
     *
     * @param supplier  supplier
     * @param consumer  consumer
     * @param separator 自定义分隔符
     */
    public static void assembleParam(Supplier<String> supplier, Consumer<List<String>> consumer, String separator) {
        Pattern compile = Pattern.compile(separator);
        String singleParam = supplier.get();
        if (StringUtils.isNotBlank(singleParam) && compile.matcher(singleParam).matches()) {
            consumer.accept(Arrays.stream(StringUtils.split(singleParam, separator)).collect(toList()));
        }
    }

}


