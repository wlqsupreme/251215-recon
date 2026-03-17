package org.bsq.tms.fee.modules.accrual.domain.assembler;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;
import lombok.experimental.UtilityClass;
import org.bsq.tms.fee.common.enums.StorageBillImportEnums.ProcessStatus;
import org.bsq.tms.fee.common.enums.StorageBillImportEnums.Status;
import org.bsq.tms.fee.common.enums.StorageBillImportEnums.Type;
import org.bsq.tms.common.task.entity.CommonTaskInfo;
import org.bsq.tms.fee.modules.storage.domain.entity.StorageBillImportRecord;
import org.bsq.tms.fee.modules.storage.domain.entity.StorageBillImportUserConfig;
import org.bsq.tms.fee.modules.accrual.domain.vo.StorageBillImportRecordVO;
import org.bsq.tms.fee.modules.accrual.domain.vo.StorageBillImportUserConfigVO;
import org.bsq.tms.fee.modules.accrual.domain.dto.StorageBillImportUserConfigItemSaveRequest;

/**
 * 仓租/账单导入装配器
 */
@UtilityClass
public class StorageBillImportAssembler {

    public StorageBillImportRecordVO toRecordVO(StorageBillImportRecord entity, CommonTaskInfo taskInfo) {
        if (entity == null) {
            return null;
        }
        return StorageBillImportRecordVO.builder()
                .id(entity.getId())
                .taskId(entity.getTaskId())
                .importType(Type.fromCode(entity.getImportType()))
                .vendorCode(entity.getVendorCode())
                .vendorName(entity.getVendorName())
                .invoiceNo(entity.getInvoiceNo())
                .countryCode(entity.getCountryCode())
                .startDate(toLocalDate(entity.getStartDate()))
                .endDate(toLocalDate(entity.getEndDate()))
                .status(Status.fromCode(entity.getStatus()))
                .processStatus(ProcessStatus.fromCode(entity.getProcessStatus()))
                .exceptionMessages(parseExceptionMessages(entity.getExceptionSummary()))
                .fileName(entity.getFileName())
                .extInfo(parseJsonObject(entity.getExtJson()))
                .taskInfo(taskInfo)
                .createdTime(toLocalDateTime(entity.getCreatedTime()))
                .updatedTime(toLocalDateTime(entity.getUpdatedTime()))
                .createdBy(entity.getCreatedBy())
                .importYearMonth(formatYearMonthToString(entity.getImportYearMonth()))
                .build();
    }

    public List<String> parseExceptionMessages(Object summary) {
        if (summary == null) {
            return Collections.emptyList();
        }
        if (summary instanceof List<?> list) {
            return list.stream().filter(Objects::nonNull)
                    .map(String::valueOf)
                    .collect(Collectors.toList());
        }
        if (summary instanceof JSONArray jsonArray) {
            List<String> result = new ArrayList<>(jsonArray.size());
            for (Object item : jsonArray) {
                if (item != null) {
                    result.add(String.valueOf(item));
                }
            }
            return result;
        }
        if (summary instanceof String str) {
            if (StrUtil.isBlank(str)) {
                return Collections.emptyList();
            }
            try {
                JSONArray jsonArray = JSON.parseArray(str);
                return parseExceptionMessages(jsonArray);
            } catch (Exception ignore) {
                return Collections.singletonList(str);
            }
        }
        return Collections.singletonList(String.valueOf(summary));
    }

    public StorageBillImportUserConfigVO toUserConfigVO(StorageBillImportUserConfig entity) {
        if (entity == null) {
            return null;
        }
        return StorageBillImportUserConfigVO.builder()
                .id(entity.getId())
                .configType(Type.fromCode(entity.getConfigType()))
                .vendorCode(entity.getVendorCode())
                .vendorName(entity.getVendorName())
                .sheetName(entity.getSheetName())
                .configItems(parseConfigItems(entity.getConfigPayload()))
                .build();
    }

    public List<StorageBillImportUserConfigItemSaveRequest> parseConfigItems(Object payload) {
        if (payload == null) {
            return Collections.emptyList();
        }
        if (payload instanceof List<?> list) {
            return list.stream()
                    .map(StorageBillImportAssembler::toConfigItemSaveRequest)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toList());
        }
        if (payload instanceof JSONArray jsonArray) {
            List<StorageBillImportUserConfigItemSaveRequest> result = new ArrayList<>(jsonArray.size());
            for (Object item : jsonArray) {
                StorageBillImportUserConfigItemSaveRequest request = toConfigItemSaveRequest(item);
                if (request != null) {
                    result.add(request);
                }
            }
            return result;
        }
        if (payload instanceof String str) {
            if (StrUtil.isBlank(str)) {
                return Collections.emptyList();
            }
            try {
                JSONArray jsonArray = JSON.parseArray(str);
                return parseConfigItems(jsonArray);
            } catch (Exception ignore) {
                StorageBillImportUserConfigItemSaveRequest request = toConfigItemSaveRequest(str);
                return request == null ? Collections.emptyList() : Collections.singletonList(request);
            }
        }
        StorageBillImportUserConfigItemSaveRequest request = toConfigItemSaveRequest(payload);
        return request == null ? Collections.emptyList() : Collections.singletonList(request);
    }

    private StorageBillImportUserConfigItemSaveRequest toConfigItemSaveRequest(Object source) {
        if (source == null) {
            return null;
        }
        if (source instanceof StorageBillImportUserConfigItemSaveRequest request) {
            return request;
        }
        try {
            return JSON.parseObject(JSON.toJSONString(source), StorageBillImportUserConfigItemSaveRequest.class);
        } catch (Exception ignore) {
            return null;
        }
    }

    public JSONObject parseJsonObject(Object data) {
        if (data == null) {
            return null;
        }
        if (data instanceof JSONObject jsonObject) {
            return jsonObject;
        }
        if (data instanceof String str) {
            if (StrUtil.isBlank(str)) {
                return null;
            }
            try {
                return JSON.parseObject(str);
            } catch (Exception ignore) {
                return new JSONObject().fluentPut("value", str);
            }
        }
        return JSON.parseObject(JSON.toJSONString(data));
    }

    private LocalDate toLocalDate(java.util.Date date) {
        if (date == null) {
            return null;
        }
        return DateUtil.toLocalDateTime(date).toLocalDate();
    }

    private LocalDateTime toLocalDateTime(java.util.Date date) {
        if (date == null) {
            return null;
        }
        return DateUtil.toLocalDateTime(date);
    }

    /**
     * 将 Date 转换为 YYYY-MM 格式的字符串
     */
    private String formatYearMonthToString(java.util.Date date) {
        if (date == null) {
            return null;
        }
        return DateUtil.format(date, "yyyy-MM");
    }

    public String toJsonString(List<?> data) {
        if (CollUtil.isEmpty(data)) {
            return "[]";
        }
        return JSON.toJSONString(data);
    }

    public String toJsonString(Object data) {
        if (data == null) {
            return null;
        }
        if (data instanceof String str) {
            return str;
        }
        return JSON.toJSONString(data);
    }
}

