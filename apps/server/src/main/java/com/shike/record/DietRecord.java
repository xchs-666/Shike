package com.shike.record;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("diet_record")
public class DietRecord {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private Long foodId;
    private String recognitionId;
    private String clientRequestId;
    private String foodName;
    private BigDecimal grams;
    private String mealType;
    private LocalDateTime recordedAt;
    private LocalDate recordedDate;
    @TableField("calorie_per_100g")
    private BigDecimal caloriePer100g;

    @TableField("protein_per_100g")
    private BigDecimal proteinPer100g;

    @TableField("carbs_per_100g")
    private BigDecimal carbsPer100g;

    @TableField("fat_per_100g")
    private BigDecimal fatPer100g;
    private BigDecimal calories;
    private BigDecimal proteinG;
    private BigDecimal carbsG;
    private BigDecimal fatG;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
