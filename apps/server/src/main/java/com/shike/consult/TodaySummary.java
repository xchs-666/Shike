package com.shike.consult;

import com.shike.goal.dto.NutritionTargets;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * 注入 LLM 的当日上下文，同时原样写入 consult_log.context_json。
 */
public record TodaySummary(
        LocalDate date,
        int recordCount,
        NutritionTargets targets,
        Intake intake,
        List<Meal> meals,
        DataCompleteness dataCompleteness,
        ProfileSummary profile
) {

    public record Intake(
            BigDecimal calories,
            BigDecimal protein,
            BigDecimal carbs,
            BigDecimal fat
    ) {
    }

    public record Meal(
            String mealType,
            List<FoodItem> items
    ) {
    }

    public record FoodItem(
            String name,
            BigDecimal grams,
            BigDecimal calories,
            BigDecimal protein,
            BigDecimal carbs,
            BigDecimal fat,
            String time
    ) {
    }

    public record DataCompleteness(boolean hasMissingMacros) {
    }

    public record ProfileSummary(
            boolean profileComplete,
            String goalType,
            BigDecimal weightKg,
            Integer activityLevel,
            BigDecimal bmr,
            BigDecimal tdee
    ) {
    }
}
