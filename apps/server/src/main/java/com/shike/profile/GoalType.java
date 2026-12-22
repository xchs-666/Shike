package com.shike.profile;

/**
 * 目标类型。API 使用枚举名，数据库 user_profile.goal_type 使用 1/2/3。
 */
public enum GoalType {
    LOSE(1),
    MAINTAIN(2),
    GAIN(3);

    private final int dbValue;

    GoalType(int dbValue) {
        this.dbValue = dbValue;
    }

    public int dbValue() {
        return dbValue;
    }

    public static GoalType fromDb(Integer value) {
        if (value == null) {
            return MAINTAIN;
        }
        for (GoalType goalType : values()) {
            if (goalType.dbValue == value) {
                return goalType;
            }
        }
        return MAINTAIN;
    }
}
