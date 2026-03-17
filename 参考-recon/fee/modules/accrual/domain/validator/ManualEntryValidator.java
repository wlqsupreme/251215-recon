package org.bsq.tms.fee.modules.accrual.domain.validator;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import org.bsq.tms.fee.modules.accrual.domain.dto.ManualEntrySaveRequest;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;

/**
 * 费用补录单保存校验器
 */
@Component
public class ManualEntryValidator {

    private static final BigDecimal MAX_ALLOWED_AMOUNT = new BigDecimal("999999999999.9999");

    public void validateForSave(ManualEntrySaveRequest request) {
        validateHeader(request);
        validateDetails(request.getDetails());
        //validateOrderFields(request);
    }

    private void validateHeader(ManualEntrySaveRequest request) {
        if (request.getBillingDate() == null) {
            throw new IllegalArgumentException("计费日期不能为空");
        }
        if (StrUtil.isBlank(request.getAccrualMonth())) {
            throw new IllegalArgumentException("所属年月不能为空");
        }
        if (StrUtil.isBlank(request.getWarehouseCode())) {
            throw new IllegalArgumentException("仓库代码不能为空");
        }
        if (StrUtil.isBlank(request.getCountry())) {
            throw new IllegalArgumentException("国家不能为空");
        }
        if (StrUtil.isBlank(request.getCurrency())) {
            throw new IllegalArgumentException("币种不能为空");
        }
        if (StrUtil.isBlank(request.getChannel())) {
            throw new IllegalArgumentException("销售渠道不能为空");
        }

        if (StrUtil.isAllBlank(request.getSystemOutboundNo(), request.getOverseasOrderNo(), request.getPlatformOrderNo(), request.getIsa())) {
            throw new IllegalArgumentException("【出库单号+订单号+海外仓单号+ISA号】不能都为空");
        }
    }

    private void validateDetails(List<ManualEntrySaveRequest.ManualEntryDetail> details) {
        if (CollUtil.isEmpty(details)) {
            throw new IllegalArgumentException("补录明细至少保留一条");
        }
        int index = 1;
        for (ManualEntrySaveRequest.ManualEntryDetail detail : details) {
            if (StrUtil.isBlank(detail.getFeeTypeLevel1())) {
                throw new IllegalArgumentException("第" + index + "行明细费用类型一级不能为空");
            }
            if (StrUtil.isBlank(detail.getFeeTypeLevel3())) {
                throw new IllegalArgumentException("第" + index + "行明细费用最小项不能为空");
            }
            if (detail.getQuantity() == null) {
                throw new IllegalArgumentException("第" + index + "行计费数量不能为空");
            }
            if (!isInteger(detail.getQuantity())) {
                throw new IllegalArgumentException("第" + index + "行计费数量必须为整数");
            }
            if (StrUtil.isBlank(detail.getUnit())) {
                throw new IllegalArgumentException("第" + index + "行计费单位不能为空");
            }
            BigDecimal amount = detail.getAmount();
            if (amount != null && amount.scale() > 4) {
                throw new IllegalArgumentException("第" + index + "行费用总价格式最多保留4位小数");
            }
            if (amount != null && amount.abs().compareTo(MAX_ALLOWED_AMOUNT) > 0) {
                throw new IllegalArgumentException("第" + index + "行费用总价超出允许范围");
            }
            index++;
        }
    }

    private void validateOrderFields(ManualEntrySaveRequest request) {
        Set<String> nonEmpty = new HashSet<>();
        if (StrUtil.isNotBlank(request.getSystemOutboundNo())) {
            nonEmpty.add("系统单号");
        }
        if (StrUtil.isNotBlank(request.getOverseasOrderNo())) {
            nonEmpty.add("海外仓单号");
        }
        if (StrUtil.isNotBlank(request.getPlatformOrderNo())) {
            nonEmpty.add("平台单号");
        }
        if (StrUtil.isNotBlank(request.getIsa())) {
            nonEmpty.add("平台单号");
        }
        if (nonEmpty.isEmpty()) {
            throw new IllegalArgumentException("系统单号、海外仓单号、平台单号、ISA号至少填写一个");
        }
    }

    private boolean isInteger(BigDecimal number) {
        return number.stripTrailingZeros().scale() <= 0;
    }
}

