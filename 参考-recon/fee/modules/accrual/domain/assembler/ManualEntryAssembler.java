package org.bsq.tms.fee.modules.accrual.domain.assembler;

import cn.hutool.core.collection.CollUtil;
import com.google.common.collect.Lists;
import lombok.experimental.UtilityClass;
import org.apache.commons.lang3.StringUtils;
import org.bsq.tms.fee.common.enums.ManualEntryEnums;
import org.bsq.tms.fee.modules.accrual.domain.entity.FeeAccrualManualEntry;
import org.bsq.tms.fee.modules.accrual.domain.entity.FeeAccrualManualEntryAttachment;
import org.bsq.tms.fee.modules.accrual.domain.entity.FeeAccrualManualEntryDetail;
import org.bsq.tms.fee.modules.accrual.domain.vo.ManualEntryDetailVO;
import org.bsq.tms.fee.modules.accrual.domain.vo.ManualEntryListVO;
import org.bsq.tms.fee.modules.accrual.domain.dto.ManualEntrySaveRequest;
import org.springframework.beans.BeanUtils;

import java.math.RoundingMode;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 费用补录单装配器
 */
@UtilityClass
public class ManualEntryAssembler {

    public FeeAccrualManualEntry toEntryEntity(ManualEntrySaveRequest request) {
        FeeAccrualManualEntry entry = new FeeAccrualManualEntry();
        BeanUtils.copyProperties(request, entry, "entryId", "details", "billingDate");
        entry.setEntryId(request.getEntryId());
        if (request.getBillingDate() != null) {
            Date billingDate = Date.from(request.getBillingDate().atStartOfDay(ZoneId.systemDefault()).toInstant());
            entry.setBillingDate(billingDate);
        }
        if (CollUtil.isNotEmpty(request.getBizTypeList()) && request.getBizTypeList().size() > 0) {
            entry.setBizTypeLevel1(request.getBizTypeList().get(0));
        }
        if (CollUtil.isNotEmpty(request.getBizTypeList()) && request.getBizTypeList().size() > 1) {
            entry.setBizTypeLevel2(request.getBizTypeList().get(1));
        }
        if (CollUtil.isNotEmpty(request.getBizTypeList()) && request.getBizTypeList().size() > 2) {
            entry.setBizTypeLevel3(request.getBizTypeList().get(2));
        }
        return entry;
    }

    public List<FeeAccrualManualEntryDetail> toDetailEntities(Long entryId, List<ManualEntrySaveRequest.ManualEntryDetail> details) {
        List<FeeAccrualManualEntryDetail> entities = new ArrayList<>();
        if (details == null) {
            return entities;
        }
        int lineNo = 1;
        for (ManualEntrySaveRequest.ManualEntryDetail detail : details) {
            FeeAccrualManualEntryDetail entity = new FeeAccrualManualEntryDetail();
            BeanUtils.copyProperties(detail, entity, "attachments");
            entity.setDetailId(detail.getDetailId());
            entity.setEntryId(entryId);
            entity.setLineNo(lineNo++);
            entity.setAmount(Objects.requireNonNullElseGet(detail.getAmount(), () ->
                    detail.getQuantity().multiply(detail.getUnitPrice()).setScale(10, RoundingMode.HALF_UP)));
            entity.setAccrualFlag(ManualEntryEnums.AccrualFlag.NO.getCode());
            entities.add(entity);
        }
        return entities;
    }

    public List<FeeAccrualManualEntryAttachment> toAttachmentEntities(List<FeeAccrualManualEntryDetail> details,
                                                                      List<ManualEntrySaveRequest.ManualEntryDetail> requestDetails) {
        List<FeeAccrualManualEntryAttachment> entities = new ArrayList<>();
        if (requestDetails == null) {
            return entities;
        }
        for (int i = 0; i < requestDetails.size(); i++) {
            ManualEntrySaveRequest.ManualEntryDetail detail = requestDetails.get(i);
            FeeAccrualManualEntryDetail persistedDetail = details.get(i);
            if (detail.getAttachments() == null) {
                continue;
            }
            for (ManualEntrySaveRequest.ManualEntryAttachment attachment : detail.getAttachments()) {
                FeeAccrualManualEntryAttachment entity = new FeeAccrualManualEntryAttachment();
                BeanUtils.copyProperties(attachment, entity);
                entity.setFileId(attachment.getAttachmentId());
                entity.setDetailId(persistedDetail.getDetailId());
                entities.add(entity);
            }
        }
        return entities;
    }

    public ManualEntryListVO toListVO(FeeAccrualManualEntry entry, Integer detailCount) {
        ManualEntryListVO vo = new ManualEntryListVO();
        vo.setEntryId(entry.getEntryId());
        vo.setEntryNo(entry.getEntryNo());
        if (entry.getBillingDate() != null) {
            vo.setBillingDate(entry.getBillingDate().toInstant().atZone(ZoneId.systemDefault()).toLocalDate());
        }
        vo.setAccrualMonth(entry.getAccrualMonth());
        vo.setWarehouseCode(entry.getWarehouseCode());
        vo.setCountry(entry.getCountry());
        vo.setCurrency(entry.getCurrency());
        vo.setChannel(entry.getChannel());
        vo.setStoreCode(entry.getStoreCode());
        vo.setAccrualFlag(entry.getAccrualFlag());
        vo.setInvalidFlag(entry.getInvalidFlag());
        vo.setDetailCount(detailCount);
        vo.setTotalAmount(entry.getTotalAmount());
        vo.setAttachmentFlag(entry.getAttachmentFlag());
        vo.setCreatedBy(entry.getCreatedBy());
        if (entry.getCreatedTime() != null) {
            vo.setCreatedTime(entry.getCreatedTime().toInstant().atZone(ZoneId.systemDefault()).toLocalDateTime());
        }
        return vo;
    }

