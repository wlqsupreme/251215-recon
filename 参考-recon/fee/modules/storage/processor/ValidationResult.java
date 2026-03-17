package org.bsq.tms.fee.modules.storage.processor;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class ValidationResult {
    private boolean passed;
    private List<String> errorMessages;

    public static ValidationResult pass() {
        return ValidationResult.builder()
                .passed(true)
                .errorMessages(List.of())
                .build();
    }

    public static ValidationResult fail(List<String> errorMessages) {
        return ValidationResult.builder()
                .passed(false)
                .errorMessages(errorMessages)
                .build();
    }
}

