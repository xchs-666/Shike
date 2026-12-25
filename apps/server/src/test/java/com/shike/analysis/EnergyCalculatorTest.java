package com.shike.analysis;

import com.shike.profile.Gender;
import com.shike.profile.GoalType;
import com.shike.profile.dto.ProfileData;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EnergyCalculatorTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 22);
    private final EnergyCalculator calculator = new EnergyCalculator();

    @Test
    void calculatesMaleBmrTdeeAndMaintainTargets() {
        ProfileData profile = profile(Gender.MALE, LocalDate.of(2004, 1, 1),
                "175.0", "70.0", 3, GoalType.MAINTAIN, true);

        EnergyResult result = calculator.calculate(profile, TODAY);

        assertEquals(new BigDecimal("1688.8"), result.bmr());
        assertEquals(new BigDecimal("2617.6"), result.tdee());
        assertEquals(2618, result.recommendedCalories());
        assertEquals(new BigDecimal("130.9"), result.proteinGrams());
        assertEquals(new BigDecimal("327.3"), result.carbsGrams());
        assertEquals(new BigDecimal("87.3"), result.fatGrams());
        assertTrue(result.profileComplete());
        assertFalse(result.calorieFloorApplied());
    }

    @Test
    void calculatesFemaleLoseTargets() {
        ProfileData profile = profile(Gender.FEMALE, LocalDate.of(2005, 6, 15),
                "165.0", "55.0", 2, GoalType.LOSE, true);

        EnergyResult result = calculator.calculate(profile, TODAY);

        assertEquals(new BigDecimal("1315.3"), result.bmr());
        assertEquals(new BigDecimal("1808.5"), result.tdee());
        assertEquals(1508, result.recommendedCalories());
        assertEquals(new BigDecimal("75.4"), result.proteinGrams());
        assertEquals(new BigDecimal("188.5"), result.carbsGrams());
        assertEquals(new BigDecimal("50.3"), result.fatGrams());
        assertTrue(result.profileComplete());
        assertFalse(result.calorieFloorApplied());
    }

    @Test
    void appliesFemaleCalorieFloorForAggressiveDeficit() {
        ProfileData profile = profile(Gender.FEMALE, LocalDate.of(2001, 12, 22),
                "150.0", "40.0", 1, GoalType.LOSE, true);

        EnergyResult result = calculator.calculate(profile, TODAY);

        assertEquals(new BigDecimal("1051.5"), result.bmr());
        assertEquals(new BigDecimal("1261.8"), result.tdee());
        assertEquals(1200, result.recommendedCalories());
        assertEquals(new BigDecimal("60.0"), result.proteinGrams());
        assertEquals(new BigDecimal("150.0"), result.carbsGrams());
        assertEquals(new BigDecimal("40.0"), result.fatGrams());
        assertTrue(result.calorieFloorApplied());
    }

    @Test
    void addsCaloriesForGainGoal() {
        ProfileData profile = profile(Gender.MALE, LocalDate.of(2006, 12, 22),
                "180.0", "80.0", 5, GoalType.GAIN, true);

        EnergyResult result = calculator.calculate(profile, TODAY);

        assertEquals(new BigDecimal("1830.0"), result.bmr());
        assertEquals(new BigDecimal("3477.0"), result.tdee());
        assertEquals(3777, result.recommendedCalories());
        assertFalse(result.calorieFloorApplied());
    }

    @Test
    void usesAgeBeforeBirthday() {
        ProfileData profile = profile(Gender.MALE, LocalDate.of(2004, 12, 31),
                "175.0", "70.0", 1, GoalType.MAINTAIN, true);

        EnergyResult result = calculator.calculate(profile, TODAY);

        // 2026-12-22 尚未到 22 岁生日，按 21 岁计算。
        assertEquals(new BigDecimal("1693.8"), result.bmr());
        assertEquals(new BigDecimal("2032.5"), result.tdee());
    }

    @Test
    void returnsIncompleteWhenProfileIsNotComplete() {
        ProfileData profile = profile(Gender.UNKNOWN, null,
                null, null, 1, GoalType.MAINTAIN, false);

        EnergyResult result = calculator.calculate(profile, TODAY);

        assertFalse(result.profileComplete());
        assertNull(result.bmr());
        assertNull(result.tdee());
        assertNull(result.recommendedCalories());
        assertNull(result.proteinGrams());
        assertNull(result.carbsGrams());
        assertNull(result.fatGrams());
        assertFalse(result.calorieFloorApplied());
    }

    @Test
    void calculatesTargetForEachGoalWithoutChangingBmrOrTdee() {
        ProfileData profile = profile(Gender.MALE, LocalDate.of(2004, 1, 1),
                "175.0", "70.0", 3, GoalType.MAINTAIN, true);

        EnergyResult maintain = calculator.calculate(profile, TODAY, GoalType.MAINTAIN);
        EnergyResult lose = calculator.calculate(profile, TODAY, GoalType.LOSE);
        EnergyResult gain = calculator.calculate(profile, TODAY, GoalType.GAIN);

        assertEquals(2618, maintain.recommendedCalories());
        assertEquals(2318, lose.recommendedCalories());
        assertEquals(2918, gain.recommendedCalories());
        assertEquals(maintain.bmr(), lose.bmr());
        assertEquals(maintain.tdee(), gain.tdee());
    }

    private ProfileData profile(
            Gender gender,
            LocalDate birthDate,
            String heightCm,
            String weightKg,
            int activityLevel,
            GoalType goalType,
            boolean complete
    ) {
        return new ProfileData(
                gender,
                birthDate,
                heightCm == null ? null : new BigDecimal(heightCm),
                weightKg == null ? null : new BigDecimal(weightKg),
                activityLevel,
                goalType,
                complete
        );
    }
}
