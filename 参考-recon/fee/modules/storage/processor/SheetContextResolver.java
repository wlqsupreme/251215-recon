package org.bsq.tms.fee.modules.storage.processor;

import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class SheetContextResolver {

    public SheetParseContext findSheetContext(String sheetName, Map<String, SheetParseContext> sheetContextMap) {
        if (sheetName == null || sheetContextMap == null) return null;

        // 1. 精确匹配：Sheet名称完全一致
        SheetParseContext context = sheetContextMap.get(sheetName);
        if (context != null) return context;

        // 2. 包含匹配：如果精确匹配失败，检查实际Sheet名称是否包含配置Sheet名称
        // 匹配规则：实际Sheet名称只需要包含配置Sheet名称即可
        for (Map.Entry<String, SheetParseContext> entry : sheetContextMap.entrySet()) {
            String configSheetName = entry.getKey();
            if (configSheetName != null && sheetName != null) {
                // 忽略大小写的包含匹配：实际Sheet名称包含配置Sheet名称
                if (sheetName.contains(configSheetName)) {
                    return entry.getValue();
                }
            }
        }

        return null;
    }
}

