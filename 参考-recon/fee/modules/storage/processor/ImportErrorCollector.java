package org.bsq.tms.fee.modules.storage.processor;

import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * 导入错误收集器：收集非阻塞错误和阻塞错误
 * 
 * 注意：此类是线程安全的，支持并发导入场景
 * 每次导入任务应创建新实例，避免并发导入时的数据错乱问题
 */
@Slf4j
public class ImportErrorCollector {

    // 使用线程安全的集合，支持并发访问
    private final List<String> nonBlockingErrors = new CopyOnWriteArrayList<>();
    private final Map<String, List<RowError>> blockingErrorsBySheet = new ConcurrentHashMap<>();

    /**
     * 添加非阻塞错误
     */
    public void addNonBlockingError(String error) {
        if (error != null && !error.trim().isEmpty()) {
            nonBlockingErrors.add(error);
            log.warn("非阻塞错误 | error={}", error);
        }
    }

    /**
     * 添加阻塞错误
     */
    public void addBlockingError(String sheetName, int rowNumber, String error) {
        if (error != null && !error.trim().isEmpty()) {
            // 使用线程安全的 computeIfAbsent 和同步的 List
            blockingErrorsBySheet.computeIfAbsent(sheetName, k -> Collections.synchronizedList(new ArrayList<>()))
                    .add(new RowError(rowNumber, error));
            log.warn("阻塞错误 | sheet={}, row={}, error={}", sheetName, rowNumber, error);
        }
    }

    /**
     * 获取所有非阻塞错误
     */
    public List<String> getNonBlockingErrors() {
        return new ArrayList<>(nonBlockingErrors);
    }


    /**
     * 获取所有阻塞错误（按Sheet分组）
     * 返回一个快照，避免并发修改问题
     */
    public Map<String, List<RowError>> getAllBlockingErrors() {
        // 创建快照，避免返回引用导致并发修改
        Map<String, List<RowError>> snapshot = new LinkedHashMap<>();
        for (Map.Entry<String, List<RowError>> entry : blockingErrorsBySheet.entrySet()) {
            snapshot.put(entry.getKey(), new ArrayList<>(entry.getValue()));
        }
        return snapshot;
    }

    /**
     * 是否有阻塞错误
     */
    public boolean hasBlockingErrors() {
        return !blockingErrorsBySheet.isEmpty();
    }

    /**
     * 是否有错误（非阻塞或阻塞）
     */
    public boolean hasErrors() {
        return !nonBlockingErrors.isEmpty() || !blockingErrorsBySheet.isEmpty();
    }

    /**
     * 清空错误列表
     */
    public void clear() {
        nonBlockingErrors.clear();
        blockingErrorsBySheet.clear();
    }

    /**
     * 行错误信息
     */
    public static class RowError {
        private final int rowNumber;
        private final String errorMessage;

        public RowError(int rowNumber, String errorMessage) {
            this.rowNumber = rowNumber;
            this.errorMessage = errorMessage;
        }

        public int getRowNumber() {
            return rowNumber;
        }

        public String getErrorMessage() {
            return errorMessage;
        }
    }
}

