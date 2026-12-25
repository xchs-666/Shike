package com.shike.admin.dto;

import java.util.List;

public record ChangelogListData(
        List<ChangelogItem> items,
        long total,
        int page,
        int size
) {
}
