package org.bsq.tms.fee.modules.ecang.domain.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@AllArgsConstructor
public class TimeRangeDTO {
    private LocalDateTime startTime;
    private LocalDateTime endTime;
}
