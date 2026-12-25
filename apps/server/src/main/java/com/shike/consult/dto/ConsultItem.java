package com.shike.consult.dto;

import java.time.OffsetDateTime;

public record ConsultItem(
        Long id,
        String question,
        String answer,
        String status,
        OffsetDateTime createdAt
) {
}
