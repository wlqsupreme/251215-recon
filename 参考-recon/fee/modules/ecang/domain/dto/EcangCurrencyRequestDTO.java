package org.bsq.tms.fee.modules.ecang.domain.dto;

import com.alibaba.fastjson2.annotation.JSONField;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

/**
 * @Author：qh --- @Date：2025/11/6  9:04
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class EcangCurrencyRequestDTO extends EcangBaseRequestDTO {

    @JSONField(name = "start_day")
    private String startDay;

    @JSONField(name = "end_day")
    private String endDay;

    @JSONField(name = "currency_list")
    private List<Currency> currency;

    @Data
    public static class Currency {

        private String currency;

        @JSONField(name = "currency_rate")
        private String currencyRate;

    }
}
