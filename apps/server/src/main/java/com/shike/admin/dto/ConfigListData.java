package com.shike.admin.dto;

import java.util.List;

public record ConfigListData(
        List<ConfigItem> items,
        List<String> categories
) {
}
