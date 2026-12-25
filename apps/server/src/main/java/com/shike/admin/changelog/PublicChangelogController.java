package com.shike.admin.changelog;

import com.shike.admin.dto.ChangelogListData;
import com.shike.common.api.ApiResponse;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/changelog")
@RequiredArgsConstructor
@Validated
public class PublicChangelogController {

    private final ChangelogService changelogService;

    @GetMapping
    public ApiResponse<ChangelogListData> list(
            @RequestParam(required = false) Boolean published,
            @RequestParam(defaultValue = "1") @Min(1) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size
    ) {
        return ApiResponse.ok(changelogService.publicList(page, size, published));
    }
}
