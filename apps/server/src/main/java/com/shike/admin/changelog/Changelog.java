package com.shike.admin.changelog;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("changelog")
public class Changelog {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String version;
    private String title;
    private String content;
    private String tags;
    private Integer published;
    private Long createdBy;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
