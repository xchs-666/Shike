package com.shike.common.health;

import com.shike.common.api.ApiResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.OffsetDateTime;
import java.time.ZoneId;

@RestController
@RequestMapping("/api")
public class HealthController {

    private static final ZoneId APP_ZONE = ZoneId.of("Asia/Shanghai");

    @GetMapping("/health")
    public ApiResponse<HealthData> health() {
        return ApiResponse.ok(new HealthData("UP", OffsetDateTime.now(APP_ZONE)));
    }
}
