package com.shike.analysis;

import java.math.BigDecimal;

/**
 * BMR / TDEE 以及基于目标计算的推荐每日摄入。
 */
public record EnergyResult(
        BigDecimal bmr,
        BigDecimal tdee,
        Integer recommendedCalories,
        BigDecimal proteinGrams,
        BigDecimal carbsGrams,
        BigDecimal fatGrams,
        boolean profileComplete,
        boolean calorieFloorApplied
) {

    public static EnergyResult incomplete() {
        return new EnergyResult(null, null, null, null, null, null, false, false);
    }
}
