package com.shike.admin.dto;

import java.util.List;

public record SegmentsData(
        List<SegmentItem> gender,
        List<SegmentItem> age,
        List<SegmentItem> goal,
        List<SegmentItem> feedbackStatus
) {
}
