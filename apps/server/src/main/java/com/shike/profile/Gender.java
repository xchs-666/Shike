package com.shike.profile;

/**
 * 性别。API 使用枚举名，数据库 user_profile.gender 使用 0/1/2。
 */
public enum Gender {
    UNKNOWN(0),
    MALE(1),
    FEMALE(2);

    private final int dbValue;

    Gender(int dbValue) {
        this.dbValue = dbValue;
    }

    public int dbValue() {
        return dbValue;
    }

    public static Gender fromDb(Integer value) {
        if (value == null) {
            return UNKNOWN;
        }
        for (Gender gender : values()) {
            if (gender.dbValue == value) {
                return gender;
            }
        }
        return UNKNOWN;
    }
}
