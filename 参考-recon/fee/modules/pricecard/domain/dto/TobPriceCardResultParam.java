package org.bsq.tms.fee.modules.pricecard.domain.dto;

import lombok.Data;

import java.util.List;

@Data
public class TobPriceCardResultParam {

    private List<TobPriceCardCalculateResultDTO> resultList;

}
