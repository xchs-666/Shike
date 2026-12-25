package com.shike.admin.feedback;

import com.shike.admin.dto.FeedbackDetailData;
import com.shike.admin.dto.FeedbackListData;
import com.shike.admin.dto.FeedbackReplyRequest;
import com.shike.admin.dto.FeedbackStatusRequest;
import com.shike.auth.security.AuthPrincipal;
import com.shike.common.api.ApiResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/feedback")
@RequiredArgsConstructor
@Validated
public class AdminFeedbackController {

    private final FeedbackService feedbackService;

    @GetMapping
    public ApiResponse<FeedbackListData> list(
            @RequestParam(defaultValue = "1") @Min(1) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String keyword
    ) {
        return ApiResponse.ok(feedbackService.adminList(page, size, status, category, keyword));
    }

    @GetMapping("/{id}")
    public ApiResponse<FeedbackDetailData> detail(@PathVariable Long id) {
        return ApiResponse.ok(feedbackService.detail(id));
    }

    @PutMapping("/{id}/reply")
    public ApiResponse<FeedbackDetailData> reply(
            @PathVariable Long id,
            @AuthenticationPrincipal AuthPrincipal principal,
            @Valid @RequestBody FeedbackReplyRequest request
    ) {
        return ApiResponse.ok(feedbackService.reply(id, request.reply(), principal.userId()));
    }

    @PutMapping("/{id}/status")
    public ApiResponse<FeedbackDetailData> updateStatus(
            @PathVariable Long id,
            @Valid @RequestBody FeedbackStatusRequest request
    ) {
        return ApiResponse.ok(feedbackService.updateStatus(id, request.status()));
    }
}
