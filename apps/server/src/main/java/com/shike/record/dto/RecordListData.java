package com.shike.record.dto;

import java.util.List;

public record RecordListData(
        List<RecordResponse> items,
        long total,
        int page,
        int size
) {
}
