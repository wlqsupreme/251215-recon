package org.bsq.tms.fee.modules.pricecard.validator;

import com.alibaba.excel.annotation.ExcelIgnore;
import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.context.AnalysisContext;
import com.alibaba.excel.event.AnalysisEventListener;
import com.alibaba.excel.exception.ExcelAnalysisException;
import com.alibaba.excel.read.listener.PageReadListener;
import lombok.extern.slf4j.Slf4j;

import java.lang.reflect.Field;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 仓库价卡Excel表头校验器
 * 动态从DTO类的 @ExcelProperty 注解中读取期望的表头
 */
@Slf4j
public class ExcelHeaderValidator<T> extends AnalysisEventListener<T> {

    /**
     * 期望的表头（按index顺序）
     * 从DTO类的 @ExcelProperty 注解中动态读取
     */
    private final List<String> expectedHeaders;

    /**
     * 实际数据处理器
     */
    private final AnalysisEventListener<T> delegate;

    /**
     * 是否已校验表头
     */
    private boolean headerValidated = false;

    /**
     * 构造函数
     *
     * @param delegate 实际数据处理器
     * @param clazz    DTO类
     */
    public ExcelHeaderValidator(PageReadListener<T> delegate, Class<?> clazz) {
        this.delegate = (AnalysisEventListener<T>) (Object) delegate;
        this.expectedHeaders = extractExpectedHeaders(clazz);
        log.info("从类 {} 中提取的期望表头数量: {}", clazz.getSimpleName(), expectedHeaders.size());
    }

    @Override
    public void invokeHeadMap(Map<Integer, String> headMap, AnalysisContext context) {
        if (!headerValidated) {
            validateHeaders(headMap);
            headerValidated = true;
        }
        
        // 传递给实际处理器
        if (delegate != null) {
            delegate.invokeHeadMap(headMap, context);
        }
    }

    @Override
    public void invoke(T data, AnalysisContext context) {
        // 传递给实际处理器
        if (delegate != null) {
            delegate.invoke(data, context);
        }
    }

    @Override
    public void doAfterAllAnalysed(AnalysisContext context) {
        // 传递给实际处理器
        if (delegate != null) {
            delegate.doAfterAllAnalysed(context);
        }
    }

    /**
     * 从DTO类中提取期望的表头
     * 读取所有带有 @ExcelProperty 注解且不带 @ExcelIgnore 的字段
     *
     * @param clazz DTO类
     * @return 按index排序的表头列表
     */
    private List<String> extractExpectedHeaders(Class<?> clazz) {
        List<HeaderInfo> headerInfos = new ArrayList<>();

        // 遍历所有字段
        Field[] fields = clazz.getDeclaredFields();
        for (Field field : fields) {
            // 跳过带有 @ExcelIgnore 的字段
            if (field.isAnnotationPresent(ExcelIgnore.class)) {
                continue;
            }

            // 获取 @ExcelProperty 注解
            ExcelProperty excelProperty = field.getAnnotation(ExcelProperty.class);
            if (excelProperty != null) {
                String[] values = excelProperty.value();
                int index = excelProperty.index();

                // 获取表头名称（取value数组的第一个元素）
                String headerName = values.length > 0 ? values[0] : "";

                // 只添加非"异常信息"列（异常信息列是导出时用的）
                if (!"异常信息".equals(headerName)) {
                    headerInfos.add(new HeaderInfo(index, headerName));
                }
            }
        }

        // 按index排序并提取表头名称
        return headerInfos.stream()
                .sorted(Comparator.comparingInt(h -> h.index))
                .map(h -> h.name)
                .collect(Collectors.toList());
    }

    /**
     * 表头信息
     */
    private static class HeaderInfo {
        int index;
        String name;

        HeaderInfo(int index, String name) {
            this.index = index;
            this.name = name;
        }
    }

    /**
     * 校验表头
     */
    private void validateHeaders(Map<Integer, String> actualHeaders) {
        log.info("开始校验Excel表头，实际表头数量: {}", actualHeaders.size());

        // 1. 检查表头数量
        if (actualHeaders.size() < expectedHeaders.size()) {
            String errorMsg = String.format("Excel表头数量不正确，期望 %d 列，实际 %d 列",
                    expectedHeaders.size(), actualHeaders.size());
            log.error(errorMsg);
            throw new ExcelAnalysisException(errorMsg);
        }

        // 2. 逐列检查表头
        List<String> errors = new ArrayList<>();
        for (int i = 0; i < expectedHeaders.size(); i++) {
            String expectedHeader = expectedHeaders.get(i);
            String actualHeader = actualHeaders.get(i);

            if (actualHeader == null) {
                errors.add(String.format("第 %d 列表头缺失，期望: %s", i + 1, expectedHeader));
            } else {
                // 去除空格后比较
                String trimmedActual = actualHeader.trim();
                if (!expectedHeader.equals(trimmedActual)) {
                    errors.add(String.format("第 %d 列表头不正确，期望: %s，实际: %s",
                            i + 1, expectedHeader, trimmedActual));
                }
            }
        }

        // 3. 如果有错误，抛出异常
        if (!errors.isEmpty()) {
            String errorMsg = "Excel表头校验失败：\n" + String.join("\n", errors);
            log.error(errorMsg);
            throw new ExcelAnalysisException(errorMsg);
        }

        log.info("Excel表头校验通过");
    }
}

