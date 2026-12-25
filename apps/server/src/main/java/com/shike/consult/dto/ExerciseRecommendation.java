package com.shike.consult.dto;

import com.shike.consult.ExerciseIntensity;
import com.shike.consult.ExerciseKind;

/**
 * 一条可执行的运动建议，消耗量按 MET × 体重 × 时间估算。
 */
public record ExerciseRecommendation(
        String name,
        ExerciseKind kind,
        ExerciseIntensity intensity,
        int durationMinutes,
        int estimatedBurnKcal,
        String frequency,
        String description
) {
}
