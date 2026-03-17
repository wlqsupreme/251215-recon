package org.bsq.tms.fee.modules.storage.processor;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.fee.modules.accrual.domain.dto.StorageBillImportUserConfigItemSaveRequest;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 用户配置转换器：将用户配置转换为系统内部格式
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class UserConfigConverter {

    private static final int DEFAULT_HEADER_ROW_INDEX = 0;
    private static final int DEFAULT_DATA_START_ROW_INDEX = 1;
    private static final int DEFAULT_MAX_ROWS = 50000;
    private static final boolean DEFAULT_SKIP_EMPTY_ROWS = true;

    /**
     * 将用户配置列表转换为 SheetParseContext
     * 
     * 注意：用户配置项不存储在 SheetParseContext 中，而是通过 ConfigLoader.getUserConfigItems() 获取
     */
    public SheetParseContext convertToSheetParseContext(
            List<StorageBillImportUserConfigItemSaveRequest> configItems,
            String sheetName,
            SheetParseContext templateContext) {

        if (CollUtil.isEmpty(configItems) || StrUtil.isBlank(sheetName)) {
            return null;
        }

        // 构建 SheetParseContext
        SheetParseContext.SheetParseContextBuilder builder = SheetParseContext.builder()
                .sheetName(sheetName);

        // Sheet 元信息从模板配置获取（如果用户配置没有）
        if (templateContext != null) {
            builder.headerRowIndex(templateContext.getHeaderRowIndex())
                    .dataStartRowIndex(templateContext.getDataStartRowIndex())
                    .maxRows(templateContext.getMaxRows())
                    .skipEmptyRows(templateContext.getSkipEmptyRows())
                    .headerChangeAlert(templateContext.getHeaderChangeAlert());
        } else {
            builder.headerRowIndex(DEFAULT_HEADER_ROW_INDEX)
                    .dataStartRowIndex(DEFAULT_DATA_START_ROW_INDEX)
                    .maxRows(DEFAULT_MAX_ROWS)
                    .skipEmptyRows(DEFAULT_SKIP_EMPTY_ROWS)
                    .headerChangeAlert(true);
        }

        return builder.build();
    }
}

