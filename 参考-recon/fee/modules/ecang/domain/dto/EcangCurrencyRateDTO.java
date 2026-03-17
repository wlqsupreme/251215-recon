package org.bsq.tms.fee.modules.ecang.domain.dto;

import lombok.Builder;
import lombok.Data;

/**
 * @Author：qh --- @Date：2025/11/10  9:44
 */
@Data
@Builder
public class EcangCurrencyRateDTO {

    private String startDay;

    private String endDay;

    private String currency;

    private String currencyRate;

}
