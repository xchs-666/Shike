package com.shike.goal;

import com.shike.auth.security.AuthPrincipal;
import com.shike.common.api.ApiResponse;
import com.shike.goal.dto.GoalData;
import com.shike.goal.dto.GoalUpsertRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/goals")
@RequiredArgsConstructor
public class GoalController {

    private final GoalService goalService;

    @GetMapping
    public ApiResponse<GoalData> get(@AuthenticationPrincipal AuthPrincipal principal) {
        return ApiResponse.ok(goalService.get(principal.userId()));
    }

    @PutMapping
    public ApiResponse<GoalData> save(
            @AuthenticationPrincipal AuthPrincipal principal,
            @Valid @RequestBody GoalUpsertRequest request
    ) {
        return ApiResponse.ok(goalService.save(principal.userId(), request));
    }
}
