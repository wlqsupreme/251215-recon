package org.bsq.tms.fee.modules.reconciliation.service.impl;

import com.alibaba.fastjson.JSON;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.common.service.IOperationLogSaveService;
import org.bsq.tms.fee.modules.reconciliation.domain.dto.ReconCompareDTO;
import org.bsq.tms.fee.modules.reconciliation.domain.dto.ReconNoteRow;
import org.bsq.tms.fee.modules.reconciliation.domain.dto.ReconNoteSaveRequest;
import org.bsq.tms.fee.modules.reconciliation.domain.enums.ReconPerspective;
import org.bsq.tms.fee.modules.reconciliation.domain.vo.StorageBillImportConfigDownloadVO;
import org.bsq.tms.fee.modules.reconciliation.mapper.ReconNoteMapper;
import org.bsq.tms.fee.modules.reconciliation.service.ReconNoteService;
import org.jeecg.bestqi.UserContext;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

import static org.bsq.tms.fee.common.enums.BusinessLogTypeEnum.*;

/**
 * 对账备注服务实现（落库）
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ReconNoteServiceImpl implements ReconNoteService {

    private final ReconNoteMapper reconNoteMapper;
    private final IOperationLogSaveService operationLogSaveService;


    @Override
    public StorageBillImportConfigDownloadVO.ReconNoteVO getNote(ReconPerspective perspective, Long id) {
        ReconNoteRow row = selectRow(perspective, id);
        if (row == null) {
            return null;
        }
        return new StorageBillImportConfigDownloadVO.ReconNoteVO(row.getId(), perspective, row.getNote(), row.getUpdatedBy(), row.getUpdatedTime());
    }

    @Override
    public void saveNote(ReconNoteSaveRequest request) {
        ReconNoteRow oldRow = selectRow(request.perspective(), request.id());
        String oldNote = oldRow == null ? null : oldRow.getNote();
        String newNote = request.note();

        boolean changed = !Objects.equals(oldNote, newNote);

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("op", "修改对账备注");
        payload.put("perspective", request.perspective());
        payload.put("id", request.id());
        payload.put("oldNote", oldNote);
        payload.put("newNote", newNote);
        payload.put("changed", changed);
        String requestJson = JSON.toJSONString(payload);
        log.info("修改对账备注 userId:{} request:{}", UserContext.getCurrentFeiShuUserId(), requestJson);

        //变更前的对象
        ReconCompareDTO beforeDto = new ReconCompareDTO();
        beforeDto.setReconBillViewId(request.id());
        beforeDto.setNote(oldNote);
        //变更后的对象
        ReconCompareDTO afterDto = new ReconCompareDTO();
        afterDto.setReconBillViewId(request.id());
        afterDto.setNote(newNote);
        // 不做乐观锁；最后一次保存覆盖。允许写入空字符串 ""（由上层校验保证 note 非 null）
        int updated = updateRow(request.perspective(), request.id(), newNote);
        if (updated <= 0) {
            throw new IllegalArgumentException("对账记录不存在或更新失败，id=" + request.id() + ", perspective=" + request.perspective());
        }
        //更新日志
        if (request.perspective().equals(ReconPerspective.BILL)) {
            operationLogSaveService.saveOperationLog(RECONCILIATION_BILL.getCode(),
                    request.id(),
                    "账单对账-更新备注",
                    beforeDto,
                    afterDto);
        } else {
            operationLogSaveService.saveOperationLog(RECONCILIATION_ACCRUAL.getCode(),
                    request.id(),
                    "计提对账-更新备注",
                    beforeDto,
                    afterDto);
        }
    }

    private ReconNoteRow selectRow(ReconPerspective perspective, Long id) {
        return switch (perspective) {
            case BILL -> reconNoteMapper.selectBillNote(id);
            case ACCRUAL -> reconNoteMapper.selectAccrualNote(id);
        };
    }

    private int updateRow(ReconPerspective perspective, Long id, String note) {
        return switch (perspective) {
            case BILL -> reconNoteMapper.updateBillNote(id, note);
            case ACCRUAL -> reconNoteMapper.updateAccrualNote(id, note);
        };
    }
}


