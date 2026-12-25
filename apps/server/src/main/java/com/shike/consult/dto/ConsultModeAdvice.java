package com.shike.consult.dto;

import com.shike.profile.GoalType;

import java.util.List;

public record ConsultModeAdvice(
        GoalType mode,
        String title,
        boolean available,
        Integer targetCalories,
        Integer intakeGapKcal,
        Integer overTargetKcal,
        Integer exerciseBurnTargetKcal,
        String summary,
        String weeklyPlan,
        List<ExerciseRecommendation> exercises
) {
}
