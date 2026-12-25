package com.shike.common.audit;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("operation_log")
public class OperationLog {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long operatorId;
    private String operatorName;
    private String module;
    private String action;
    private String method;
    private String path;
    private String ip;
    private String userAgent;
    private String params;
    private String status;
    private String errorMessage;
    private Integer costMs;
    private LocalDateTime createdAt;
}
