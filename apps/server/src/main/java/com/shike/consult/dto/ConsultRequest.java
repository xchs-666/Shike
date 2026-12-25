package com.shike.consult.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ConsultRequest(
        @NotBlank(message = "请输入你想咨询的问题")
        @Size(max = 500, message = "问题不能超过 500 字")
        String question
) {
}
