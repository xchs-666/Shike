package com.shike.admin.dto;

import java.util.List;

public record TrendsData(
        List<TrendPoint> registration,
        List<TrendPoint> activeUsers,
        List<TrendPoint> records,
        List<TrendPoint> recognition,
        List<TrendPoint> consult
) {
}
