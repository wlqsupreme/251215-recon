package org.bsq.tms.fee.modules.base.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;

@Data
public class BaseChannelShopDTO implements Serializable {

    private static final long serialVersionUID = 1L;
    @Schema(description = "店铺名称")
    private String shopName;
    @Schema(description = "店铺编码")
    private String shopCode;
    @Schema(description = "店铺主体注册公司")
    private String registeredCompany;;
}
