package com.shike.analysis;

import com.shike.profile.Gender;
import com.shike.profile.GoalType;
import com.shike.profile.dto.ProfileData;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.Period;
import java.time.ZoneId;

/**
 * BMR / TDEE / 推荐能量目标计算。
 *
 * <p>BMR 使用 Mifflin-St Jeor；TDEE = BMR × 活动系数；目标调整与三大营养素比例
 * 遵循 docs/v0.1/食刻_v0.1技术定稿包.md 第 6.2 节。</p>
 */
@Component
public class EnergyCalculator {

    private static final ZoneId APP_ZONE = ZoneId.of("Asia/Shanghai");

    private static final BigDecimal SIX_POINT_TWO_FIVE = new BigDecimal("6.25");
    private static final BigDecimal MALE_CONSTANT = new BigDecimal("5");
    private static final BigDecimal FEMALE_CONSTANT = new BigDecimal("161");
    private static final BigDecimal GOAL_DELTA = new BigDecimal("300");
    private static final BigDecimal MALE_CALORIE_FLOOR = new BigDecimal("1500");
    private static final BigDecimal FEMALE_CALORIE_FLOOR = new BigDecimal("1200");
    private static final BigDecimal PROTEIN_RATIO = new BigDecimal("0.20");
    private static final BigDecimal CARBS_RATIO = new BigDecimal("0.50");
    private static final BigDecimal FAT_RATIO = new BigDecimal("0.30");
    private static final BigDecimal FOUR = new BigDecimal("4");
    private static final BigDecimal NINE = new BigDecimal("9");

    public EnergyResult calculate(ProfileData profile) {
        return calculate(profile, LocalDate.now(APP_ZONE), profile.goalType());
    }

    public EnergyResult calculate(ProfileData profile, LocalDate today) {
        return calculate(profile, today, profile.goalType());
    }

    /**
     * 按指定目标类型计算推荐值。AI 营养师需要同时展示维持 / 减肥 / 增肌三种方案，
     * 因此不能只依赖个人资料里保存的目标类型。
     */
    public EnergyResult calculate(ProfileData profile, LocalDate today, GoalType goalType) {
        if (!isComplete(profile) || goalType == null) {
            return EnergyResult.incomplete();
        }

        int age = Period.between(profile.birthDate(), today).getYears();
        if (age < 0) {
            return EnergyResult.incomplete();
        }

        BigDecimal base = BigDecimal.TEN.multiply(profile.weightKg())
                .add(SIX_POINT_TWO_FIVE.multiply(profile.heightCm()))
                .subtract(BigDecimal.valueOf(5L * age));
        BigDecimal bmrRaw = profile.gender() == Gender.MALE
                ? base.add(MALE_CONSTANT)
                : base.subtract(FEMALE_CONSTANT);

        BigDecimal activityFactor = activityFactor(profile.activityLevel());
        if (activityFactor == null) {
            return EnergyResult.incomplete();
        }
        BigDecimal tdeeRaw = bmrRaw.multiply(activityFactor);

        BigDecimal targetRaw = switch (goalType) {
            case LOSE -> tdeeRaw.subtract(GOAL_DELTA);
            case GAIN -> tdeeRaw.add(GOAL_DELTA);
            case MAINTAIN -> tdeeRaw;
        };

        BigDecimal calorieFloor = profile.gender() == Gender.MALE
                ? MALE_CALORIE_FLOOR
                : FEMALE_CALORIE_FLOOR;
        boolean floorApplied = targetRaw.compareTo(calorieFloor) < 0;
        if (floorApplied) {
            targetRaw = calorieFloor;
        }

        int recommendedCalories = targetRaw.setScale(0, RoundingMode.HALF_UP).intValue();
        BigDecimal calorieTarget = BigDecimal.valueOf(recommendedCalories);

        return new EnergyResult(
                bmrRaw.setScale(1, RoundingMode.HALF_UP),
                tdeeRaw.setScale(1, RoundingMode.HALF_UP),
                recommendedCalories,
                macroGrams(calorieTarget, PROTEIN_RATIO, FOUR),
                macroGrams(calorieTarget, CARBS_RATIO, FOUR),
                macroGrams(calorieTarget, FAT_RATIO, NINE),
                true,
                floorApplied
        );
    }

    private boolean isComplete(ProfileData profile) {
        return profile != null
                && profile.profileComplete()
                && profile.gender() != null
                && profile.gender() != Gender.UNKNOWN
                && profile.birthDate() != null
                && profile.heightCm() != null
                && profile.weightKg() != null
                && profile.activityLevel() != null
                && profile.goalType() != null;
    }

    private BigDecimal activityFactor(Integer activityLevel) {
        return switch (activityLevel) {
            case 1 -> new BigDecimal("1.2");
            case 2 -> new BigDecimal("1.375");
            case 3 -> new BigDecimal("1.55");
            case 4 -> new BigDecimal("1.725");
            case 5 -> new BigDecimal("1.9");
            default -> null;
        };
    }

    private BigDecimal macroGrams(BigDecimal calories, BigDecimal ratio, BigDecimal kcalPerGram) {
        return calories.multiply(ratio).divide(kcalPerGram, 1, RoundingMode.HALF_UP);
    }
}
