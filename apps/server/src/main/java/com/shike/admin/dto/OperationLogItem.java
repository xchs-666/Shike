package com.shike.admin.dto;

import java.time.OffsetDateTime;

public record OperationLogItem(
        Long id,
        Long operatorId,
        String operatorName,
        String module,
        String action,
        String method,
        String path,
        String ip,
        String params,
        String status,
        String errorMessage,
        Integer costMs,
        OffsetDateTime createdAt
) {
}
