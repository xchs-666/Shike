package com.shike.goal.dto;

import java.math.BigDecimal;

public record NutritionTargets(
        Integer calories,
        BigDecimal protein,
        BigDecimal carbs,
        BigDecimal fat
) {
}
