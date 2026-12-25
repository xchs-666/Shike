package com.shike.admin.dto;

import lombok.Data;

import java.time.LocalDate;

@Data
public class TrendRow {

    private LocalDate date;
    private Long count;
}
