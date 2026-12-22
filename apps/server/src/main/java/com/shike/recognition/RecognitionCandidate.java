package com.shike.recognition;

import java.math.BigDecimal;

public record RecognitionCandidate(
        String name,
        BigDecimal probability,
        BigDecimal caloriePer100g,
        BigDecimal proteinPer100g,
        BigDecimal carbsPer100g,
        BigDecimal fatPer100g
) {
}
