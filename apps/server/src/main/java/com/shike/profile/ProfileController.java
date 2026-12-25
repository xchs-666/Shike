package com.shike.profile;

import com.shike.auth.security.AuthPrincipal;
import com.shike.common.api.ApiResponse;
import com.shike.profile.dto.ProfileData;
import com.shike.profile.dto.ProfileUpsertRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/profile")
@RequiredArgsConstructor
public class ProfileController {

    private final ProfileService profileService;

    @GetMapping
    public ApiResponse<ProfileData> get(@AuthenticationPrincipal AuthPrincipal principal) {
        return ApiResponse.ok(profileService.get(principal.userId()));
    }

    @PutMapping
    public ApiResponse<ProfileData> save(
            @AuthenticationPrincipal AuthPrincipal principal,
            @Valid @RequestBody ProfileUpsertRequest request
    ) {
        return ApiResponse.ok(profileService.save(principal.userId(), request));
    }
}
