package com.shike.admin.dto;

import java.util.List;

public record OperationLogPageData(List<OperationLogItem> items, long total, int page, int size) {
}
