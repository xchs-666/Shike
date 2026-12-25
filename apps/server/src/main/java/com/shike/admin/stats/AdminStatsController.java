package com.shike.admin.stats;

import com.shike.admin.dto.SegmentsData;
import com.shike.admin.dto.StatsOverview;
import com.shike.admin.dto.TrendsData;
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
@RequestMapping("/api/admin/stats")
@RequiredArgsConstructor
@Validated
public class AdminStatsController {

    private final AdminStatsService adminStatsService;

    @GetMapping("/overview")
    public ApiResponse<StatsOverview> overview() {
        return ApiResponse.ok(adminStatsService.overview());
    }

    @GetMapping("/trends")
    public ApiResponse<TrendsData> trends(
            @RequestParam(defaultValue = "30") @Min(1) @Max(90) int days
    ) {
        return ApiResponse.ok(adminStatsService.trends(days));
    }

    @GetMapping("/segments")
    public ApiResponse<SegmentsData> segments() {
        return ApiResponse.ok(adminStatsService.segments());
    }
}
