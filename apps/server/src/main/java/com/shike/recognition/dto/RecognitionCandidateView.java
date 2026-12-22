package com.shike.recognition.dto;

import java.math.BigDecimal;

public record RecognitionCandidateView(
        int index,
        String name,
        BigDecimal probability,
        BigDecimal caloriePer100g,
        BigDecimal proteinPer100g,
        BigDecimal carbsPer100g,
        BigDecimal fatPer100g,
        Long foodId,
        boolean matched
) {
}
