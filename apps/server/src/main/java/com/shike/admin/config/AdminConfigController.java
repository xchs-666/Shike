package com.shike.admin.config;

import com.shike.admin.dto.ConfigItem;
import com.shike.admin.dto.ConfigListData;
import com.shike.admin.dto.ConfigUpdateRequest;
import com.shike.auth.security.AuthPrincipal;
import com.shike.common.api.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/configs")
@RequiredArgsConstructor
public class AdminConfigController {

    private final SystemConfigService systemConfigService;

    @GetMapping
    public ApiResponse<ConfigListData> list() {
        return ApiResponse.ok(systemConfigService.list());
    }

    @PutMapping("/{key}")
    public ApiResponse<ConfigItem> update(
            @PathVariable String key,
            @AuthenticationPrincipal AuthPrincipal principal,
            @Valid @RequestBody ConfigUpdateRequest request
    ) {
        return ApiResponse.ok(systemConfigService.put(key, request.value(), principal.userId()));
    }
}
