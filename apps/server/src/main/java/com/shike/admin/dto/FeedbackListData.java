package com.shike.admin.dto;

import java.util.List;

public record FeedbackListData(
        List<FeedbackItem> items,
        long total,
        int page,
        int size
) {
}
