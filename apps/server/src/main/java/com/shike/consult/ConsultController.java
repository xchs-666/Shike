package com.shike.consult;

import com.shike.auth.security.AuthPrincipal;
import com.shike.common.api.ApiResponse;
import com.shike.consult.dto.ConsultAdvice;
import com.shike.consult.dto.ConsultData;
import com.shike.consult.dto.ConsultHistoryData;
import com.shike.consult.dto.ConsultQuotaData;
import com.shike.consult.dto.ConsultRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/consult")
@RequiredArgsConstructor
@Validated
public class ConsultController {

    private final NutritionistService nutritionistService;
    private final ConsultService consultService;

    @GetMapping("/advice")
    public ApiResponse<ConsultAdvice> advice(@AuthenticationPrincipal AuthPrincipal principal) {
        return ApiResponse.ok(nutritionistService.getAdvice(principal.userId()));
    }

    @PostMapping
    public ApiResponse<ConsultData> chat(
            @AuthenticationPrincipal AuthPrincipal principal,
            @Valid @RequestBody ConsultRequest request
    ) {
        return ApiResponse.ok(consultService.chat(principal.userId(), principal.isAdmin(), request));
    }

    @PostMapping("/nutrition-gaps")
    public ApiResponse<ConsultData> nutritionGaps(@AuthenticationPrincipal AuthPrincipal principal) {
        return ApiResponse.ok(consultService.nutritionGaps(principal.userId(), principal.isAdmin()));
    }

    @GetMapping("/quota")
    public ApiResponse<ConsultQuotaData> quota(@AuthenticationPrincipal AuthPrincipal principal) {
        return ApiResponse.ok(consultService.quota(principal.userId(), principal.isAdmin()));
    }

    @GetMapping("/history")
    public ApiResponse<ConsultHistoryData> history(
            @AuthenticationPrincipal AuthPrincipal principal,
            @RequestParam(defaultValue = "1") @Min(1) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size
    ) {
        return ApiResponse.ok(consultService.history(principal.userId(), page, size));
    }
}
