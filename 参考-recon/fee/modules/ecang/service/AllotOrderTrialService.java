package org.bsq.tms.fee.modules.ecang.service;

public interface AllotOrderTrialService {

    void pullEcangAllotOrderTrialResult(String startTime, String endTime, Integer page, int successCount);

}
