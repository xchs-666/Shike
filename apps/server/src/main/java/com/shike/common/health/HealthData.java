package com.shike.common.health;

import java.time.OffsetDateTime;

public record HealthData(String status, OffsetDateTime time) {
}
