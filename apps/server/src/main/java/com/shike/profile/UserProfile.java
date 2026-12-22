package com.shike.profile;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("user_profile")
public class UserProfile {

    @TableId(value = "user_id", type = IdType.INPUT)
    private Long userId;
    private Integer gender;

    /**
     * 允许用户清除出生日期，因此更新时必须把 null 也写回数据库。
     */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private LocalDate birthDate;
    private BigDecimal heightCm;
    private BigDecimal weightKg;
    private Integer activityLevel;
    private Integer goalType;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
