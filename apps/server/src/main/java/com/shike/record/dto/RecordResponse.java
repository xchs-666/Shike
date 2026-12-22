package com.shike.record.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;

public record RecordResponse(
        Long id,
        Long foodId,
        String recognitionId,
        String foodName,
        BigDecimal grams,
        String mealType,
        OffsetDateTime recordedAt,
        LocalDate recordedDate,
        BigDecimal caloriePer100g,
        BigDecimal proteinPer100g,
        BigDecimal carbsPer100g,
        BigDecimal fatPer100g,
        BigDecimal calories,
        BigDecimal proteinG,
        BigDecimal carbsG,
        BigDecimal fatG,
        OffsetDateTime createdAt
) {
}
