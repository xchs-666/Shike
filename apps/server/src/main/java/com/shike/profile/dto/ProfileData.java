package com.shike.profile.dto;

import com.shike.profile.Gender;
import com.shike.profile.GoalType;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ProfileData(
        Gender gender,
        LocalDate birthDate,
        BigDecimal heightCm,
        BigDecimal weightKg,
        Integer activityLevel,
        GoalType goalType,
        boolean profileComplete
) {
}
