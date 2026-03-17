package org.bsq.tms.fee.modules.ecang.domain.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * @Author：qh --- @Date：2025/11/5  18:01
 */
@Data
public class EcangBaseRequestDTO {

    @NotNull(message = "接口方法不能为空")
    private String interfaceMethod;
}
