package com.shike.consult;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("consult_log")
public class ConsultLog {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private String question;
    private String answer;
    private String contextJson;
    private String model;
    private String promptVersion;
    private Integer promptTokens;
    private Integer completionTokens;
    private String status;
    private String errorMessage;
    private LocalDateTime createdAt;
}
