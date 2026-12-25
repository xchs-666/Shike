package com.shike.consult.dto;

import java.time.LocalDate;

public record ConsultData(
        String answer,
        LocalDate date,
        int remainingQuota,
        String model
) {
}
