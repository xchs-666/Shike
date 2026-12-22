package com.shike.recognition;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("recognition_log")
public class RecognitionLog {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String recognitionId;
    private Long userId;
    private String imageHash;
    private String candidatesJson;
    private Integer cached;
    private String status;
    private String errorCode;
    private Integer latencyMs;
    private Integer selectedCandidateIndex;
    private Long selectedFoodId;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
