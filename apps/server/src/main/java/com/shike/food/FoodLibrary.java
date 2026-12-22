package com.shike.food;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("food_library")
public class FoodLibrary {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String name;
    private String category;
    @TableField("calorie_per_100g")
    private BigDecimal caloriePer100g;

    @TableField("protein_per_100g")
    private BigDecimal proteinPer100g;

    @TableField("carbs_per_100g")
    private BigDecimal carbsPer100g;

    @TableField("fat_per_100g")
    private BigDecimal fatPer100g;
    private String source;
    private String sourceRef;
    private Integer verified;

    @TableField("is_public")
    private Integer isPublic;

    private Long createdBy;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
