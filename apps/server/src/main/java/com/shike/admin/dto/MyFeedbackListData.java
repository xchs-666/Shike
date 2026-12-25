package com.shike.admin.dto;

import java.util.List;

public record MyFeedbackListData(
        List<MyFeedbackItem> items,
        long total,
        int page,
        int size
) {
}
