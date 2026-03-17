package org.bsq.tms.fee.modules.accrual.domain.validator;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 费用补录导入校验器
 */
@Component
public class ManualEntryImportValidator {

    public void validateDictionary(Set<String> dictValues, String value, String fieldName) {
        if (StrUtil.isBlank(value)) {
            throw new IllegalArgumentException(fieldName + "不能为空");
        }
        if (!dictValues.contains(value)) {
            throw new IllegalArgumentException(fieldName + "不合法：" + value);
        }
    }

    public void validateRequired(String value, String field) {
        if (StrUtil.isBlank(value)) {
            throw new IllegalArgumentException(field + "不能为空");
        }
    }

    public void validateQuantity(BigDecimal quantity, String field) {
        if (quantity == null) {
            throw new IllegalArgumentException(field + "不能为空");
        }
        if (quantity.stripTrailingZeros().scale() > 0) {
            throw new IllegalArgumentException(field + "必须为整数");
        }
    }

    public void validateUnitPrice(BigDecimal unitPrice) {
        if (unitPrice == null) {
            throw new IllegalArgumentException("费用单价不能为空");
        }
        if (unitPrice.scale() > 4) {
            throw new IllegalArgumentException("费用单价最多保留4位小数");
        }
    }

    public void checkMappingExists(Map<String, String> mapping, String key, String fieldName) {
        if (CollUtil.isEmpty(mapping) || !mapping.containsKey(key)) {
            throw new IllegalArgumentException(fieldName + "不存在：" + key);
        }
    }

    public void validateAttachmentLimit(List<?> attachments) {
        if (attachments != null && attachments.size() > 10) {
            throw new IllegalArgumentException("附件最多支持10个");
        }
    }
}

