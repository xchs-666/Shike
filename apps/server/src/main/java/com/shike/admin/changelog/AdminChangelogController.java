package com.shike.admin.changelog;

import com.shike.admin.dto.ChangelogItem;
import com.shike.admin.dto.ChangelogListData;
import com.shike.admin.dto.ChangelogPublishRequest;
import com.shike.admin.dto.ChangelogSaveRequest;
import com.shike.auth.security.AuthPrincipal;
import com.shike.common.api.ApiResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/changelogs")
@RequiredArgsConstructor
@Validated
public class AdminChangelogController {

    private final ChangelogService changelogService;

    @GetMapping
    public ApiResponse<ChangelogListData> list(
            @RequestParam(defaultValue = "1") @Min(1) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @RequestParam(required = false) Boolean published
    ) {
        return ApiResponse.ok(changelogService.adminList(page, size, published));
    }

    @PostMapping
    public ApiResponse<ChangelogItem> create(
            @AuthenticationPrincipal AuthPrincipal principal,
            @Valid @RequestBody ChangelogSaveRequest request
    ) {
        return ApiResponse.ok(changelogService.create(request, principal.userId()));
    }

    @PutMapping("/{id}")
    public ApiResponse<ChangelogItem> update(
            @PathVariable Long id,
            @Valid @RequestBody ChangelogSaveRequest request
    ) {
        return ApiResponse.ok(changelogService.update(id, request));
    }

    @PutMapping("/{id}/publish")
    public ApiResponse<ChangelogItem> publish(
            @PathVariable Long id,
            @Valid @RequestBody ChangelogPublishRequest request
    ) {
        return ApiResponse.ok(changelogService.publish(id, request.published()));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        changelogService.delete(id);
        return ApiResponse.ok(null);
    }
}
