package com.shike.goal.dto;

import com.shike.goal.TargetMode;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record GoalUpsertRequest(
        @NotNull(message = "目标模式不能为空")
        TargetMode targetMode,

        @Min(value = 800, message = "每日热量目标应在 800-6000 kcal 之间")
        @Max(value = 6000, message = "每日热量目标应在 800-6000 kcal 之间")
        Integer dailyCalorieTarget,

        @DecimalMin(value = "0.1", message = "蛋白质目标应大于 0")
        @DecimalMax(value = "1000.0", message = "蛋白质目标不能超过 1000g")
        BigDecimal proteinTarget,

        @DecimalMin(value = "0.1", message = "碳水目标应大于 0")
        @DecimalMax(value = "1000.0", message = "碳水目标不能超过 1000g")
        BigDecimal carbsTarget,

        @DecimalMin(value = "0.1", message = "脂肪目标应大于 0")
        @DecimalMax(value = "1000.0", message = "脂肪目标不能超过 1000g")
        BigDecimal fatTarget
) {
}
