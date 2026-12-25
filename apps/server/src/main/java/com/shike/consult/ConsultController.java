package com.shike.consult;

import com.shike.auth.security.AuthPrincipal;
import com.shike.common.api.ApiResponse;
import com.shike.consult.dto.ConsultAdvice;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/consult")
@RequiredArgsConstructor
public class ConsultController {

    private final NutritionistService nutritionistService;

    @GetMapping("/advice")
    public ApiResponse<ConsultAdvice> advice(@AuthenticationPrincipal AuthPrincipal principal) {
        return ApiResponse.ok(nutritionistService.getAdvice(principal.userId()));
    }
}
