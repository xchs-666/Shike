package com.shike.record;

import com.shike.auth.security.AuthPrincipal;
import com.shike.common.api.ApiResponse;
import com.shike.record.dto.RecordCreateRequest;
import com.shike.record.dto.RecordListData;
import com.shike.record.dto.RecordResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/records")
@RequiredArgsConstructor
@Validated
public class RecordController {

    private final RecordService recordService;

    @GetMapping
    public ApiResponse<RecordListData> list(
            @AuthenticationPrincipal AuthPrincipal principal,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate date,
            @RequestParam(defaultValue = "1") @Min(1) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size
    ) {
        return ApiResponse.ok(recordService.list(principal.userId(), date, page, size));
    }

    @PostMapping
    public ApiResponse<RecordResponse> create(
            @AuthenticationPrincipal AuthPrincipal principal,
            @Valid @RequestBody RecordCreateRequest request
    ) {
        return ApiResponse.ok(recordService.create(principal.userId(), request));
    }
}
