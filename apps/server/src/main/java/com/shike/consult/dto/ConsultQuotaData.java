package com.shike.consult.dto;

import java.time.LocalDate;

public record ConsultQuotaData(
        LocalDate date,
        int limit,
        int used,
        int remaining,
        boolean unlimited
) {
}
