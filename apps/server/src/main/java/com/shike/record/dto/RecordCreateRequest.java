package com.shike.record.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

public record RecordCreateRequest(
        @NotNull(message = "clientRequestId 不能为空")
        UUID clientRequestId,
        Long foodId,
        UUID recognitionId,
        @Min(value = 0, message = "candidateIndex 不能小于 0")
        Integer candidateIndex,
        @NotNull(message = "克数不能为空")
        @DecimalMin(value = "0.1", message = "克数必须大于 0")
        @DecimalMax(value = "5000", message = "克数不能超过 5000")
        BigDecimal grams,
        @NotBlank(message = "餐次不能为空")
        @Pattern(regexp = "BREAKFAST|LUNCH|DINNER|SNACK", message = "餐次不合法")
        String mealType,
        @NotNull(message = "记录时间不能为空")
        OffsetDateTime recordedAt
) {
}
