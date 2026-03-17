package org.bsq.tms.fee.modules.reconciliation.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.bsq.tms.fee.modules.reconciliation.domain.dto.ReconNoteRow;

@Mapper
public interface ReconNoteMapper {

    ReconNoteRow selectBillNote(@Param("id") Long id);

    ReconNoteRow selectAccrualNote(@Param("id") Long id);

    int updateBillNote(@Param("id") Long id, @Param("note") String note);

    int updateAccrualNote(@Param("id") Long id, @Param("note") String note);
}

