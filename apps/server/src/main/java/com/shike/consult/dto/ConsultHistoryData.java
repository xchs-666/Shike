package com.shike.consult.dto;

import java.util.List;

public record ConsultHistoryData(
        List<ConsultItem> items,
        long total,
        int page,
        int size
) {
}
