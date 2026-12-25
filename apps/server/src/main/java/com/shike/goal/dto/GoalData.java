package com.shike.goal.dto;

import com.shike.goal.TargetMode;

import java.math.BigDecimal;

public record GoalData(
        TargetMode targetMode,
        NutritionTargets targets,
        NutritionTargets recommended,
        BigDecimal bmr,
        BigDecimal tdee,
        boolean profileComplete,
        boolean calorieFloorApplied
) {
}
