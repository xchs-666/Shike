package com.shike.goal;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("user_goal")
public class UserGoal {

    @TableId(type = IdType.INPUT)
    private Long userId;
    private String targetMode;
    private Integer dailyCalorieTarget;
    private BigDecimal proteinTarget;
    private BigDecimal carbsTarget;
    private BigDecimal fatTarget;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
