package com.shike.admin.dto;

import java.util.List;

public record AdminUserPageData(List<AdminUserItem> items, long total, int page, int size) {
}