    public ManualEntryDetailVO toDetailVO(FeeAccrualManualEntry entry,
                                          List<FeeAccrualManualEntryDetail> details,
                                          List<FeeAccrualManualEntryAttachment> attachments) {
        ManualEntryDetailVO vo = new ManualEntryDetailVO();
        vo.setEntryId(entry.getEntryId());
        vo.setEntryNo(entry.getEntryNo());
        if (entry.getBillingDate() != null) {
            vo.setBillingDate(entry.getBillingDate().toInstant().atZone(ZoneId.systemDefault()).toLocalDate());
        }
        vo.setAccrualMonth(entry.getAccrualMonth());
        vo.setWarehouseCode(entry.getWarehouseCode());
        vo.setCountry(entry.getCountry());
        vo.setCurrency(entry.getCurrency());
        vo.setChannel(entry.getChannel());
        vo.setStoreCode(entry.getStoreCode());
        vo.setBizTypeLevel1(entry.getBizTypeLevel1());
        vo.setBizTypeLevel2(entry.getBizTypeLevel2());
        vo.setBizTypeLevel3(entry.getBizTypeLevel3());
        vo.setSystemOutboundNo(entry.getSystemOutboundNo());
        vo.setOverseasOrderNo(entry.getOverseasOrderNo());
        vo.setPlatformOrderNo(entry.getPlatformOrderNo());
        vo.setIsa(entry.getIsa());
        vo.setBizDocNo(entry.getBizDocNo());
        vo.setRemark(entry.getRemark());
        vo.setAccrualFlag(entry.getAccrualFlag());
        vo.setInvalidFlag(entry.getInvalidFlag());
        vo.setTotalAmount(entry.getTotalAmount());
        vo.setCreatedBy(entry.getCreatedBy());
        if (entry.getCreatedTime() != null) {
            vo.setCreatedTime(entry.getCreatedTime().toInstant().atZone(ZoneId.systemDefault()).toLocalDateTime());
        }
        vo.setUpdatedBy(entry.getUpdatedBy());
        if (entry.getUpdatedTime() != null) {
            vo.setUpdatedTime(entry.getUpdatedTime().toInstant().atZone(ZoneId.systemDefault()).toLocalDateTime());
        }

        List<String> arrayList = Lists.newArrayList();
        if (StringUtils.isNotBlank(entry.getBizTypeLevel1())) {
            arrayList.add(entry.getBizTypeLevel1());
        }
        if (StringUtils.isNotBlank(entry.getBizTypeLevel2())) {
            arrayList.add(entry.getBizTypeLevel2());
        }
        if (StringUtils.isNotBlank(entry.getBizTypeLevel3())) {
            arrayList.add(entry.getBizTypeLevel3());
        }
        vo.setBizTypeList(arrayList);

        List<ManualEntryDetailVO.ManualEntryDetailItemVO> detailVOList = details.stream().map(detail -> {
            ManualEntryDetailVO.ManualEntryDetailItemVO itemVO = new ManualEntryDetailVO.ManualEntryDetailItemVO();
            itemVO.setDetailId(detail.getDetailId());
            itemVO.setLineNo(detail.getLineNo());
            itemVO.setOverseasSku(detail.getOverseasSku());
            itemVO.setItemCode(detail.getItemCode());
            itemVO.setModel(detail.getModel());
            itemVO.setFeeTypeLevel1(detail.getFeeTypeLevel1());
            itemVO.setFeeTypeLevel2(detail.getFeeTypeLevel2());
            itemVO.setFeeTypeLevel3(detail.getFeeTypeLevel3());
            itemVO.setQuantity(detail.getQuantity());
            itemVO.setUnit(detail.getUnit());
            itemVO.setUnitPrice(detail.getUnitPrice());
            itemVO.setAmount(detail.getAmount());
            itemVO.setRemark(detail.getRemark());
            List<ManualEntryDetailVO.ManualEntryAttachmentVO> attachmentVOList = attachments.stream()
                    .filter(att -> Objects.equals(att.getDetailId(), detail.getDetailId()))
                    .map(att -> {
                        ManualEntryDetailVO.ManualEntryAttachmentVO attachmentVO = new ManualEntryDetailVO.ManualEntryAttachmentVO();
                        attachmentVO.setAttachmentId(att.getFileId());
                        attachmentVO.setFileName(att.getFileName());
                        attachmentVO.setFileUrl(att.getFileUrl());
                        attachmentVO.setFileType(att.getFileType());
                        attachmentVO.setFileSize(att.getFileSize());
                        return attachmentVO;
                    }).collect(Collectors.toList());
            itemVO.setAttachments(attachmentVOList);
            return itemVO;
        }).collect(Collectors.toList());

        vo.setDetails(detailVOList);
        return vo;
    }
}

