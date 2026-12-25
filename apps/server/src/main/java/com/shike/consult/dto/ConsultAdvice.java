package com.shike.consult.dto;

import com.shike.profile.GoalType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * AI 营养师今日建议。
 *
 * <p>核心口径：intakeMinusBmr = 今日记录食物热量 − 基础代谢 BMR。</p>
 */
public record ConsultAdvice(
        LocalDate date,
        GoalType defaultMode,
        boolean profileComplete,
        boolean hasRecords,
        String message,
        int recordCount,
        BigDecimal intakeCalories,
        BigDecimal bmr,
        BigDecimal tdee,
        BigDecimal weightKg,
        BigDecimal intakeMinusBmr,
        List<ConsultModeAdvice> modes,
        String disclaimer
) {
}
