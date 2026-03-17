package org.bsq.tms.fee.modules.accrual.domain.vo;

import java.util.LinkedHashMap;

import com.baomidou.mybatisplus.core.metadata.IPage;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * @Author：qh --- @Date：2025/11/20 17:11
 */
@Data
public class AccrualPageVO {

    @Schema(description = "分页结果")
    IPage<AccrualSnapshotListVO> page;

    @Schema(description = "统计结果")
    LinkedHashMap<String, Object> summaryResult;
}
