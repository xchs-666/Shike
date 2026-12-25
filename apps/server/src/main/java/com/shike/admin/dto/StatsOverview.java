package com.shike.admin.dto;

public record StatsOverview(
        long totalUsers,
        long newToday,
        long activeToday,
        long onlineNow,
        long totalRecords,
        long totalConsult,
        long recognitionToday,
        long consultToday,
        long pendingFeedback
) {
}
