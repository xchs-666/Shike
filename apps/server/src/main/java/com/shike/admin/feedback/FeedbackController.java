package com.shike.admin.feedback;

import com.shike.admin.dto.FeedbackCreateRequest;
import com.shike.admin.dto.MyFeedbackItem;
import com.shike.admin.dto.MyFeedbackListData;
import com.shike.auth.security.AuthPrincipal;
import com.shike.common.api.ApiResponse;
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
@RequestMapping("/api/feedback")
@RequiredArgsConstructor
@Validated
public class FeedbackController {

    private final FeedbackService feedbackService;

    @PostMapping
    public ApiResponse<MyFeedbackItem> submit(
            @AuthenticationPrincipal AuthPrincipal principal,
            @Valid @RequestBody FeedbackCreateRequest request
    ) {
        return ApiResponse.ok(feedbackService.submit(principal.userId(), request));
    }

    @GetMapping("/my")
    public ApiResponse<MyFeedbackListData> my(
            @AuthenticationPrincipal AuthPrincipal principal,
            @RequestParam(defaultValue = "1") @Min(1) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size
    ) {
        return ApiResponse.ok(feedbackService.myList(principal.userId(), page, size));
    }
}
