package com.shike.profile.dto;

import com.shike.profile.Gender;
import com.shike.profile.GoalType;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ProfileUpsertRequest(
        @NotNull(message = "性别不能为空")
        Gender gender,

        @PastOrPresent(message = "出生日期不能晚于今天")
        LocalDate birthDate,

        @NotNull(message = "身高不能为空")
        @DecimalMin(value = "50", message = "身高应在 50-250cm 之间")
        @DecimalMax(value = "250", message = "身高应在 50-250cm 之间")
        BigDecimal heightCm,

        @NotNull(message = "体重不能为空")
        @DecimalMin(value = "20", message = "体重应在 20-300kg 之间")
        @DecimalMax(value = "300", message = "体重应在 20-300kg 之间")
        BigDecimal weightKg,

        @NotNull(message = "活动水平不能为空")
        @Min(value = 1, message = "活动水平应为 1-5")
        @Max(value = 5, message = "活动水平应为 1-5")
        Integer activityLevel,

        @NotNull(message = "目标类型不能为空")
        GoalType goalType
) {
}
